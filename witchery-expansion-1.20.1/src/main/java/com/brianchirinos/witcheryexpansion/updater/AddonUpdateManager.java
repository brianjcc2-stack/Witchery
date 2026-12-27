package com.brianchirinos.witcheryexpansion.updater;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.config.ModConfig;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.jar.Attributes;
import java.util.jar.JarFile;
import java.util.jar.Manifest;

/**
 * Online update manager for Witchery Expansion (Forge 1.20.1).
 * Supports:
 *  1) Custom HTTP manifest/JAR URLs (config, -Dwitchery_expansion.update_url, or WITCHERY_EXPANSION_UPDATE_URL)
 *  2) GitHub Releases (tag: latest-1.20.1)
 *  3) GitHub Raw branch fallback (branch: witchery-expansion / release-1.20.1/)
 *
 * Updates are downloaded and SHA-256 verified into mods/.witchery_expansion_staged/ while the JVM runs
 * (preventing live UnionFS/ZipFile classloading corruption) and atomically swapped into mods/ on shutdown/restart.
 */
public final class AddonUpdateManager {
    public static final String DEFAULT_GITHUB_REPO = "brianjcc2-stack/Witchery";
    public static final String DEFAULT_GITHUB_BRANCH = "witchery-expansion";
    public static final String RELEASE_TAG = "latest-1.20.1";
    public static final String CANONICAL_JAR_NAME = "witchery_expansion-1.20.1-latest.jar";
    public static final String SHA_FILENAME = "witchery_expansion.sha256";
    public static final String MANIFEST_FILENAME = "manifest.json";
    public static final String BASE_WITCHERY_STAGED_JAR = "base_witchery.jar";
    public static final String BASE_WITCHERY_STAGED_META = "base_witchery.meta";
    public static final String DEFAULT_BASE_WITCHERY_REPO = "AuramMods/Witchery";
    public static final String STAGED_DIR_NAME = ".witchery_expansion_staged";
    public static final String RESTART_MARKER_FILE = ".witchery_expansion_restart_requested";

    private static final int CONNECT_TIMEOUT_MS = 6000;
    private static final int READ_TIMEOUT_MS = 20000;
    private static final long MIN_VALID_JAR_BYTES = 100 * 1024L; // 100 KB sanity check

    private static final ScheduledExecutorService EXECUTOR = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "WitcheryExpansion-AutoUpdater");
        t.setDaemon(true);
        return t;
    });

    private static final AtomicBoolean SHUTDOWN_HOOK_REGISTERED = new AtomicBoolean(false);
    private static final AtomicBoolean RESTART_COUNTDOWN_ACTIVE = new AtomicBoolean(false);

    private static volatile RemoteReleaseInfo latestKnownRemote = null;
    private static volatile String stagedSha256 = null;
    private static volatile String stagedVersion = null;
    private static volatile String stagedBaseAssetName = null;
    private static volatile String stagedBaseVersion = null;
    private static volatile ScheduledFuture<?> countdownTask = null;

    public record RemoteReleaseInfo(
            String version,
            String sha256,
            long timestamp,
            String jarUrl,
            String notes,
            String sourceName
    ) {
    }

    public record UpdateCheckResult(
            boolean success,
            boolean updateAvailable,
            boolean alreadyStaged,
            String localVersion,
            String localSha256,
            long localTimestamp,
            RemoteReleaseInfo remote,
            String message
    ) {
    }

    private AddonUpdateManager() {
    }

    public static void initializeOnStartup() {
        if (!isUpdaterEnabledBySystem()) {
            WitcheryExpansion.LOGGER.info("[AutoUpdater] Online updater disabled via system property/env.");
            return;
        }
        cleanupTempFiles();
        detectExistingStagedUpdate();

        // Non-blocking startup check after config is loaded
        EXECUTOR.schedule(() -> {
            try {
                if (!isAutoCheckEnabled()) {
                    return;
                }
                UpdateCheckResult res = checkOnlineSync();
                if (res.updateAvailable() && res.remote() != null) {
                    WitcheryExpansion.LOGGER.info("[AutoUpdater] New Witchery Expansion update available via {}: v{} ({}) - {}",
                            res.remote().sourceName(), res.remote().version(), shortHash(res.remote().sha256()), res.remote().notes());
                    if (isAutoStageEnabled() && !res.alreadyStaged()) {
                        boolean staged = downloadAndStageSync(res.remote(), msg -> WitcheryExpansion.LOGGER.info("[AutoUpdater] {}", msg));
                        if (staged) {
                            WitcheryExpansion.LOGGER.info("[AutoUpdater] Update v{} staged cleanly and will apply automatically on next restart.",
                                    res.remote().version());
                        }
                    }
                }
                checkAndStageBaseWitcherySync();
            } catch (Throwable t) {
                WitcheryExpansion.LOGGER.debug("[AutoUpdater] Startup check skipped: {}", t.getMessage());
            }
        }, 4, TimeUnit.SECONDS);
    }

    public static void checkPeriodicOnServer(MinecraftServer server) {
        if (!isUpdaterEnabledBySystem() || !isAutoCheckEnabled()) {
            return;
        }
        CompletableFuture.runAsync(() -> {
            UpdateCheckResult res = checkOnlineSync();
            if (res.updateAvailable() && res.remote() != null) {
                boolean justStaged = false;
                if (isAutoStageEnabled() && !res.alreadyStaged()) {
                    justStaged = downloadAndStageSync(res.remote(), msg -> WitcheryExpansion.LOGGER.info("[AutoUpdater] {}", msg));
                }
                final boolean stagedNow = justStaged || isUpdateStaged();
                server.execute(() -> notifyOnlineAdmins(server, res.remote(), stagedNow));
            }
            checkAndStageBaseWitcherySync();
        }, EXECUTOR);
    }

    public static void notifyAdminOnLogin(ServerPlayer player) {
        if (!player.hasPermissions(2)) {
            return;
        }
        RemoteReleaseInfo remote = latestKnownRemote;
        if (remote == null) {
            return;
        }
        String localSha = getLocalJarSha256();
        if (localSha != null && localSha.equalsIgnoreCase(remote.sha256())) {
            return;
        }
        player.sendSystemMessage(buildAdminUpdateBanner(remote, isUpdateStaged()));
    }

    public static CompletableFuture<UpdateCheckResult> checkOnlineAsync() {
        return CompletableFuture.supplyAsync(AddonUpdateManager::checkOnlineSync, EXECUTOR);
    }

    public static CompletableFuture<Boolean> downloadAndStageAsync(RemoteReleaseInfo remote, Consumer<String> logger) {
        return CompletableFuture.supplyAsync(() -> downloadAndStageSync(remote, logger), EXECUTOR);
    }

    public static synchronized UpdateCheckResult checkOnlineSync() {
        String localVersion = getLocalVersion();
        Path currentJar = resolveCurrentModJar();
        if (currentJar == null || !Files.isRegularFile(currentJar)) {
            return new UpdateCheckResult(false, false, isUpdateStaged(), localVersion, "dev-env", 0L, null,
                    "Running in development directory (no packaged mod JAR in mods/).");
        }

        String localSha = computeSha256(currentJar);
        long localTs = readBuildTimestamp(currentJar);

        RemoteReleaseInfo remote = resolveLatestRemoteInfo();
        if (remote == null) {
            return new UpdateCheckResult(false, false, isUpdateStaged(), localVersion, localSha, localTs, null,
                    "Could not reach online update manifest (offline or no release published yet).");
        }

        latestKnownRemote = remote;

        if (localSha != null && localSha.equalsIgnoreCase(remote.sha256())) {
            return new UpdateCheckResult(true, false, false, localVersion, localSha, localTs, remote,
                    "Witchery Expansion is up to date (" + localVersion + " / " + shortHash(localSha) + ").");
        }

        if (localTs > 0L && remote.timestamp() > 0L && localTs > remote.timestamp()) {
            return new UpdateCheckResult(true, false, false, localVersion, localSha, localTs, remote,
                    "Local build (" + localTs + ") is newer than published remote build (" + remote.timestamp() + ").");
        }

        boolean alreadyStaged = stagedSha256 != null && stagedSha256.equalsIgnoreCase(remote.sha256());
        return new UpdateCheckResult(true, true, alreadyStaged, localVersion, localSha, localTs, remote,
                "New version available: " + remote.version() + " (" + shortHash(remote.sha256()) + ") from " + remote.sourceName());
    }

    public static synchronized boolean downloadAndStageSync(RemoteReleaseInfo remote, Consumer<String> feedback) {
        if (remote == null) {
            feedback.accept("No remote release info available.");
            return false;
        }
        Path modsDir = FMLPaths.MODSDIR.get();
        Path stagedDir = modsDir.resolve(STAGED_DIR_NAME);
        try {
            Files.createDirectories(stagedDir);
        } catch (IOException e) {
            feedback.accept("Failed to create staging directory: " + e.getMessage());
            return false;
        }

        Path tempDownload = stagedDir.resolve(CANONICAL_JAR_NAME + ".part");
        Path finalStagedJar = stagedDir.resolve(CANONICAL_JAR_NAME);
        Path stagedMeta = stagedDir.resolve(SHA_FILENAME);

        feedback.accept("Downloading " + remote.version() + " from " + remote.sourceName() + "...");
        if (!downloadFile(remote.jarUrl(), tempDownload, feedback)) {
            safeDelete(tempDownload);
            return false;
        }

        try {
            long size = Files.size(tempDownload);
            if (size < MIN_VALID_JAR_BYTES) {
                feedback.accept("Downloaded file is too small (" + size + " bytes). Aborting.");
                safeDelete(tempDownload);
                return false;
            }
        } catch (IOException e) {
            safeDelete(tempDownload);
            return false;
        }

        String downloadedSha = computeSha256(tempDownload);
        if (downloadedSha == null || !downloadedSha.equalsIgnoreCase(remote.sha256())) {
            feedback.accept("SHA-256 mismatch! Expected " + shortHash(remote.sha256()) + ", got " + shortHash(downloadedSha));
            safeDelete(tempDownload);
            return false;
        }

        try {
            Files.move(tempDownload, finalStagedJar, StandardCopyOption.REPLACE_EXISTING);
            String metaContent = downloadedSha + " " + remote.timestamp() + " " + remote.version() + "\n";
            Files.writeString(stagedMeta, metaContent, StandardCharsets.UTF_8);
            stagedSha256 = downloadedSha;
            stagedVersion = remote.version();
            registerSwapOnShutdownHook(finalStagedJar);
            feedback.accept("Verified SHA-256 (" + shortHash(downloadedSha) + ") and staged v" + remote.version() + " for restart.");
            return true;
        } catch (IOException e) {
            feedback.accept("Failed to finalize staged JAR: " + e.getMessage());
            safeDelete(tempDownload);
            return false;
        }
    }

    /**
     * Schedules a graceful world save + broadcast countdown + server stop (writing a restart marker for start-server.sh / Docker).
     */
    public static boolean scheduleGracefulServerRestart(MinecraftServer server, int seconds) {
        if (!isUpdateStaged()) {
            return false;
        }
        if (!RESTART_COUNTDOWN_ACTIVE.compareAndSet(false, true)) {
            return false;
        }

        int clampedSeconds = Math.max(5, Math.min(300, seconds));
        String targetVer = stagedVersion != null ? stagedVersion : "latest";

        // Write restart marker in game directory so supervisor scripts know a restart was explicitly requested
        try {
            Path marker = FMLPaths.GAMEDIR.get().resolve(RESTART_MARKER_FILE);
            Files.writeString(marker, "version=" + targetVer + "\nsha256=" + stagedSha256 + "\ntime=" + System.currentTimeMillis() + "\n",
                    StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }

        broadcastToAll(server, Component.translatable("message.witchery_expansion.updater.restart_scheduled", targetVer, clampedSeconds)
                .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));

        countdownTask = EXECUTOR.scheduleAtFixedRate(new Runnable() {
            int remaining = clampedSeconds;

            @Override
            public void run() {
                remaining--;
                if (remaining == 30 || remaining == 15 || remaining == 10 || (remaining <= 5 && remaining > 0)) {
                    int r = remaining;
                    server.execute(() -> broadcastToAll(server,
                            Component.translatable("message.witchery_expansion.updater.restart_countdown", r)
                                    .withStyle(ChatFormatting.GOLD)));
                } else if (remaining <= 0) {
                    if (countdownTask != null) {
                        countdownTask.cancel(false);
                    }
                    server.execute(() -> {
                        broadcastToAll(server, Component.translatable("message.witchery_expansion.updater.restarting_now")
                                .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
                        WitcheryExpansion.LOGGER.info("[AutoUpdater] Saving all worlds and stopping server to apply staged update v{}...", targetVer);
                        server.saveEverything(false, true, true);
                        server.halt(false);
                    });
                }
            }
        }, 1, 1, TimeUnit.SECONDS);

        return true;
    }

    public static boolean isUpdateStaged() {
        Path stagedDir = FMLPaths.MODSDIR.get().resolve(STAGED_DIR_NAME);
        Path stagedJar = stagedDir.resolve(CANONICAL_JAR_NAME);
        Path stagedBase = stagedDir.resolve(BASE_WITCHERY_STAGED_JAR);
        return (stagedSha256 != null && Files.isRegularFile(stagedJar))
                || (stagedBaseAssetName != null && Files.isRegularFile(stagedBase));
    }

    public static String getStagedVersion() {
        return stagedVersion;
    }

    public static String getStagedSha256() {
        return stagedSha256;
    }

    public static String getLocalVersion() {
        return ModList.get().getModContainerById(WitcheryExpansion.MOD_ID)
                .map(c -> c.getModInfo().getVersion().toString())
                .orElse("0.1.0-alpha");
    }

    public static String getLocalJarSha256() {
        Path jar = resolveCurrentModJar();
        return jar != null && Files.isRegularFile(jar) ? computeSha256(jar) : null;
    }

    public static Path resolveCurrentModJar() {
        try {
            Path filePath = ModList.get().getModFileById(WitcheryExpansion.MOD_ID).getFile().getFilePath();
            if (filePath != null && Files.isRegularFile(filePath) && filePath.toString().endsWith(".jar")) {
                return filePath.toAbsolutePath().normalize();
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static void registerSwapOnShutdownHook(Path stagedJar) {
        if (!SHUTDOWN_HOOK_REGISTERED.compareAndSet(false, true)) {
            return;
        }
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                Path modsDir = FMLPaths.MODSDIR.get().toAbsolutePath().normalize();
                Path stagedDir = modsDir.resolve(STAGED_DIR_NAME);
                Path addonStaged = stagedDir.resolve(CANONICAL_JAR_NAME);
                Path baseStaged = stagedDir.resolve(BASE_WITCHERY_STAGED_JAR);
                boolean hasAddon = Files.isRegularFile(addonStaged);
                boolean hasBase = Files.isRegularFile(baseStaged) && stagedBaseAssetName != null && !stagedBaseAssetName.isBlank();
                if (!hasAddon && !hasBase) {
                    return;
                }

                List<Path> oldAddonJars = hasAddon ? findExistingAddonJars(modsDir) : List.of();
                Path addonDst = modsDir.resolve(CANONICAL_JAR_NAME);
                List<Path> oldBaseJars = hasBase ? findExistingBaseWitcheryJars(modsDir) : List.of();
                Path baseDst = hasBase ? modsDir.resolve(stagedBaseAssetName) : null;

                String osName = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
                boolean isWindows = osName.contains("win");
                boolean isMac = osName.contains("mac");
                boolean isClient = FMLEnvironment.dist == Dist.CLIENT;

                if (isWindows) {
                    spawnWindowsSwapScript(hasAddon ? addonStaged : null, addonDst, oldAddonJars,
                            hasBase ? baseStaged : null, baseDst, oldBaseJars, isClient);
                } else {
                    spawnPosixSwapScript(hasAddon ? addonStaged : null, addonDst, oldAddonJars,
                            hasBase ? baseStaged : null, baseDst, oldBaseJars, isClient, isMac);
                }
            } catch (Throwable t) {
                System.err.println("[WitcheryExpansion AutoUpdater] Shutdown swap error: " + t.getMessage());
            }
        }, "WitcheryExpansion-ShutdownSwap"));
    }

    private static List<Path> findExistingAddonJars(Path modsDir) {
        List<Path> list = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(modsDir, "*.jar")) {
            for (Path entry : stream) {
                String name = entry.getFileName().toString().toLowerCase(Locale.ROOT);
                if (name.startsWith("witchery_expansion") || name.startsWith("witchery-expansion")) {
                    list.add(entry.toAbsolutePath().normalize());
                }
            }
        } catch (IOException ignored) {
        }
        Path current = resolveCurrentModJar();
        if (current != null && !list.contains(current)) {
            list.add(current);
        }
        return list;
    }

    private static List<Path> findExistingBaseWitcheryJars(Path modsDir) {
        List<Path> list = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(modsDir, "*.jar")) {
            for (Path entry : stream) {
                String name = entry.getFileName().toString().toLowerCase(Locale.ROOT);
                if (name.startsWith("witchery-") && !name.contains("expansion")) {
                    list.add(entry.toAbsolutePath().normalize());
                }
            }
        } catch (IOException ignored) {
        }
        return list;
    }

    private static void spawnPosixSwapScript(Path addonStaged, Path addonDst, List<Path> oldAddonJars,
                                             Path baseStaged, Path baseDst, List<Path> oldBaseJars,
                                             boolean isClient, boolean isMac) throws IOException {
        StringBuilder cmd = new StringBuilder();
        cmd.append("sleep 2; ");
        if (addonStaged != null) {
            for (Path oldJar : oldAddonJars) {
                if (!oldJar.equals(addonDst)) {
                    cmd.append("rm -f '").append(escapeSingleQuotes(oldJar.toString())).append("'; ");
                }
            }
            cmd.append("if [ -f '").append(escapeSingleQuotes(addonStaged.toString())).append("' ]; then ");
            cmd.append("mv -f '").append(escapeSingleQuotes(addonStaged.toString())).append("' '")
                    .append(escapeSingleQuotes(addonDst.toString())).append("'; ");
            cmd.append("rm -f '").append(escapeSingleQuotes(addonStaged.getParent().resolve(SHA_FILENAME).toString())).append("'; ");
            cmd.append("fi; ");
        }
        if (baseStaged != null && baseDst != null) {
            for (Path oldJar : oldBaseJars) {
                if (!oldJar.equals(baseDst)) {
                    cmd.append("rm -f '").append(escapeSingleQuotes(oldJar.toString())).append("'; ");
                }
            }
            cmd.append("if [ -f '").append(escapeSingleQuotes(baseStaged.toString())).append("' ]; then ");
            cmd.append("mv -f '").append(escapeSingleQuotes(baseStaged.toString())).append("' '")
                    .append(escapeSingleQuotes(baseDst.toString())).append("'; ");
            cmd.append("rm -f '").append(escapeSingleQuotes(baseStaged.getParent().resolve(BASE_WITCHERY_STAGED_META).toString())).append("'; ");
            cmd.append("fi; ");
        }

        if (isClient) {
            if (isMac) {
                cmd.append("osascript -e 'display notification \"Witchery y Witchery Expansion fueron actualizados.\" with title \"Witchery Expansion\"' >/dev/null 2>&1 &");
            } else {
                cmd.append("notify-send 'Witchery Expansion' 'Witchery y el addon actualizados correctamente.' >/dev/null 2>&1 &");
            }
        }

        new ProcessBuilder("/bin/sh", "-c", cmd.toString()).start();
    }

    private static void spawnWindowsSwapScript(Path addonStaged, Path addonDst, List<Path> oldAddonJars,
                                               Path baseStaged, Path baseDst, List<Path> oldBaseJars,
                                               boolean isClient) throws IOException {
        Path tempDir = Path.of(System.getProperty("java.io.tmpdir", "."));
        Path batFile = tempDir.resolve("witchery_exp_updater_" + System.currentTimeMillis() + ".bat");

        StringBuilder sb = new StringBuilder();
        sb.append("@echo off\r\n");
        sb.append("setlocal\r\n");
        sb.append("for /L %%i in (1,1,25) do (\r\n");
        sb.append("    ping 127.0.0.1 -n 2 > nul\r\n");
        if (addonStaged != null) {
            for (Path oldJar : oldAddonJars) {
                if (!oldJar.equals(addonDst)) {
                    sb.append("    del /F /Q \"").append(oldJar.toAbsolutePath()).append("\" > nul 2>&1\r\n");
                }
            }
            sb.append("    move /Y \"").append(addonStaged.toAbsolutePath()).append("\" \"").append(addonDst.toAbsolutePath()).append("\" > nul 2>&1\r\n");
        }
        if (baseStaged != null && baseDst != null) {
            for (Path oldJar : oldBaseJars) {
                if (!oldJar.equals(baseDst)) {
                    sb.append("    del /F /Q \"").append(oldJar.toAbsolutePath()).append("\" > nul 2>&1\r\n");
                }
            }
            sb.append("    move /Y \"").append(baseStaged.toAbsolutePath()).append("\" \"").append(baseDst.toAbsolutePath()).append("\" > nul 2>&1\r\n");
        }
        sb.append(")\r\n");
        if (addonStaged != null) {
            sb.append("del /F /Q \"").append(addonStaged.getParent().resolve(SHA_FILENAME).toAbsolutePath()).append("\" > nul 2>&1\r\n");
        }
        if (baseStaged != null) {
            sb.append("del /F /Q \"").append(baseStaged.getParent().resolve(BASE_WITCHERY_STAGED_META).toAbsolutePath()).append("\" > nul 2>&1\r\n");
        }
        sb.append("del \"%~f0\" > nul 2>&1\r\n");

        Files.writeString(batFile, sb.toString(), StandardCharsets.UTF_8);
        new ProcessBuilder("cmd.exe", "/c", "start", "\"\"", "/b", batFile.toAbsolutePath().toString()).start();
    }

    private static RemoteReleaseInfo resolveLatestRemoteInfo() {
        // 1. Custom URL override (SysProp -> Env -> ModConfig)
        String customUrl = System.getProperty("witchery_expansion.update_url", "").trim();
        if (customUrl.isEmpty()) {
            String envUrl = System.getenv("WITCHERY_EXPANSION_UPDATE_URL");
            if (envUrl != null) {
                customUrl = envUrl.trim();
            }
        }
        if (customUrl.isEmpty()) {
            try {
                customUrl = ModConfig.CUSTOM_UPDATE_URL.get().trim();
            } catch (Throwable ignored) {
            }
        }
        if (!customUrl.isEmpty()) {
            RemoteReleaseInfo custom = fetchFromBaseOrManifestUrl(customUrl, "Custom Endpoint");
            if (custom != null) {
                return custom;
            }
        }

        String repo = DEFAULT_GITHUB_REPO;
        String branch = DEFAULT_GITHUB_BRANCH;
        try {
            String cfgRepo = ModConfig.UPDATE_GITHUB_REPO.get().trim();
            if (!cfgRepo.isEmpty()) repo = cfgRepo;
            String cfgBranch = ModConfig.UPDATE_GITHUB_BRANCH.get().trim();
            if (!cfgBranch.isEmpty()) branch = cfgBranch;
        } catch (Throwable ignored) {
        }

        String releaseBase = "https://github.com/" + repo + "/releases/download/" + RELEASE_TAG;
        String rawBase = "https://raw.githubusercontent.com/" + repo + "/" + branch + "/release-1.20.1";

        RemoteReleaseInfo relInfo = fetchFromBaseOrManifestUrl(releaseBase, "GitHub Releases (" + RELEASE_TAG + ")");
        RemoteReleaseInfo rawInfo = fetchFromBaseOrManifestUrl(rawBase, "GitHub Branch (" + branch + ")");

        if (relInfo != null && rawInfo != null) {
            return rawInfo.timestamp() > relInfo.timestamp() ? rawInfo : relInfo;
        }
        return relInfo != null ? relInfo : rawInfo;
    }

    private static RemoteReleaseInfo fetchFromBaseOrManifestUrl(String baseOrManifestUrl, String sourceName) {
        String clean = baseOrManifestUrl.endsWith("/")
                ? baseOrManifestUrl.substring(0, baseOrManifestUrl.length() - 1)
                : baseOrManifestUrl;

        String manifestUrl = clean.endsWith(".json") ? clean : clean + "/" + MANIFEST_FILENAME;
        String baseDir = clean.endsWith(".json") ? clean.substring(0, clean.lastIndexOf('/')) : clean;

        // First try structured manifest.json
        String jsonText = httpGetText(manifestUrl);
        if (jsonText != null && jsonText.trim().startsWith("{")) {
            try {
                JsonObject obj = JsonParser.parseString(jsonText).getAsJsonObject();
                String sha = obj.has("sha256") ? obj.get("sha256").getAsString().trim().toLowerCase(Locale.ROOT) : "";
                if (isValidSha256Hex(sha)) {
                    String version = obj.has("version") ? obj.get("version").getAsString() : "latest";
                    long timestamp = obj.has("timestamp") ? obj.get("timestamp").getAsLong() : 0L;
                    String jarUrl = obj.has("jar_url") && !obj.get("jar_url").getAsString().isBlank()
                            ? obj.get("jar_url").getAsString()
                            : baseDir + "/" + CANONICAL_JAR_NAME;
                    String notes = obj.has("notes") ? obj.get("notes").getAsString() : "";
                    return new RemoteReleaseInfo(version, sha, timestamp, jarUrl, notes, sourceName);
                }
            } catch (Throwable ignored) {
            }
        }

        // Fallback to plain .sha256 format: "<sha256> <timestamp> [version]"
        String shaUrl = baseDir + "/" + SHA_FILENAME;
        String shaLine = httpGetText(shaUrl);
        if (shaLine != null && !shaLine.isBlank()) {
            String[] parts = shaLine.trim().split("\\s+");
            String sha = parts[0].trim().toLowerCase(Locale.ROOT);
            if (isValidSha256Hex(sha)) {
                long ts = 0L;
                if (parts.length >= 2) {
                    try {
                        ts = Long.parseLong(parts[1]);
                    } catch (NumberFormatException ignored) {
                    }
                }
                String ver = parts.length >= 3 ? parts[2] : "latest";
                return new RemoteReleaseInfo(ver, sha, ts, baseDir + "/" + CANONICAL_JAR_NAME, "", sourceName);
            }
        }
        return null;
    }

    private static String httpGetText(String urlStr) {
        HttpURLConnection conn = null;
        try {
            String cacheBusted = urlStr + (urlStr.contains("?") ? "&" : "?") + "t=" + System.currentTimeMillis();
            conn = openConnectionWithRedirects(cacheBusted, CONNECT_TIMEOUT_MS, READ_TIMEOUT_MS);
            if (conn.getResponseCode() != HttpURLConnection.HTTP_OK) {
                return null;
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append('\n');
                }
                return sb.toString().trim();
            }
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static boolean downloadFile(String urlStr, Path destination, Consumer<String> feedback) {
        HttpURLConnection conn = null;
        try {
            String cacheBusted = urlStr + (urlStr.contains("?") ? "&" : "?") + "t=" + System.currentTimeMillis();
            conn = openConnectionWithRedirects(cacheBusted, CONNECT_TIMEOUT_MS, READ_TIMEOUT_MS);
            int status = conn.getResponseCode();
            if (status != HttpURLConnection.HTTP_OK) {
                feedback.accept("HTTP " + status + " while downloading " + urlStr);
                return false;
            }
            try (InputStream in = conn.getInputStream();
                 FileOutputStream out = new FileOutputStream(destination.toFile())) {
                byte[] buf = new byte[32 * 1024];
                int n;
                while ((n = in.read(buf)) != -1) {
                    out.write(buf, 0, n);
                }
                out.flush();
            }
            return true;
        } catch (Throwable t) {
            feedback.accept("Download error: " + t.getMessage());
            return false;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static HttpURLConnection openConnectionWithRedirects(String urlStr, int connectTimeout, int readTimeout) throws IOException {
        String currentUrl = urlStr;
        for (int i = 0; i < 6; i++) {
            URL url = new URL(currentUrl);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(connectTimeout);
            conn.setReadTimeout(readTimeout);
            conn.setUseCaches(false);
            conn.setRequestProperty("User-Agent", "WitcheryExpansion-AutoUpdater/1.20.1");
            conn.setRequestProperty("Cache-Control", "no-cache, no-store, must-revalidate");

            int status = conn.getResponseCode();
            if (status == HttpURLConnection.HTTP_MOVED_TEMP
                    || status == HttpURLConnection.HTTP_MOVED_PERM
                    || status == HttpURLConnection.HTTP_SEE_OTHER
                    || status == 307 || status == 308) {
                String loc = conn.getHeaderField("Location");
                conn.disconnect();
                if (loc == null || loc.isEmpty()) {
                    throw new IOException("Redirect missing Location header");
                }
                currentUrl = new URL(url, loc).toString();
                continue;
            }
            return conn;
        }
        throw new IOException("Too many HTTP redirects");
    }

    private static void detectExistingStagedUpdate() {
        try {
            Path stagedDir = FMLPaths.MODSDIR.get().resolve(STAGED_DIR_NAME);
            Path stagedJar = stagedDir.resolve(CANONICAL_JAR_NAME);
            Path stagedMeta = stagedDir.resolve(SHA_FILENAME);
            if (Files.isRegularFile(stagedJar)) {
                String sha = computeSha256(stagedJar);
                String currentSha = getLocalJarSha256();
                if (sha != null && sha.equalsIgnoreCase(currentSha)) {
                    safeDelete(stagedJar);
                    safeDelete(stagedMeta);
                } else {
                    stagedSha256 = sha;
                    if (Files.isRegularFile(stagedMeta)) {
                        String[] parts = Files.readString(stagedMeta, StandardCharsets.UTF_8).trim().split("\\s+");
                        if (parts.length >= 3) {
                            stagedVersion = parts[2];
                        }
                    }
                    registerSwapOnShutdownHook(stagedJar);
                }
            }

            Path baseJar = stagedDir.resolve(BASE_WITCHERY_STAGED_JAR);
            Path baseMeta = stagedDir.resolve(BASE_WITCHERY_STAGED_META);
            if (Files.isRegularFile(baseJar) && Files.isRegularFile(baseMeta)) {
                String[] parts = Files.readString(baseMeta, StandardCharsets.UTF_8).trim().split("\\s+");
                if (parts.length >= 2) {
                    String assetName = parts[0];
                    String ver = parts[1];
                    String curBaseVer = getLocalBaseWitcheryVersion();
                    if (!curBaseVer.isEmpty() && compareVersions(ver, curBaseVer) <= 0) {
                        safeDelete(baseJar);
                        safeDelete(baseMeta);
                    } else {
                        stagedBaseAssetName = assetName;
                        stagedBaseVersion = ver;
                        registerSwapOnShutdownHook(baseJar);
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static synchronized void checkAndStageBaseWitcherySync() {
        try {
            if (!isBaseWitcheryAutoUpdateEnabled()) return;
            String curVer = getLocalBaseWitcheryVersion();
            if (curVer.isEmpty()) return;
            // Safety: only auto-update AuramMods/Witchery (1.x+) installations, never overwrite a legacy 0.x DoomCatMods save
            if (compareVersions(curVer, "1.0.0") < 0) {
                return;
            }
            if (!isAutoStageEnabled()) return;

            String baseRepo = DEFAULT_BASE_WITCHERY_REPO;
            try {
                String cfg = ModConfig.BASE_WITCHERY_GITHUB_REPO.get().trim();
                if (!cfg.isEmpty()) baseRepo = cfg;
            } catch (Throwable ignored) {
            }

            String jsonText = httpGetText("https://api.github.com/repos/" + baseRepo + "/releases/latest");
            if (jsonText == null || !jsonText.trim().startsWith("{")) return;

            JsonObject obj = JsonParser.parseString(jsonText).getAsJsonObject();
            String tagName = obj.has("tag_name") ? obj.get("tag_name").getAsString().trim() : "";
            String remoteVer = tagName.startsWith("v") || tagName.startsWith("V") ? tagName.substring(1) : tagName;
            if (remoteVer.isEmpty() || compareVersions(remoteVer, curVer) <= 0) return;
            if (remoteVer.equals(stagedBaseVersion)) return;

            if (!obj.has("assets") || !obj.get("assets").isJsonArray()) return;
            String downloadUrl = null;
            String assetName = null;
            String expectedDigest = null;
            for (var elem : obj.getAsJsonArray("assets")) {
                if (!elem.isJsonObject()) continue;
                JsonObject asset = elem.getAsJsonObject();
                String name = asset.has("name") ? asset.get("name").getAsString() : "";
                String lower = name.toLowerCase(Locale.ROOT);
                if (lower.startsWith("witchery-") && lower.endsWith(".jar")
                        && !lower.contains("expansion") && !lower.contains("sources")) {
                    assetName = name;
                    downloadUrl = asset.has("browser_download_url") ? asset.get("browser_download_url").getAsString() : null;
                    if (asset.has("digest") && !asset.get("digest").isJsonNull()) {
                        String d = asset.get("digest").getAsString();
                        if (d.startsWith("sha256:")) expectedDigest = d.substring(7).trim().toLowerCase(Locale.ROOT);
                    }
                    break;
                }
            }
            if (downloadUrl == null || assetName == null) return;

            Path stagedDir = FMLPaths.MODSDIR.get().resolve(STAGED_DIR_NAME);
            Files.createDirectories(stagedDir);
            Path tmp = stagedDir.resolve(BASE_WITCHERY_STAGED_JAR + ".part");
            Path finalJar = stagedDir.resolve(BASE_WITCHERY_STAGED_JAR);
            Path meta = stagedDir.resolve(BASE_WITCHERY_STAGED_META);

            WitcheryExpansion.LOGGER.info("[AutoUpdater] Newer upstream base Witchery detected: v{} (current v{}). Downloading directly from {}...",
                    remoteVer, curVer, baseRepo);
            if (!downloadFile(downloadUrl, tmp, msg -> WitcheryExpansion.LOGGER.info("[AutoUpdater/Base] {}", msg))) {
                safeDelete(tmp);
                return;
            }
            if (Files.size(tmp) < 1024 * 1024L) {
                safeDelete(tmp);
                return;
            }
            String sha = computeSha256(tmp);
            if (expectedDigest != null && isValidSha256Hex(expectedDigest)
                    && (sha == null || !sha.equalsIgnoreCase(expectedDigest))) {
                WitcheryExpansion.LOGGER.warn("[AutoUpdater/Base] SHA-256 mismatch for {}, aborting.", assetName);
                safeDelete(tmp);
                return;
            }
            // Verify archive opens cleanly as a JAR
            try (JarFile jf = new JarFile(tmp.toFile())) {
                if (jf.getEntry("META-INF/mods.toml") == null) {
                    safeDelete(tmp);
                    return;
                }
            }
            Files.move(tmp, finalJar, StandardCopyOption.REPLACE_EXISTING);
            Files.writeString(meta, assetName + " " + remoteVer + " " + (sha == null ? "none" : sha) + "\n", StandardCharsets.UTF_8);
            stagedBaseAssetName = assetName;
            stagedBaseVersion = remoteVer;
            registerSwapOnShutdownHook(finalJar);
            WitcheryExpansion.LOGGER.info("[AutoUpdater] Base Witchery v{} ({}) staged cleanly directly from official GitHub Release.",
                    remoteVer, assetName);
        } catch (Throwable t) {
            WitcheryExpansion.LOGGER.debug("[AutoUpdater/Base] Check skipped: {}", t.getMessage());
        }
    }

    private static String getLocalBaseWitcheryVersion() {
        return ModList.get().getModContainerById("witchery")
                .map(c -> c.getModInfo().getVersion().toString())
                .orElse("");
    }

    private static int compareVersions(String a, String b) {
        String[] pa = a.replaceAll("[^0-9.]", "").split("\\.");
        String[] pb = b.replaceAll("[^0-9.]", "").split("\\.");
        int len = Math.max(pa.length, pb.length);
        for (int i = 0; i < len; i++) {
            int va = (i < pa.length && !pa[i].isEmpty()) ? Integer.parseInt(pa[i]) : 0;
            int vb = (i < pb.length && !pb[i].isEmpty()) ? Integer.parseInt(pb[i]) : 0;
            if (va != vb) return Integer.compare(va, vb);
        }
        return 0;
    }

    private static boolean isBaseWitcheryAutoUpdateEnabled() {
        try {
            return ModConfig.ENABLE_BASE_WITCHERY_AUTO_UPDATE.get();
        } catch (Throwable ignored) {
            return true;
        }
    }

    private static void cleanupTempFiles() {
        try {
            Path stagedDir = FMLPaths.MODSDIR.get().resolve(STAGED_DIR_NAME);
            if (Files.isDirectory(stagedDir)) {
                try (DirectoryStream<Path> stream = Files.newDirectoryStream(stagedDir, "*.part")) {
                    for (Path p : stream) {
                        safeDelete(p);
                    }
                }
            }
            safeDelete(FMLPaths.GAMEDIR.get().resolve(RESTART_MARKER_FILE));
        } catch (Throwable ignored) {
        }
    }

    private static void notifyOnlineAdmins(MinecraftServer server, RemoteReleaseInfo remote, boolean staged) {
        Component banner = buildAdminUpdateBanner(remote, staged);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.hasPermissions(2)) {
                player.sendSystemMessage(banner);
            }
        }
    }

    private static Component buildAdminUpdateBanner(RemoteReleaseInfo remote, boolean staged) {
        String cmd = staged ? "/witcheryexp update restart 30" : "/witcheryexp update apply";
        MutableComponent actionBtn = Component.literal(" [" + cmd + "]")
                .withStyle(style -> style
                        .withColor(ChatFormatting.AQUA)
                        .withBold(true)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, cmd))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                                Component.translatable("message.witchery_expansion.updater.click_hint"))));

        String key = staged
                ? "message.witchery_expansion.updater.banner_staged"
                : "message.witchery_expansion.updater.banner_available";
        return Component.translatable(key, remote.version(), shortHash(remote.sha256()))
                .withStyle(ChatFormatting.LIGHT_PURPLE)
                .append(actionBtn);
    }

    private static void broadcastToAll(MinecraftServer server, Component msg) {
        server.sendSystemMessage(msg);
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            sp.sendSystemMessage(msg);
        }
    }

    private static boolean isUpdaterEnabledBySystem() {
        String prop = System.getProperty("witchery_expansion.autoupdate", "true");
        if ("false".equalsIgnoreCase(prop) || "0".equals(prop)) {
            return false;
        }
        String env = System.getenv("WITCHERY_EXPANSION_AUTOUPDATE");
        return env == null || (!"false".equalsIgnoreCase(env) && !"0".equals(env));
    }

    private static boolean isAutoCheckEnabled() {
        try {
            return ModConfig.ENABLE_ONLINE_UPDATER.get();
        } catch (Throwable ignored) {
            return true;
        }
    }

    private static boolean isAutoStageEnabled() {
        try {
            return ModConfig.AUTO_STAGE_UPDATES.get();
        } catch (Throwable ignored) {
            return true;
        }
    }

    private static long readBuildTimestamp(Path jarPath) {
        try (JarFile jar = new JarFile(jarPath.toFile())) {
            Manifest manifest = jar.getManifest();
            if (manifest == null) return 0L;
            Attributes attrs = manifest.getMainAttributes();
            String val = attrs.getValue("WitcheryExpansion-Build-Timestamp");
            if (val != null && !val.isBlank()) {
                return Long.parseLong(val.trim());
            }
        } catch (Throwable ignored) {
        }
        return 0L;
    }

    public static String computeSha256(Path file) {
        try (FileInputStream fis = new FileInputStream(file.toFile())) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[32 * 1024];
            int n;
            while ((n = fis.read(buf)) != -1) {
                digest.update(buf, 0, n);
            }
            byte[] hash = digest.digest();
            StringBuilder hex = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                String h = Integer.toHexString(0xff & b);
                if (h.length() == 1) hex.append('0');
                hex.append(h);
            }
            return hex.toString();
        } catch (Throwable t) {
            return null;
        }
    }

    private static boolean isValidSha256Hex(String s) {
        if (s == null || s.length() != 64) return false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            boolean hex = (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
            if (!hex) return false;
        }
        return true;
    }

    public static String shortHash(String hash) {
        if (hash == null) return "none";
        return hash.length() <= 12 ? hash : hash.substring(0, 12);
    }

    private static String escapeSingleQuotes(String s) {
        return s.replace("'", "'\"'\"'");
    }

    private static void safeDelete(Path p) {
        try {
            if (p != null) Files.deleteIfExists(p);
        } catch (Throwable ignored) {
        }
    }
}

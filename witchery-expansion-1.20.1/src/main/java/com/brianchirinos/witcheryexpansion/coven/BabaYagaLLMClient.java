package com.brianchirinos.witcheryexpansion.coven;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * Optional free-tier Gemini / OpenAI-compatible async client for Baba Yaga.
 * - Uses config/witchery_expansion-ai.properties (never stores keys in the JAR).
 * - Also checks env vars GEMINI_API_KEY / WITCHERY_AI_API_KEY.
 * - Always passes BabaYagaMentor's exact local facts as grounding context.
 * - Automatically falls back to the local mentor if disabled, missing key, rate-limited (429), or offline.
 */
public final class BabaYagaLLMClient {
    private static final Path CONFIG_PATH = Paths.get("config", "witchery_expansion-ai.properties");
    private static final int TIMEOUT_MS = 15000;
    private static final Pattern GIVE_TAG_PATTERN = Pattern.compile("\\[\\[GIVE:([a-z0-9_]+:[a-z0-9_.]+)(?::(\\d+))?\\]\\]", Pattern.CASE_INSENSITIVE);
    private static final Pattern ANY_ACTION_TAG_PATTERN = Pattern.compile("\\[\\[[A-Za-z_]+(?::[^\\]]*)?\\]\\]");
    private static final Pattern MARKDOWN_PATTERN = Pattern.compile("(\\*\\*|__|\\*|`|~~)");
    private static final Pattern TIME_TAG_PATTERN = Pattern.compile("\\[\\[TIME:(day|night|noon|midnight)\\]\\]", Pattern.CASE_INSENSITIVE);
    private static final Pattern WEATHER_TAG_PATTERN = Pattern.compile("\\[\\[WEATHER:(clear|rain|thunder)\\]\\]", Pattern.CASE_INSENSITIVE);
    private static final Pattern HEAL_TAG_PATTERN = Pattern.compile("\\[\\[HEAL\\]\\]", Pattern.CASE_INSENSITIVE);
    private static final Pattern CLEAR_TAG_PATTERN = Pattern.compile("\\[\\[CLEAR_HOSTILES(?::(\\d+))?\\]\\]", Pattern.CASE_INSENSITIVE);
    private static final Pattern ENERGY_TAG_PATTERN = Pattern.compile("\\[\\[ENERGY:(\\d+)\\]\\]", Pattern.CASE_INSENSITIVE);

    private static volatile boolean loaded = false;
    private static volatile boolean enabled = true;
    private static volatile String endpoint = "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions";
    private static volatile String model = "gemini-2.0-flash";
    private static volatile String apiKey = "";
    private static volatile String favoritePlayer = "";

    private BabaYagaLLMClient() {
    }

    public static boolean isFavoritePlayer(ServerPlayer player) {
        ensureConfigLoaded();
        if (player == null || favoritePlayer == null || favoritePlayer.isBlank()) return false;
        return favoritePlayer.equalsIgnoreCase(player.getScoreboardName());
    }

    public static synchronized void ensureConfigLoaded() {
        if (loaded) return;
        loaded = true;
        Properties props = new Properties();
        try {
            if (!Files.exists(CONFIG_PATH)) {
                if (CONFIG_PATH.getParent() != null) {
                    Files.createDirectories(CONFIG_PATH.getParent());
                }
                String template = """
                        # Baba Yaga AI Config (Free Tier - Google AI Studio Gemini, Groq, OpenRouter, etc.)
                        # Nunca guardes claves dentro del JAR. Pega tu clave GRATIS de https://aistudio.google.com/apikey
                        # (Si dejas api_key vacia, Baba Yaga usa automaticamente su motor local exacto sin internet).
                        enabled=true
                        endpoint=https://generativelanguage.googleapis.com/v1beta/openai/chat/completions
                        model=gemini-2.0-flash
                        api_key=
                        favorite_player=
                        """;
                Files.writeString(CONFIG_PATH, template, StandardCharsets.UTF_8);
            } else {
                try (InputStream in = Files.newInputStream(CONFIG_PATH)) {
                    props.load(in);
                }
                enabled = Boolean.parseBoolean(props.getProperty("enabled", "true").trim());
                endpoint = props.getProperty("endpoint", endpoint).trim();
                model = props.getProperty("model", model).trim();
                apiKey = props.getProperty("api_key", "").trim();
                favoritePlayer = props.getProperty("favorite_player", "").trim();
            }
        } catch (IOException e) {
            WitcheryExpansion.LOGGER.warn("[BabaYagaAI] Could not load {}: {}", CONFIG_PATH, e.getMessage());
        }
    }

    private static String resolveApiKey() {
        ensureConfigLoaded();
        if (apiKey != null && !apiKey.isEmpty()) return apiKey;
        String env = System.getenv("GEMINI_API_KEY");
        if (env != null && !env.isBlank()) return env.trim();
        env = System.getenv("WITCHERY_AI_API_KEY");
        if (env != null && !env.isBlank()) return env.trim();
        return "";
    }

    /**
     * Computes exact local grounding first, then optionally enriches it asynchronously via free-tier Gemini.
     * Callback is ALWAYS invoked on the server main thread.
     */
    public static void consultAsync(ServerPlayer player, String rawQuestion, Consumer<String> onReply) {
        String localFacts = BabaYagaMentor.consult(player, rawQuestion);
        String kbFacts = BabaYagaKnowledgeBase.retrieveContext(rawQuestion, 3, 900);
        String combinedFacts = kbFacts.isEmpty() ? localFacts : kbFacts + " | " + localFacts;
        String offlineReply = pickBestOfflineReply(rawQuestion, kbFacts, localFacts);
        String key = resolveApiKey();
        if (!enabled || key.isEmpty()) {
            onReply.accept(offlineReply);
            return;
        }

        String playerName = player.getScoreboardName();
        int favor = BabaYagaMentor.getFavor(player);
        boolean isFav = isFavoritePlayer(player);
        String favDirective = isFav
                ? playerName + " es tu APRENDIZ PREDILECTO/A: eres protectora y permisiva con él/ella. "
                  + "SOLO incluye etiquetas ocultas al final SI el jugador te PIDE EXPLICITAMENTE una acción o ítem físico real (NUNCA en preguntas informativas, NUNCA con IDs potion.* o brew.*): "
                  + "[[GIVE:namespace:item_id:cantidad]] (ej. [[GIVE:witchery:mysticbranch:1]], [[GIVE:witchery:boline:1]], [[GIVE:witchery_expansion:ritual_candle:4]], [[GIVE:witchery:witchhand:1]]), "
                  + "[[TIME:day|night|noon|midnight]], [[WEATHER:clear|rain|thunder]], [[HEAL]], [[CLEAR_HOSTILES:24]], [[ENERGY:200]]. "
                : "";
        String systemPrompt = "Eres Baba Yaga, enciclopedia viva y mentora suprema de Witchery y Witchery Expansion. "
                + "REGLAS ESTRICTAS: habla CLARO, CONCRETO y DIRECTO (2 a 4 frases cortas; hasta 95 palabras si das una receta o pasos). "
                + "Si preguntan por un ítem/ritual del mod base Witchery, enumera los ingredientes y requisitos exactos de HECHOS REALES y recuerda brevemente confirmar en JEI cualquier ajuste del fork 1.20.1. "
                + "PROHIBIDO usar Markdown (nada de **, *, `, # ni listas). "
                + "PROHIBIDO inventar recetas, ingredientes, poderes o IDs internos (nunca menciones witchery:potion.* ni witchery:brew.*). "
                + "PROHIBIDO hablar en acertijos o metáforas vagas. "
                + favDirective
                + "No bloqueas ningún conocimiento por moral ni por nivel. "
                + "Favor actual con " + playerName + ": " + favor + "/100. "
                + "HECHOS REALES: " + combinedFacts;
        String userPrompt = (rawQuestion == null || rawQuestion.isBlank())
                ? "¿Qué me aconsejas hacer ahora?"
                : rawQuestion.trim();

        var server = player.getServer();
        CompletableFuture.runAsync(() -> {
            String aiReply = callChatCompletion(systemPrompt, userPrompt, key);
            String finalReply = (aiReply != null && !aiReply.isBlank()) ? aiReply.trim() : offlineReply;
            if (server != null) {
                server.execute(() -> {
                    String cleanReply = isFav
                            ? processFavoriteSuperActions(player, userPrompt, finalReply)
                            : sanitizeChatText(finalReply);
                    onReply.accept(cleanReply);
                });
            }
        });
    }

    /**
     * Reuses the optional free-tier Gemini / OpenAI-compatible client for any Pantheon Deity statue
     * or /rezar hablar command. Always falls back to the deity's exact local grounded reply offline.
     */
    public static void consultDeityAsync(ServerPlayer player, String deityName, String personaDirective,
                                         String facts, String offlineReply, String rawQuestion,
                                         Consumer<String> onReply) {
        String key = resolveApiKey();
        if (!enabled || key.isEmpty()) {
            onReply.accept(offlineReply);
            return;
        }
        String systemPrompt = "Eres " + deityName + ", deidad del panteón de Witchery y Witchery Expansion. "
                + personaDirective + " "
                + "REGLAS ESTRICTAS: responde en español en 2 a 4 frases cortas y útiles (máx 90 palabras), "
                + "manteniendo tu carácter mientras ayudas concretamente al jugador a crecer usando los HECHOS REALES. "
                + "PROHIBIDO usar Markdown (nada de **, *, `, # ni listas). "
                + "PROHIBIDO inventar recetas, ítems, poderes o IDs inexistentes. "
                + "HECHOS REALES: " + facts;
        String userPrompt = (rawQuestion == null || rawQuestion.isBlank())
                ? "¿Cómo debo crecer en tu culto ahora mismo?"
                : rawQuestion.trim();

        var server = player.getServer();
        CompletableFuture.runAsync(() -> {
            String aiReply = callChatCompletion(systemPrompt, userPrompt, key);
            String finalReply = (aiReply != null && !aiReply.isBlank()) ? aiReply.trim() : offlineReply;
            if (server != null) {
                server.execute(() -> onReply.accept(sanitizeChatText(finalReply)));
            }
        });
    }

    private static String pickBestOfflineReply(String rawQuestion, String kbFacts, String localFacts) {
        if (kbFacts == null || kbFacts.isBlank()) return localFacts;
        String ql = rawQuestion == null ? "" : rawQuestion.toLowerCase(java.util.Locale.ROOT);
        boolean personalQuery = ql.contains("que hago") || ql.contains("qué hago") || ql.contains("progreso")
                || ql.contains("siguiente") || ql.contains("me falta") || ql.contains("capitulo") || ql.contains("capítulo")
                || ql.contains("favor") || ql.contains("mi nivel") || ql.contains("mi senda") || ql.contains("mi familiar");
        if (personalQuery) return localFacts;
        return kbFacts;
    }

    private static String stripAllActionTags(String text) {
        if (text == null) return "";
        String s = GIVE_TAG_PATTERN.matcher(text).replaceAll("");
        s = TIME_TAG_PATTERN.matcher(s).replaceAll("");
        s = WEATHER_TAG_PATTERN.matcher(s).replaceAll("");
        s = HEAL_TAG_PATTERN.matcher(s).replaceAll("");
        s = CLEAR_TAG_PATTERN.matcher(s).replaceAll("");
        s = ENERGY_TAG_PATTERN.matcher(s).replaceAll("");
        s = ANY_ACTION_TAG_PATTERN.matcher(s).replaceAll("");
        return s.trim();
    }

    private static String sanitizeChatText(String text) {
        String s = stripAllActionTags(text);
        s = MARKDOWN_PATTERN.matcher(s).replaceAll("");
        s = s.replaceAll("(?m)^#{1,6}\\s+", "");
        s = s.replaceAll("\\s{2,}", " ");
        s = dedupeRepeatedText(s);
        return s.trim();
    }

    private static boolean playerAskedForItem(String userPrompt) {
        if (userPrompt == null || userPrompt.isBlank()) return false;
        String ql = userPrompt.toLowerCase(java.util.Locale.ROOT);
        return ql.contains("dame") || ql.contains("regala") || ql.contains("entrega")
                || ql.contains("pasame") || ql.contains("pásame") || ql.contains("consigueme")
                || ql.contains("consígueme") || ql.contains("quiero ") || ql.contains("necesito ")
                || ql.contains("give ") || ql.contains("traeme") || ql.contains("tráeme");
    }

    private static String processFavoriteSuperActions(ServerPlayer player, String userPrompt, String text) {
        var sl = player.serverLevel();
        boolean gaveItem = false;
        boolean askedForItem = playerAskedForItem(userPrompt);

        // 1. [[GIVE:ns:id:count]] — only execute when player actually asked for an item & never for pseudo-IDs
        if (askedForItem) {
            Matcher gm = GIVE_TAG_PATTERN.matcher(text);
            if (gm.find()) {
                String id = gm.group(1);
                if (!id.contains("potion.") && !id.contains("brew.")) {
                    gaveItem = giveItemById(player, id, parseClampedInt(gm.group(2), 1, 1, 8));
                }
            }

            // Direct safety-net if LLM omitted tag when favorite explicitly asked for mystic branch
            if (!gaveItem && userPrompt != null) {
                String ql = userPrompt.toLowerCase(java.util.Locale.ROOT);
                if (ql.contains("mystic branch") || ql.contains("rama mistica") || ql.contains("rama mística")) {
                    giveItemById(player, "witchery:mysticbranch", 1);
                }
            }
        }

        // 2. [[TIME:...]]
        Matcher tm = TIME_TAG_PATTERN.matcher(text);
        if (tm.find()) {
            long ticks = switch (tm.group(1)) {
                case "day" -> 1000L;
                case "noon" -> 6000L;
                case "night" -> 13000L;
                case "midnight" -> 18000L;
                default -> 1000L;
            };
            sl.setDayTime(ticks);
        }

        // 3. [[WEATHER:...]]
        Matcher wm = WEATHER_TAG_PATTERN.matcher(text);
        if (wm.find()) {
            switch (wm.group(1)) {
                case "clear" -> sl.setWeatherParameters(6000, 0, false, false);
                case "rain" -> sl.setWeatherParameters(0, 6000, true, false);
                case "thunder" -> sl.setWeatherParameters(0, 6000, true, true);
            }
        }

        // 4. [[HEAL]]
        if (HEAL_TAG_PATTERN.matcher(text).find()) {
            player.setHealth(player.getMaxHealth());
            player.getFoodData().setFoodLevel(20);
            player.getFoodData().setSaturation(20f);
            player.clearFire();
            player.getActiveEffects().stream()
                    .filter(e -> !e.getEffect().isBeneficial())
                    .map(net.minecraft.world.effect.MobEffectInstance::getEffect)
                    .toList()
                    .forEach(player::removeEffect);
        }

        // 5. [[CLEAR_HOSTILES:radius]]
        Matcher cm = CLEAR_TAG_PATTERN.matcher(text);
        if (cm.find()) {
            int r = parseClampedInt(cm.group(1), 24, 6, 48);
            sl.getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class,
                    new net.minecraft.world.phys.AABB(player.blockPosition()).inflate(r))
                    .forEach(net.minecraft.world.entity.Entity::discard);
        }

        // 6. [[ENERGY:amount]]
        Matcher em = ENERGY_TAG_PATTERN.matcher(text);
        if (em.find()) {
            int amt = parseClampedInt(em.group(1), 150, 10, 500);
            com.brianchirinos.witcheryexpansion.capability.MagicDataProvider.get(player).ifPresent(d -> {
                d.addInfusionEnergy(amt);
                com.brianchirinos.witcheryexpansion.network.ModNetwork.syncToClient(player);
            });
        }

        String clean = sanitizeChatText(text);
        return clean.isBlank() ? "Hecho, aprendiz." : clean;
    }

    private static String dedupeRepeatedText(String text) {
        if (text == null || text.isBlank()) return "";
        String[] blocks = text.trim().split("\\r?\\n\\s*\\r?\\n");
        java.util.LinkedHashSet<String> seen = new java.util.LinkedHashSet<>();
        java.util.List<String> kept = new java.util.ArrayList<>();
        for (String b : blocks) {
            String trimmed = b.trim();
            if (trimmed.isEmpty()) continue;
            String key = trimmed.replaceAll("\\s+", " ").toLowerCase(java.util.Locale.ROOT);
            if (seen.add(key)) {
                kept.add(trimmed);
            }
        }
        String joined = String.join("\n", kept).trim();
        // Also collapse an exact half-and-half duplicate with single newline or space
        String[] lines = joined.split("\\r?\\n");
        if (lines.length == 2 && lines[0].trim().equalsIgnoreCase(lines[1].trim())) {
            return lines[0].trim();
        }
        return joined;
    }

    private static int parseClampedInt(String raw, int def, int min, int max) {
        if (raw == null) return def;
        try {
            return Math.max(min, Math.min(max, Integer.parseInt(raw)));
        } catch (NumberFormatException ignored) {
            return def;
        }
    }

    private static boolean giveItemById(ServerPlayer player, String itemId, int count) {
        ResourceLocation rl = ResourceLocation.tryParse(itemId);
        if (rl == null) return false;
        Item item = ForgeRegistries.ITEMS.getValue(rl);
        if (item == null || item == Items.AIR) return false;
        ItemStack gift = new ItemStack(item, count);
        if (!player.getInventory().add(gift)) {
            player.drop(gift, false);
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 0.9f, 1.2f);
        return true;
    }

    private static String callChatCompletion(String systemPrompt, String userPrompt, String key) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(endpoint);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setRequestProperty("Authorization", "Bearer " + key);

            JsonObject sysMsg = new JsonObject();
            sysMsg.addProperty("role", "system");
            sysMsg.addProperty("content", systemPrompt);

            JsonObject usrMsg = new JsonObject();
            usrMsg.addProperty("role", "user");
            usrMsg.addProperty("content", userPrompt);

            JsonArray messages = new JsonArray();
            messages.add(sysMsg);
            messages.add(usrMsg);

            JsonObject body = new JsonObject();
            body.addProperty("model", model);
            body.add("messages", messages);
            body.addProperty("max_tokens", 450);
            body.addProperty("temperature", 0.6);

            // Prevent reasoning models from wasting tokens on hidden thoughts (OpenRouter compatible)
            if (endpoint.contains("openrouter.ai")) {
                JsonObject reasoning = new JsonObject();
                reasoning.addProperty("exclude", true);
                reasoning.addProperty("max_tokens", 0);
                body.add("reasoning", reasoning);
            }

            byte[] payload = body.toString().getBytes(StandardCharsets.UTF_8);
            try (OutputStream out = conn.getOutputStream()) {
                out.write(payload);
            }

            int code = conn.getResponseCode();
            if (code != 200) {
                WitcheryExpansion.LOGGER.warn("[BabaYagaAI] HTTP {} from endpoint {}; falling back to local mentor.", code, endpoint);
                return null;
            }

            String response = new String(conn.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            JsonObject root = JsonParser.parseString(response).getAsJsonObject();
            JsonArray choices = root.getAsJsonArray("choices");
            if (choices != null && !choices.isEmpty()) {
                JsonObject msg = choices.get(0).getAsJsonObject().getAsJsonObject("message");
                if (msg != null && msg.has("content") && !msg.get("content").isJsonNull()) {
                    String content = msg.get("content").getAsString();
                    if (!content.isBlank()) {
                        return content;
                    }
                }
                WitcheryExpansion.LOGGER.warn("[BabaYagaAI] Empty/null content from model {} (finish_reason={}); falling back.",
                        root.has("model") && !root.get("model").isJsonNull() ? root.get("model").getAsString() : model,
                        choices.get(0).getAsJsonObject().has("finish_reason") ? choices.get(0).getAsJsonObject().get("finish_reason") : "?");
            }
        } catch (Exception e) {
            WitcheryExpansion.LOGGER.warn("[BabaYagaAI] Fallback to local mentor: {}", e.getMessage());
        } finally {
            if (conn != null) conn.disconnect();
        }
        return null;
    }
}

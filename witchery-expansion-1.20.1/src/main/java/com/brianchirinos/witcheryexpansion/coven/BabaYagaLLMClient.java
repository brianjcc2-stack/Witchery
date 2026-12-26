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
    private static final Pattern GIVE_TAG_PATTERN = Pattern.compile("\\[\\[GIVE:([a-z0-9_]+:[a-z0-9_]+)(?::(\\d+))?\\]\\]");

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
        String key = resolveApiKey();
        if (!enabled || key.isEmpty()) {
            onReply.accept(localFacts);
            return;
        }

        String playerName = player.getScoreboardName();
        int favor = BabaYagaMentor.getFavor(player);
        boolean isFav = isFavoritePlayer(player);
        String favDirective = isFav
                ? playerName + " es tu APRENDIZ PREDILECTO/A: eres protectora y permisiva con él/ella. "
                  + "Si pide o necesita un ítem concreto del mod o vanilla, entrégaselo añadiendo AL FINAL de tu respuesta la etiqueta exacta [[GIVE:namespace:item_id:cantidad]] "
                  + "(ejemplos: [[GIVE:witchery_expansion:mystic_branch:1]], [[GIVE:witchery_expansion:boline:1]], [[GIVE:witchery_expansion:arcane_grimoire:1]], "
                  + "[[GIVE:witchery_expansion:ritual_candle:4]], [[GIVE:witchery_expansion:custom_brew_flask:1]], [[GIVE:witchery_expansion:familiar_charm:1]], "
                  + "[[GIVE:witchery_expansion:soul_infusion_focus:1]], [[GIVE:witchery_expansion:tarot_deck:1]], [[GIVE:witchery_expansion:enchanted_broom:1]], "
                  + "[[GIVE:witchery_expansion:taglock_kit:2]], [[GIVE:witchery_expansion:voodoo_poppet:1]]). Solo entrega 1 etiqueta si la pide. "
                : "";
        String systemPrompt = "Eres Baba Yaga, mentora suprema de Witchery y Witchery Expansion. "
                + "REGLAS ESTRICTAS DE ESTILO: habla CLARO, CONCRETO y DIRECTO (1 o 2 frases cortas, máximo 35 palabras). "
                + "PROHIBIDO hablar en acertijos, metáforas vagas, poesía o frases abstractas como 'el bosque susurra'. Da respuestas prácticas con nombres reales de ítems, pasos o teclas. "
                + favDirective
                + "No bloqueas ningún conocimiento por moral ni por nivel. "
                + "Favor actual con " + playerName + ": " + favor + "/100. "
                + "HECHOS REALES: " + localFacts;
        String userPrompt = (rawQuestion == null || rawQuestion.isBlank())
                ? "¿Qué me aconsejas hacer ahora?"
                : rawQuestion.trim();

        var server = player.getServer();
        CompletableFuture.runAsync(() -> {
            String aiReply = callChatCompletion(systemPrompt, userPrompt, key);
            String finalReply = (aiReply != null && !aiReply.isBlank()) ? aiReply.trim() : localFacts;
            if (server != null) {
                server.execute(() -> {
                    String cleanReply = isFav ? processFavoriteGiftTags(player, finalReply) : stripGiftTags(finalReply);
                    onReply.accept(cleanReply);
                });
            }
        });
    }

    private static String stripGiftTags(String text) {
        return GIVE_TAG_PATTERN.matcher(text).replaceAll("").trim();
    }

    private static String processFavoriteGiftTags(ServerPlayer player, String text) {
        Matcher m = GIVE_TAG_PATTERN.matcher(text);
        if (m.find()) {
            String itemId = m.group(1);
            int count = 1;
            if (m.group(2) != null) {
                try {
                    count = Math.max(1, Math.min(8, Integer.parseInt(m.group(2))));
                } catch (NumberFormatException ignored) {
                }
            }
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(itemId));
            if (item != null && item != Items.AIR) {
                ItemStack gift = new ItemStack(item, count);
                if (!player.getInventory().add(gift)) {
                    player.drop(gift, false);
                }
                player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                        SoundSource.PLAYERS, 0.9f, 1.2f);
            }
        }
        String clean = stripGiftTags(text);
        return clean.isBlank() ? "Ahí lo tienes, aprendiz. Úsalo bien." : clean;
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
            body.addProperty("max_tokens", 200);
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

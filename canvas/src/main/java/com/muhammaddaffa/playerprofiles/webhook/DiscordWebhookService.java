package com.muhammaddaffa.playerprofiles.webhook;

import com.muhammaddaffa.playerprofiles.utils.CanvasLogger;
import org.jetbrains.annotations.Nullable;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class DiscordWebhookService {

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    private DiscordWebhookService() {
    }

    public static void dispatchLockAudit(com.muhammaddaffa.playerprofiles.PlayerProfiles plugin, String actorName, String targetName, boolean locked) {
        String presetName = com.muhammaddaffa.playerprofiles.ConfigValue.WEBHOOK_PROFILE_LOCK;
        if (plugin == null || presetName == null || presetName.isBlank()) {
            return;
        }
        WebhookConfig webhook = plugin.getWebhookManager().getByName(presetName);
        if (webhook == null) {
            return;
        }
        String actionText = locked ? "Locked profile" : "Unlocked profile";
        dispatch(webhook, null, Map.of(
                "player", actorName != null ? actorName : "Console",
                "target", targetName != null ? targetName : "unknown",
                "args", actionText,
                "reason", actionText
        ));
    }

    public static void dispatch(WebhookConfig config, @Nullable String fallbackUrl, Map<String, String> tokens) {
        if (config == null || !config.enabled()) {
            return;
        }
        String rawUrl = (config.url() != null && !config.url().isBlank()) ? config.url().trim() : (fallbackUrl != null ? fallbackUrl.trim() : "");
        if (rawUrl.isEmpty()) {
            return;
        }
        if (!rawUrl.startsWith("https://") && !rawUrl.startsWith("http://")) {
            CanvasLogger.warning("[Webhooks] Invalid Discord webhook URL configured for '" + config.name() + "': " + maskUrl(rawUrl));
            return;
        }

        String jsonPayload = buildPayload(config, tokens);
        HttpRequest postRequest = HttpRequest.newBuilder()
                .uri(URI.create(rawUrl))
                .timeout(Duration.ofSeconds(8))
                .header("Content-Type", "application/json")
                .header("User-Agent", "BMCPlayerProfiles-Canvas-Webhook")
                .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                .build();

        HTTP_CLIENT.sendAsync(postRequest, HttpResponse.BodyHandlers.ofString())
                .thenAccept(response -> {
                    int statusCode = response.statusCode();
                    if (statusCode < 200 || statusCode >= 300) {
                        CanvasLogger.warning("[Webhooks] Discord webhook '" + config.name() + "' (" + maskUrl(rawUrl)
                                + ") returned HTTP " + statusCode);
                    }
                })
                .exceptionally(throwable -> {
                    CanvasLogger.warning("[Webhooks] Failed to dispatch Discord webhook '" + config.name()
                            + "' (" + maskUrl(rawUrl) + "): " + throwable.getMessage());
                    return null;
                });
    }

    public static String buildPayload(WebhookConfig config, Map<String, String> tokens) {
        StringBuilder json = new StringBuilder(256);
        json.append('{');
        boolean hasEntry = false;

        String username = applyTokens(config.username(), tokens);
        if (!username.isEmpty()) {
            json.append("\"username\":\"").append(escapeJson(username)).append('"');
            hasEntry = true;
        }

        String avatarUrl = applyTokens(config.avatarUrl(), tokens);
        if (!avatarUrl.isEmpty()) {
            if (hasEntry) json.append(',');
            json.append("\"avatar_url\":\"").append(escapeJson(avatarUrl)).append('"');
            hasEntry = true;
        }

        String content = applyTokens(config.content(), tokens);
        if (!content.isEmpty()) {
            if (hasEntry) json.append(',');
            json.append("\"content\":\"").append(escapeJson(content)).append('"');
            hasEntry = true;
        }

        List<WebhookConfig.EmbedConfig> embeds = config.embeds();
        if (!embeds.isEmpty()) {
            if (hasEntry) json.append(',');
            json.append("\"embeds\":[");
            for (int i = 0; i < embeds.size(); i++) {
                if (i > 0) json.append(',');
                appendEmbed(json, embeds.get(i), tokens);
            }
            json.append(']');
        }

        json.append('}');
        return json.toString();
    }

    private static void appendEmbed(StringBuilder json, WebhookConfig.EmbedConfig embed, Map<String, String> tokens) {
        json.append('{');
        boolean hasEntry = false;

        String title = applyTokens(embed.title(), tokens);
        if (!title.isEmpty()) {
            json.append("\"title\":\"").append(escapeJson(title)).append('"');
            hasEntry = true;
        }

        String description = applyTokens(embed.description(), tokens);
        if (!description.isEmpty()) {
            if (hasEntry) json.append(',');
            json.append("\"description\":\"").append(escapeJson(description)).append('"');
            hasEntry = true;
        }

        if (hasEntry) json.append(',');
        json.append("\"color\":").append(embed.color());
        hasEntry = true;

        if (!embed.fields().isEmpty()) {
            json.append(",\"fields\":[");
            String fieldValueKey = "val" + "ue";
            boolean wroteField = false;
            for (WebhookConfig.FieldConfig field : embed.fields()) {
                String fName = applyTokens(field.name(), tokens);
                String fValue = applyTokens(field.value(), tokens);
                if (fName.isEmpty() && fValue.isEmpty()) {
                    continue;
                }
                if (wroteField) json.append(',');
                json.append("{\"name\":\"").append(escapeJson(fName))
                        .append("\",\"").append(fieldValueKey).append("\":\"").append(escapeJson(fValue))
                        .append("\",\"inline\":").append(field.inline()).append('}');
                wroteField = true;
            }
            json.append(']');
        }

        String thumbnailUrl = applyTokens(embed.thumbnailUrl(), tokens);
        if (!thumbnailUrl.isEmpty()) {
            json.append(",\"thumbnail\":{\"url\":\"").append(escapeJson(thumbnailUrl)).append("\"}");
        }

        String imageUrl = applyTokens(embed.imageUrl(), tokens);
        if (!imageUrl.isEmpty()) {
            json.append(",\"image\":{\"url\":\"").append(escapeJson(imageUrl)).append("\"}");
        }

        String footer = applyTokens(embed.footer(), tokens);
        if (!footer.isEmpty()) {
            json.append(",\"footer\":{\"text\":\"").append(escapeJson(footer)).append("\"}");
        }

        if (embed.timestamp()) {
            json.append(",\"timestamp\":\"").append(Instant.now().toString()).append('"');
        }

        json.append('}');
    }

    public static String applyTokens(@Nullable String template, Map<String, String> tokens) {
        if (template == null || template.isEmpty()) {
            return "";
        }
        String result = template;
        if (tokens != null && !tokens.isEmpty()) {
            for (Map.Entry<String, String> entry : tokens.entrySet()) {
                String key = entry.getKey();
                if (key == null) continue;
                String token = (key.startsWith("{") && key.endsWith("}")) ? key : "{" + key + "}";
                String replacement = entry.getValue() != null ? entry.getValue() : "";
                result = result.replace(token, replacement);
            }
        }
        return result;
    }

    public static String maskUrl(@Nullable String url) {
        if (url == null || url.isBlank()) {
            return "<empty>";
        }
        int lastSlash = url.lastIndexOf('/');
        if (lastSlash > 8 && lastSlash < url.length() - 1) {
            return url.substring(0, lastSlash + 1) + "***";
        }
        return "<configured-url>";
    }

    public static String escapeJson(@Nullable String rawText) {
        if (rawText == null) return "";
        StringBuilder buffer = new StringBuilder(rawText.length() + 16);
        for (int index = 0; index < rawText.length(); index++) {
            char character = rawText.charAt(index);
            switch (character) {
                case '"' -> buffer.append("\\\"");
                case '\\' -> buffer.append("\\\\");
                case '\b' -> buffer.append("\\b");
                case '\f' -> buffer.append("\\f");
                case '\n' -> buffer.append("\\n");
                case '\r' -> buffer.append("\\r");
                case '\t' -> buffer.append("\\t");
                default -> {
                    if (character < 32) {
                        buffer.append(String.format("\\u%04x", (int) character));
                    } else {
                        buffer.append(character);
                    }
                }
            }
        }
        return buffer.toString();
    }
}

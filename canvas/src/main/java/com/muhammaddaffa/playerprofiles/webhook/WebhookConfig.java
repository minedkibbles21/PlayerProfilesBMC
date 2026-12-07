package com.muhammaddaffa.playerprofiles.webhook;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public record WebhookConfig(
        String name,
        boolean enabled,
        String url,
        String username,
        String avatarUrl,
        String content,
        List<EmbedConfig> embeds
) {

    public record EmbedConfig(
            String title,
            String description,
            int color,
            String thumbnailUrl,
            String imageUrl,
            String footer,
            boolean timestamp,
            List<FieldConfig> fields
    ) {
    }

    public record FieldConfig(
            String name,
            String value,
            boolean inline
    ) {
    }

    public static WebhookConfig parse(String name, FileConfiguration yaml) {
        boolean enabled = yaml.getBoolean("enabled", true);
        String url = yaml.getString("url", "");
        String username = yaml.getString("username", "BMCPlayerProfiles");
        String avatarUrl = yaml.getString("avatarUrl", "");
        String content = yaml.getString("content", "");

        List<EmbedConfig> embedConfigs = new ArrayList<>();
        for (Map<?, ?> embedMap : yaml.getMapList("embeds")) {
            embedConfigs.add(new EmbedConfig(
                    stringValue(embedMap.get("title"), ""),
                    stringValue(embedMap.get("description"), ""),
                    parseColor(embedMap.get("color"), 0xFF1744),
                    stringValue(embedMap.get("thumbnailUrl"), ""),
                    stringValue(embedMap.get("imageUrl"), ""),
                    stringValue(embedMap.get("footer"), ""),
                    boolValue(embedMap.get("timestamp"), true),
                    parseFields(embedMap.get("fields"))
            ));
        }

        if (embedConfigs.isEmpty() && yaml.isConfigurationSection("embed")) {
            ConfigurationSection section = yaml.getConfigurationSection("embed");
            if (section != null) {
                embedConfigs.add(new EmbedConfig(
                        section.getString("title", ""),
                        section.getString("description", ""),
                        parseColor(section.get("color"), 0xFF1744),
                        section.getString("thumbnailUrl", ""),
                        section.getString("imageUrl", ""),
                        section.getString("footer", ""),
                        section.getBoolean("timestamp", true),
                        parseFields(section.getMapList("fields"))
                ));
            }
        }

        return new WebhookConfig(name, enabled, url, username, avatarUrl, content, Collections.unmodifiableList(embedConfigs));
    }

    private static List<FieldConfig> parseFields(@Nullable Object rawFields) {
        if (!(rawFields instanceof List<?> fieldList) || fieldList.isEmpty()) {
            return Collections.emptyList();
        }
        List<FieldConfig> fieldConfigs = new ArrayList<>();
        for (Object fieldEntry : fieldList) {
            if (fieldEntry instanceof Map<?, ?> fieldMap) {
                String fieldName = stringValue(fieldMap.get("name"), "");
                String fieldValue = stringValue(fieldMap.get("value"), "");
                boolean inline = boolValue(fieldMap.get("inline"), false);
                if (!fieldName.isEmpty() || !fieldValue.isEmpty()) {
                    fieldConfigs.add(new FieldConfig(fieldName, fieldValue, inline));
                }
            }
        }
        return Collections.unmodifiableList(fieldConfigs);
    }

    public static int parseColor(@Nullable Object rawColor, int fallbackRgb) {
        if (rawColor instanceof Number number) {
            return number.intValue() & 0xFFFFFF;
        }
        if (rawColor instanceof String text) {
            String clean = text.trim();
            if (clean.startsWith("#")) {
                clean = clean.substring(1);
            } else if (clean.startsWith("0x") || clean.startsWith("0X")) {
                clean = clean.substring(2);
            }
            if (!clean.isEmpty()) {
                try {
                    return Integer.parseInt(clean, 16) & 0xFFFFFF;
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return fallbackRgb;
    }

    private static String stringValue(@Nullable Object value, String fallback) {
        return value != null ? String.valueOf(value) : fallback;
    }

    private static boolean boolValue(@Nullable Object value, boolean fallback) {
        if (value instanceof Boolean bool) {
            return bool;
        }
        if (value instanceof String text) {
            return Boolean.parseBoolean(text);
        }
        return fallback;
    }
}

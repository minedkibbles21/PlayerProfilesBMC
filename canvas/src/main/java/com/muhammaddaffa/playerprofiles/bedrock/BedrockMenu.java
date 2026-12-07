package com.muhammaddaffa.playerprofiles.bedrock;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record BedrockMenu(
        String fileName,
        FormType formType,
        String title,
        String content,
        boolean showAvatarHeader,
        List<BedrockButton> buttons,
        @Nullable ModalSpec modal,
        List<BedrockElement> elements,
        List<String> submitActions
) {

    public enum FormType {
        SIMPLE, MODAL, CUSTOM
    }

    public enum IconType {
        NONE, URL, PATH
    }

    public enum ElementType {
        DROPDOWN, INPUT, TOGGLE, SLIDER, LABEL
    }

    public record ConditionSpec(
            @Nullable String permission,
            @Nullable Boolean zmenuRequired,
            @Nullable Boolean targetLockedRequired,
            List<String> successActions,
            List<String> denyActions
    ) {
    }

    public record BedrockButton(
            String id,
            String text,
            IconType iconType,
            String icon,
            boolean onlyOwner,
            boolean onlyVisitor,
            boolean usePermission,
            String permission,
            int priority,
            List<String> actions,
            @Nullable ConditionSpec condition
    ) {
    }

    public record ModalSpec(
            String button1,
            String button2,
            List<String> button1Actions,
            List<String> button2Actions
    ) {
    }

    public record BedrockElement(
            String id,
            ElementType type,
            String label,
            String placeholder,
            String defaultValue,
            List<String> options,
            float min,
            float max,
            float step
    ) {
    }

    private static final Pattern TAG_HEX_PATTERN = Pattern.compile("(?:&#|\\{#|<#)([0-9a-fA-F]{6})[}>]?");
    private static final Pattern MINIMESSAGE_STRIP_PATTERN = Pattern.compile("</?[a-zA-Z0-9_#/:!-]+>");
    private static final int[][] BEDROCK_PALETTE = {
            {0x00, 0x00, 0x00}, // 0 black
            {0x00, 0x00, 0xAA}, // 1 dark_blue
            {0x00, 0xAA, 0x00}, // 2 dark_green
            {0x00, 0xAA, 0xAA}, // 3 dark_aqua
            {0xAA, 0x00, 0x00}, // 4 dark_red
            {0xAA, 0x00, 0xAA}, // 5 dark_purple
            {0xFF, 0xAA, 0x00}, // 6 gold
            {0xAA, 0xAA, 0xAA}, // 7 gray
            {0x55, 0x55, 0x55}, // 8 dark_gray
            {0x55, 0x55, 0xFF}, // 9 blue
            {0x55, 0xFF, 0x55}, // a green
            {0x55, 0xFF, 0xFF}, // b aqua
            {0xFF, 0x55, 0x55}, // c red
            {0xFF, 0x55, 0xFF}, // d light_purple
            {0xFF, 0xFF, 0x55}, // e yellow
            {0xFF, 0xFF, 0xFF}  // f white
    };
    private static final char[] BEDROCK_CODES = "0123456789abcdef".toCharArray();

    public static BedrockMenu parse(String fileName, FileConfiguration yaml) {
        FormType formType = parseEnum(yaml.getString("formType", "SIMPLE"), FormType.SIMPLE);
        String title = yaml.getString("title", "Profile");
        String content = readContent(yaml, "content");
        boolean showAvatarHeader = yaml.getBoolean("showAvatarHeader", false);

        List<BedrockButton> buttons = new ArrayList<>();
        ConfigurationSection buttonsSec = yaml.getConfigurationSection("buttons");
        if (buttonsSec != null) {
            for (String key : buttonsSec.getKeys(false)) {
                ConfigurationSection btn = buttonsSec.getConfigurationSection(key);
                if (btn == null) continue;
                String text = readContent(btn, "text");
                IconType iconType = parseEnum(btn.getString("iconType", "NONE"), IconType.NONE);
                String icon = btn.getString("icon", "");
                boolean onlyOwner = btn.getBoolean("onlyOwner", false);
                boolean onlyVisitor = btn.getBoolean("onlyVisitor", false);
                boolean usePermission = btn.getBoolean("usePermission", false);
                String permission = btn.getString("permission", "");
                int priority = btn.getInt("priority", 100);
                List<String> actions = btn.getStringList("actions");
                ConditionSpec condition = parseCondition(btn.getConfigurationSection("condition"));
                if (condition == null && (btn.isList("success") || btn.isList("deny"))) {
                    condition = new ConditionSpec(
                            usePermission && !permission.isBlank() ? permission : null,
                            null,
                            null,
                            btn.getStringList("success"),
                            btn.getStringList("deny")
                    );
                }
                buttons.add(new BedrockButton(
                        key, text, iconType, icon, onlyOwner, onlyVisitor, usePermission, permission,
                        priority, Collections.unmodifiableList(actions), condition
                ));
            }
            buttons.sort(Comparator.comparingInt(BedrockButton::priority));
        }

        ModalSpec modal = null;
        if (formType == FormType.MODAL || yaml.isConfigurationSection("modal")) {
            ConfigurationSection modalSec = yaml.isConfigurationSection("modal") ? yaml.getConfigurationSection("modal") : yaml;
            if (modalSec != null) {
                modal = new ModalSpec(
                        modalSec.getString("button1", "Yes"),
                        modalSec.getString("button2", "No"),
                        modalSec.getStringList("button1Actions"),
                        modalSec.getStringList("button2Actions")
                );
            }
        }

        List<BedrockElement> elements = new ArrayList<>();
        ConfigurationSection elemSec = yaml.getConfigurationSection("elements");
        if (elemSec != null) {
            for (String key : elemSec.getKeys(false)) {
                ConfigurationSection e = elemSec.getConfigurationSection(key);
                if (e == null) continue;
                elements.add(new BedrockElement(
                        key,
                        parseEnum(e.getString("type", "INPUT"), ElementType.INPUT),
                        e.getString("label", key),
                        e.getString("placeholder", ""),
                        e.getString("default", ""),
                        e.getStringList("options"),
                        (float) e.getDouble("min", 0.0),
                        (float) e.getDouble("max", 100.0),
                        (float) e.getDouble("step", 1.0)
                ));
            }
        }

        List<String> submitActions = yaml.getStringList("submitActions");
        return new BedrockMenu(
                fileName,
                formType,
                title,
                content,
                showAvatarHeader,
                Collections.unmodifiableList(buttons),
                modal,
                Collections.unmodifiableList(elements),
                Collections.unmodifiableList(submitActions)
        );
    }

    public static String toBedrockText(@Nullable String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        String normalized = TAG_HEX_PATTERN.matcher(input).replaceAll(match -> nearestBedrockCode(match.group(1)));
        normalized = normalized.replaceAll("(?i)<black>", "&0")
                .replaceAll("(?i)<dark_blue>", "&1")
                .replaceAll("(?i)<dark_green>", "&2")
                .replaceAll("(?i)<dark_aqua>", "&3")
                .replaceAll("(?i)<dark_red>", "&4")
                .replaceAll("(?i)<dark_purple>", "&5")
                .replaceAll("(?i)<gold>", "&6")
                .replaceAll("(?i)<gray>", "&7")
                .replaceAll("(?i)<dark_gray>", "&8")
                .replaceAll("(?i)<blue>", "&9")
                .replaceAll("(?i)<green>", "&a")
                .replaceAll("(?i)<aqua>", "&b")
                .replaceAll("(?i)<red>", "&c")
                .replaceAll("(?i)<light_purple>", "&d")
                .replaceAll("(?i)<yellow>", "&e")
                .replaceAll("(?i)<white>", "&f")
                .replaceAll("(?i)<bold>|<b>", "&l")
                .replaceAll("(?i)<italic>|<i>", "&o")
                .replaceAll("(?i)<reset>", "&r");
        normalized = MINIMESSAGE_STRIP_PATTERN.matcher(normalized).replaceAll("");
        StringBuilder out = new StringBuilder(normalized.length());
        char[] chars = normalized.toCharArray();
        for (int i = 0; i < chars.length; i++) {
            if ((chars[i] == '&' || chars[i] == '\u00A7') && i + 1 < chars.length) {
                char code = Character.toLowerCase(chars[i + 1]);
                if ((code >= '0' && code <= '9') || (code >= 'a' && code <= 'f') || code == 'l' || code == 'o' || code == 'k' || code == 'r') {
                    out.append('\u00A7').append(code);
                    i++;
                    continue;
                }
            }
            out.append(chars[i]);
        }
        return out.toString();
    }

    private static String nearestBedrockCode(String hex) {
        int r = Integer.parseInt(hex.substring(0, 2), 16);
        int g = Integer.parseInt(hex.substring(2, 4), 16);
        int b = Integer.parseInt(hex.substring(4, 6), 16);
        int bestIdx = 15;
        int bestDist = Integer.MAX_VALUE;
        for (int i = 0; i < BEDROCK_PALETTE.length; i++) {
            int dr = r - BEDROCK_PALETTE[i][0];
            int dg = g - BEDROCK_PALETTE[i][1];
            int db = b - BEDROCK_PALETTE[i][2];
            int dist = dr * dr + dg * dg + db * db;
            if (dist < bestDist) {
                bestDist = dist;
                bestIdx = i;
            }
        }
        return "\u00A7" + BEDROCK_CODES[bestIdx];
    }

    private static String readContent(ConfigurationSection section, String key) {
        if (section.isList(key)) {
            return String.join("\n", section.getStringList(key));
        }
        return section.getString(key, "");
    }

    @Nullable
    private static ConditionSpec parseCondition(@Nullable ConfigurationSection sec) {
        if (sec == null) {
            return null;
        }
        Boolean zmenuReq = sec.contains("zmenu") ? sec.getBoolean("zmenu") : null;
        Boolean lockedReq = sec.contains("locked") ? sec.getBoolean("locked") : null;
        return new ConditionSpec(
                sec.getString("permission"),
                zmenuReq,
                lockedReq,
                sec.getStringList("success"),
                sec.getStringList("deny")
        );
    }

    private static <E extends Enum<E>> E parseEnum(@Nullable String value, E fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Enum.valueOf(fallback.getDeclaringClass(), value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return fallback;
        }
    }
}

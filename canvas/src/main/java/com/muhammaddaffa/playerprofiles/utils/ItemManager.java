package com.muhammaddaffa.playerprofiles.utils;

import com.muhammaddaffa.playerprofiles.inventory.CanvasMenu;
import com.muhammaddaffa.playerprofiles.inventory.ProfileTarget;
import com.muhammaddaffa.playerprofiles.inventory.items.GUIItem;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ItemManager {

    public static ItemStack createItem(GUIItem guiEntry, Player player, ProfileTarget target) {
        if (guiEntry.material().isBlank()) return errorItem(guiEntry);

        ItemStack stack;
        if (guiEntry.material().contains(";")) {
            String[] parts = guiEntry.material().split(";", 2);
            if (parts[1].isBlank()) return errorItem(guiEntry);
            switch (parts[0].toUpperCase(Locale.ROOT)) {
                case "SLOT", "SLOTS" -> {
                    ItemStack slotStack = slotItem(guiEntry, target, parts[1]);
                    if (slotStack.getType() == Material.AIR) return slotStack;
                    stack = slotStack;
                }
                case "HEAD", "HEADS" -> stack = buildHead(guiEntry, player, target, parts[1]);
                default -> {
                    return errorItem(guiEntry);
                }
            }
        } else {
            Material material = Material.matchMaterial(guiEntry.material().trim());
            if (material == null) return errorItem(guiEntry);
            stack = new ItemStack(material);
            if (stack.getType().isAir()) return stack;
            if (stack.getItemMeta() == null) return errorItem(guiEntry);
            applyDisplayMeta(guiEntry, player, target, stack);
        }

        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return stack;

        if (guiEntry.hideAttributes()) {
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        }
        if (guiEntry.glowing()) {
            meta.addEnchant(Enchantment.UNBREAKING, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        }
        String model = guiEntry.itemModel();
        if (isVersionAtLeast(1, 21, 2) && model != null && !model.isEmpty()) {
            NamespacedKey key = NamespacedKey.fromString(model);
            if (key == null) return errorItem(guiEntry);
            meta.setItemModel(key);
        }
        stack.setItemMeta(meta);
        return stack;
    }

    private static void applyDisplayMeta(GUIItem guiEntry, Player player, ProfileTarget target, ItemStack stack) {
        stack.setAmount(Math.max(1, guiEntry.amount()));
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return;

        meta.displayName(Utils.guiComponent(Utils.tryParsePAPI(guiEntry.name(), player, target)));
        List<String> parsedLore = Utils.tryParsePAPI(guiEntry.lore(), player, target);
        List<Component> loreComponents = new ArrayList<>(parsedLore.size());
        for (String line : parsedLore) {
            loreComponents.add(Utils.guiComponent(line));
        }
        meta.lore(loreComponents);
        if (guiEntry.customModelData() != 0) {
            meta.setCustomModelData(guiEntry.customModelData());
        }
        stack.setItemMeta(meta);
    }

    private static ItemStack buildHead(GUIItem guiEntry, Player player, ProfileTarget target, String textValue) {
        ItemStack headStack = new ItemStack(Material.PLAYER_HEAD);
        applyDisplayMeta(guiEntry, player, target, headStack);
        String identifier = textValue.replace("{player}", player.getName()).replace("{target}", target.getName());
        ItemMeta rawMeta = headStack.getItemMeta();
        if (!(rawMeta instanceof SkullMeta skullMeta)) {
            return headStack;
        }
        try {
            if (identifier.equals(player.getName()))
            {
                skullMeta.setOwningPlayer(player);
            }
            else if (identifier.equals(target.getName()))
            {
                if (target.isOnline() && target.getPlayer() != null && !target.isCrossRegionSnapshot() && Utils.isOwnedByCurrentRegion(target.getPlayer()))
                {
                    skullMeta.setOwningPlayer(target.getPlayer());
                }
                else
                {
                    skullMeta.setOwningPlayer(target.getOfflinePlayer());
                }
            }
            else
            {
                OfflinePlayer namedOwner = Bukkit.getOfflinePlayerIfCached(identifier);
                if (namedOwner == null) {
                    namedOwner = Bukkit.getOfflinePlayer(identifier);
                }
                skullMeta.setOwningPlayer(namedOwner);
            }
            headStack.setItemMeta(skullMeta);
        } catch (RuntimeException ignored) {
            headStack = new ItemStack(Material.PLAYER_HEAD);
            applyDisplayMeta(guiEntry, player, target, headStack);
        }
        return headStack;
    }

    private static ItemStack slotItem(GUIItem guiEntry, ProfileTarget target, String slotIndex) {
        try {
            int slot = Integer.parseInt(slotIndex);
            return target.getItem(slot);
        } catch (NumberFormatException ex) {
            return errorItem(guiEntry);
        }
    }

    public static ItemStack createGUIItem(GUIItem guiEntry, Player player, ProfileTarget target) {
        if (guiEntry.type().contains(";")) {
            String[] parts = guiEntry.type().split(";", 2);
            if (parts[1].isBlank()) return errorItem(guiEntry);
            return switch (parts[0].toUpperCase(Locale.ROOT)) {
                case "SLOT", "SLOTS" -> slotItem(guiEntry, target, parts[1]);
                case "HEAD", "HEADS" -> buildHead(guiEntry, player, target, parts[1]);
                default -> errorItem(guiEntry);
            };
        }
        String rawType = guiEntry.type().toUpperCase(Locale.ROOT).replace(" ", "_").replace("-", "_");
        return switch (rawType) {
            case "HELMET" -> createArmorItem(guiEntry, player, target, target.getHelmet());
            case "CHESTPLATE" -> createArmorItem(guiEntry, player, target, target.getChestplate());
            case "LEGGINGS" -> createArmorItem(guiEntry, player, target, target.getLeggings());
            case "BOOTS" -> createArmorItem(guiEntry, player, target, target.getBoots());
            case "MAIN_HAND", "MAINHAND", "MAIN", "HAND" -> createArmorItem(guiEntry, player, target, target.getMainHand());
            case "OFF_HAND", "OFFHAND", "OFF" -> createArmorItem(guiEntry, player, target, target.getOffHand());
            default -> createItem(guiEntry, player, target);
        };
    }

    public static void fillItem(CanvasMenu menu, FileConfiguration config) {
        if (!config.getBoolean("fillItems.enabled")) return;
        String materialName = config.getString("fillItems.material", "AIR");
        if (materialName.isBlank()) return;
        Material material = Material.matchMaterial(materialName.trim());
        if (material == null || material.isAir()) return;

        ItemStack fillStack = new ItemStack(material);
        ItemMeta fillMeta = fillStack.getItemMeta();
        if (fillMeta == null) return;

        fillMeta.displayName(Utils.guiComponent(config.getString("fillItems.name", "")));
        List<String> rawLore = config.getStringList("fillItems.lore");
        List<Component> loreComponents = new ArrayList<>(rawLore.size());
        for (String line : rawLore) {
            loreComponents.add(Utils.guiComponent(line));
        }
        fillMeta.lore(loreComponents);
        int cmd = config.getInt("fillItems.customModelData");
        if (cmd != 0) {
            fillMeta.setCustomModelData(cmd);
        }

        String fillModel = config.getString("fillItems.itemModel", config.getString("fillItems.item_model", ""));
        if (isVersionAtLeast(1, 21, 2) && fillModel != null && !fillModel.isBlank()) {
            NamespacedKey modelKey = NamespacedKey.fromString(fillModel);
            if (modelKey != null) {
                fillMeta.setItemModel(modelKey);
            }
        }
        fillStack.setItemMeta(fillMeta);

        int inventorySize = menu.getInventory().getSize();
        for (int i = 0; i < inventorySize; i++) {
            ItemStack slotStack = menu.getInventory().getItem(i);
            if (slotStack != null) continue;
            menu.setItem(i, fillStack);
        }
    }

    private static ItemStack createArmorItem(GUIItem guiEntry, Player player, ProfileTarget target, ItemStack stack) {
        if (stack == null || stack.getType() == Material.AIR) return createItem(guiEntry, player, target);
        return stack.clone();
    }

    private static ItemStack errorItem(GUIItem guiEntry) {
        ItemStack stack = new ItemStack(Material.BARRIER);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(Utils.guiComponent("&cInvalid Material!"));
            meta.lore(List.of(
                    Utils.guiComponent("&7Please check your configuration for item '" + guiEntry.name() + "'"),
                    Utils.guiComponent(" "),
                    Utils.guiComponent("&7Additional Information:"),
                    Utils.guiComponent("&7Material: " + guiEntry.material())
            ));
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public static boolean isVersionAtLeast(int major, int minor, int patch) {
        try {
            if (Bukkit.getServer() == null) return true;
            return isVersionAtLeast(Bukkit.getBukkitVersion(), major, minor, patch);
        } catch (Throwable t) {
            return true;
        }
    }

    public static boolean isVersionAtLeast(String bukkitVersion, int major, int minor, int patch) {
        String version = bukkitVersion.split("-")[0];
        String[] parts = version.split("\\.");

        if (parts.length < 2) return false;
        try {
            int maj = Integer.parseInt(parts[0].replaceAll("[^0-9]", ""));
            int min = Integer.parseInt(parts[1].replaceAll("[^0-9]", ""));
            int pat = 0;
            if (parts.length > 2) {
                String clean = parts[2].replaceAll("[^0-9]", "");
                if (!clean.isEmpty()) {
                    pat = Integer.parseInt(clean);
                }
            }

            if (maj != major) return maj > major;
            if (min != minor) return min > minor;
            return pat >= patch;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}

package com.muhammaddaffa.playerprofiles.utils;

import com.muhammaddaffa.playerprofiles.ConfigValue;
import com.muhammaddaffa.playerprofiles.hooks.floodgate.FloodgateHook;
import com.muhammaddaffa.playerprofiles.inventory.OfflineEquipment;
import com.muhammaddaffa.playerprofiles.inventory.ProfileTarget;
import com.muhammaddaffa.playerprofiles.proxy.ProxyBridge;
import com.muhammaddaffa.playerprofiles.utils.nbt.NBTCompound;
import com.muhammaddaffa.playerprofiles.utils.nbt.NBTReader;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PlayerDataLoader {

    private static final Pattern JSON_TEXT_PATTERN = Pattern.compile("\"text\"\\s*:\\s*\"([^\"]*)\"");

    public static void loadTargetAsync(String name, Consumer<ProfileTarget> callback)
    {
        Utils.runAsync(() ->
        {
            ProfileTarget target = loadTargetSync(name);
            callback.accept(target);
        });
    }

    public static ProfileTarget loadTargetSync(String name) {
        if (name == null || name.isBlank()) return null;

        Player online = Bukkit.getPlayerExact(name);
        if (online != null && online.isOnline()) {
            return ProfileTarget.of(online);
        }

        OfflinePlayer offlinePlayer = resolveOfflinePlayer(name);
        if (offlinePlayer == null) return null;

        UUID uuid = offlinePlayer.getUniqueId();
        boolean isBedrock = FloodgateHook.isBedrockPlayer(uuid);
        if (ConfigValue.PROXY_ENABLED)
        {
            byte[] proxyBytes = ProxyBridge.fetchPlayerNbtBytes(uuid);
            if (proxyBytes != null && proxyBytes.length > 0)
            {
                try {
                    NBTCompound proxyRoot = NBTReader.readStream(new ByteArrayInputStream(proxyBytes));
                    OfflineEquipment proxyEquipment = parseEquipment(proxyRoot);
                    return ProfileTarget.of(offlinePlayer, proxyEquipment, isBedrock);
                } catch (Exception ignored) {
                }
            }
            if (!ConfigValue.PROXY_FALLBACK_LOCAL)
            {
                return ProfileTarget.of(offlinePlayer, new OfflineEquipment(), isBedrock);
            }
        }

        File dataFile = getPlayerDataFile(uuid);
        if (dataFile == null || !dataFile.exists()) {
            if (!offlinePlayer.hasPlayedBefore() && offlinePlayer.getLastLogin() == 0) {
                return null;
            }
            return ProfileTarget.of(offlinePlayer, new OfflineEquipment(), isBedrock);
        }

        try {
            NBTCompound root = NBTReader.readFile(dataFile);
            OfflineEquipment equipment = parseEquipment(root);
            return ProfileTarget.of(offlinePlayer, equipment, isBedrock);
        } catch (Exception ex) {
            return ProfileTarget.of(offlinePlayer, new OfflineEquipment(), isBedrock);
        }
    }

    public static OfflinePlayer resolveOfflinePlayer(String query) {
        if (query == null || query.isBlank()) return null;

        OfflinePlayer offline = Bukkit.getOfflinePlayerIfCached(query);
        if (offline != null && (offline.hasPlayedBefore() || getPlayerDataFile(offline.getUniqueId()) != null)) {
            return offline;
        }

        String prefix = FloodgateHook.getPrefix();
        if (FloodgateHook.isEnabled()) {
            if (!query.startsWith(prefix)) {
                OfflinePlayer prefixed = Bukkit.getOfflinePlayerIfCached(prefix + query);
                if (prefixed != null && (prefixed.hasPlayedBefore() || getPlayerDataFile(prefixed.getUniqueId()) != null)) {
                    return prefixed;
                }
            } else {
                String stripped = query.substring(prefix.length());
                OfflinePlayer withoutPrefix = Bukkit.getOfflinePlayerIfCached(stripped);
                if (withoutPrefix != null && (withoutPrefix.hasPlayedBefore() || getPlayerDataFile(withoutPrefix.getUniqueId()) != null)) {
                    return withoutPrefix;
                }
            }

            UUID floodgateUuid = FloodgateHook.getUuidFor(query);
            if (floodgateUuid != null) {
                OfflinePlayer floodgatePlayer = Bukkit.getOfflinePlayer(floodgateUuid);
                if (floodgatePlayer != null) return floodgatePlayer;
            }
        }

        for (OfflinePlayer op : Bukkit.getOfflinePlayers()) {
            String opName = op.getName();
            if (opName != null && opName.equalsIgnoreCase(query)) {
                return op;
            }
            if (opName != null && FloodgateHook.isEnabled() && !query.startsWith(prefix) && opName.equalsIgnoreCase(prefix + query)) {
                return op;
            }
        }

        OfflinePlayer fallback = Bukkit.getOfflinePlayer(query);
        if (fallback != null && (fallback.hasPlayedBefore() || getPlayerDataFile(fallback.getUniqueId()) != null)) {
            return fallback;
        }
        return null;
    }

    public static File getPlayerDataFile(UUID uuid) {
        if (uuid == null) return null;
        String fileName = uuid + ".dat";
        String[] subPaths = new String[]{"players/data", "playerdata", "players", "data"};

        if (Bukkit.getServer() != null) {
            for (World world : Bukkit.getWorlds()) {
                File worldFolder = world.getWorldFolder();
                File found = findInSubPaths(worldFolder, subPaths, fileName);
                if (found != null) return found;
            }
        }

        File container = Bukkit.getServer() != null ? Bukkit.getWorldContainer() : new File(".");
        if (container != null && container.exists()) {
            File defaultWorld = new File(container, "world");
            if (defaultWorld.isDirectory()) {
                File found = findInSubPaths(defaultWorld, subPaths, fileName);
                if (found != null) return found;
            }
            File direct = findInSubPaths(container, subPaths, fileName);
            if (direct != null) return direct;

            File[] folders = container.listFiles(File::isDirectory);
            if (folders != null) {
                for (File folder : folders) {
                    File found = findInSubPaths(folder, subPaths, fileName);
                    if (found != null) return found;
                }
            }
        }

        File currentDir = new File(".");
        File localWorld = new File(currentDir, "world");
        if (localWorld.isDirectory()) {
            File found = findInSubPaths(localWorld, subPaths, fileName);
            if (found != null) return found;
        }
        return findInSubPaths(currentDir, subPaths, fileName);
    }

    private static File findInSubPaths(File baseDir, String[] subPaths, String fileName) {
        for (String sub : subPaths) {
            File candidate = new File(new File(baseDir, sub), fileName);
            if (candidate.exists() && candidate.isFile()) {
                return candidate;
            }
        }
        return null;
    }

    public static OfflineEquipment parseEquipment(NBTCompound root) {
        OfflineEquipment equipment = new OfflineEquipment();
        if (root == null) return equipment;

        NBTCompound playerCompound = root;
        if (!playerCompound.has("Inventory") && !playerCompound.has("equipment") && !playerCompound.has("Equipment")) {
            if (playerCompound.has("data") && playerCompound.getCompound("data") != null) {
                playerCompound = playerCompound.getCompound("data");
            } else if (playerCompound.has("Player") && playerCompound.getCompound("Player") != null) {
                playerCompound = playerCompound.getCompound("Player");
            }
        }

        int selectedSlot = playerCompound.getInt("SelectedItemSlot", 0);

        List<Object> inventory = playerCompound.getList("Inventory");
        for (Object elem : inventory) {
            if (!(elem instanceof NBTCompound itemTag)) continue;

            int slot = itemTag.getInt("Slot");
            String id = itemTag.getString("id");
            if (id.isEmpty()) id = itemTag.getString("Id");
            equipment.setRawItemId(slot, id);
            ItemStack stack = parseItemStack(itemTag);
            equipment.setItem(slot, stack);

            if (slot == 103) {
                equipment.setHelmet(stack);
            } else if (slot == 102) {
                equipment.setChestplate(stack);
            } else if (slot == 101) {
                equipment.setLeggings(stack);
            } else if (slot == 100) {
                equipment.setBoots(stack);
            } else if (slot == -106 || slot == 150) {
                equipment.setOffHand(stack);
            } else if (slot == selectedSlot) {
                equipment.setMainHand(stack);
            }
        }

        NBTCompound equipCompound = playerCompound.getCompound("equipment");
        if (equipCompound == null) {
            equipCompound = playerCompound.getCompound("Equipment");
        }
        if (equipCompound != null) {
            parseEquipmentCompound(equipCompound, equipment, selectedSlot);
        }

        List<Object> equipList = playerCompound.getList("equipment");
        if (equipList.isEmpty()) {
            equipList = playerCompound.getList("Equipment");
        }
        for (Object equipElement : equipList) {
            if (equipElement instanceof NBTCompound comp) {
                parseEquipmentEntry(comp, equipment, selectedSlot);
            }
        }

        List<Object> armorItems = playerCompound.getList("ArmorItems");
        if (armorItems != null && !armorItems.isEmpty()) {
            applyArmorListSlot(armorItems, 0, equipment, 100, SlotKind.BOOTS);
            applyArmorListSlot(armorItems, 1, equipment, 101, SlotKind.LEGGINGS);
            applyArmorListSlot(armorItems, 2, equipment, 102, SlotKind.CHESTPLATE);
            applyArmorListSlot(armorItems, 3, equipment, 103, SlotKind.HELMET);
        }

        List<Object> handItems = playerCompound.getList("HandItems");
        if (handItems != null && !handItems.isEmpty()) {
            if (handItems.size() > 0 && handItems.get(0) instanceof NBTCompound mainTag && !isEmptyItem(mainTag)) {
                ItemStack stack = parseItemStack(mainTag);
                equipment.setMainHand(stack);
                equipment.setItem(selectedSlot, stack);
                equipment.setRawItemId(selectedSlot, mainTag.getString("id"));
            }
            if (handItems.size() > 1 && handItems.get(1) instanceof NBTCompound offTag && !isEmptyItem(offTag)) {
                ItemStack stack = parseItemStack(offTag);
                equipment.setOffHand(stack);
                equipment.setItem(-106, stack);
                equipment.setItem(150, stack);
                equipment.setRawItemId(-106, offTag.getString("id"));
            }
        }

        return equipment;
    }

    private enum SlotKind { HELMET, CHESTPLATE, LEGGINGS, BOOTS }

    private static void applyArmorListSlot(List<Object> armorItems, int index, OfflineEquipment equipment, int slotNum, SlotKind kind) {
        if (armorItems.size() <= index || !(armorItems.get(index) instanceof NBTCompound tag) || isEmptyItem(tag)) {
            return;
        }
        ItemStack stack = parseItemStack(tag);
        switch (kind) {
            case BOOTS -> equipment.setBoots(stack);
            case LEGGINGS -> equipment.setLeggings(stack);
            case CHESTPLATE -> equipment.setChestplate(stack);
            case HELMET -> equipment.setHelmet(stack);
        }
        equipment.setItem(slotNum, stack);
        equipment.setRawItemId(slotNum, tag.getString("id"));
    }

    private static void parseEquipmentCompound(NBTCompound equipCompound, OfflineEquipment equipment, int selectedSlot) {
        NBTCompound headTag = getChildCompound(equipCompound, "head", "Head", "helmet", "Helmet");
        if (headTag != null && !isEmptyItem(headTag)) {
            ItemStack stack = parseItemStack(headTag);
            equipment.setHelmet(stack);
            equipment.setItem(103, stack);
            equipment.setRawItemId(103, headTag.getString("id"));
        }

        NBTCompound chestTag = getChildCompound(equipCompound, "chest", "Chest", "chestplate", "Chestplate", "body", "Body");
        if (chestTag != null && !isEmptyItem(chestTag)) {
            ItemStack stack = parseItemStack(chestTag);
            equipment.setChestplate(stack);
            equipment.setItem(102, stack);
            equipment.setRawItemId(102, chestTag.getString("id"));
        }

        NBTCompound legsTag = getChildCompound(equipCompound, "legs", "Legs", "leggings", "Leggings");
        if (legsTag != null && !isEmptyItem(legsTag)) {
            ItemStack stack = parseItemStack(legsTag);
            equipment.setLeggings(stack);
            equipment.setItem(101, stack);
            equipment.setRawItemId(101, legsTag.getString("id"));
        }

        NBTCompound feetTag = getChildCompound(equipCompound, "feet", "Feet", "boots", "Boots");
        if (feetTag != null && !isEmptyItem(feetTag)) {
            ItemStack stack = parseItemStack(feetTag);
            equipment.setBoots(stack);
            equipment.setItem(100, stack);
            equipment.setRawItemId(100, feetTag.getString("id"));
        }

        NBTCompound offhandTag = getChildCompound(equipCompound, "offhand", "off_hand", "Offhand", "OffHand", "offHand");
        if (offhandTag != null && !isEmptyItem(offhandTag)) {
            ItemStack stack = parseItemStack(offhandTag);
            equipment.setOffHand(stack);
            equipment.setItem(-106, stack);
            equipment.setItem(150, stack);
            equipment.setRawItemId(-106, offhandTag.getString("id"));
        }

        NBTCompound mainhandTag = getChildCompound(equipCompound, "mainhand", "main_hand", "Mainhand", "MainHand", "mainHand");
        if (mainhandTag != null && !isEmptyItem(mainhandTag)) {
            ItemStack stack = parseItemStack(mainhandTag);
            equipment.setMainHand(stack);
            equipment.setItem(selectedSlot, stack);
            equipment.setRawItemId(selectedSlot, mainhandTag.getString("id"));
        }
    }

    private static void parseEquipmentEntry(NBTCompound entry, OfflineEquipment equipment, int selectedSlot) {
        if (isEmptyItem(entry)) return;
        String slotStr = entry.getString("slot").toLowerCase(Locale.ROOT);
        int slotInt = entry.getInt("Slot", entry.getInt("slot", -999));
        ItemStack stack = parseItemStack(entry);
        String id = entry.getString("id");
        if (id.isEmpty()) id = entry.getString("Id");

        if (slotStr.contains("head") || slotInt == 103) {
            equipment.setHelmet(stack);
            equipment.setItem(103, stack);
            equipment.setRawItemId(103, id);
        } else if (slotStr.contains("chest") || slotStr.contains("body") || slotInt == 102) {
            equipment.setChestplate(stack);
            equipment.setItem(102, stack);
            equipment.setRawItemId(102, id);
        } else if (slotStr.contains("leg") || slotInt == 101) {
            equipment.setLeggings(stack);
            equipment.setItem(101, stack);
            equipment.setRawItemId(101, id);
        } else if (slotStr.contains("feet") || slotStr.contains("boot") || slotInt == 100) {
            equipment.setBoots(stack);
            equipment.setItem(100, stack);
            equipment.setRawItemId(100, id);
        } else if (slotStr.contains("offhand") || slotStr.contains("off_hand") || slotInt == -106 || slotInt == 150) {
            equipment.setOffHand(stack);
            equipment.setItem(-106, stack);
            equipment.setItem(150, stack);
            equipment.setRawItemId(-106, id);
        } else if (slotStr.contains("mainhand") || slotStr.contains("main_hand") || slotInt == selectedSlot) {
            equipment.setMainHand(stack);
            equipment.setItem(selectedSlot, stack);
            equipment.setRawItemId(selectedSlot, id);
        }
    }

    private static NBTCompound getChildCompound(NBTCompound parent, String... possibleKeys) {
        if (parent == null) return null;
        for (String key : possibleKeys) {
            NBTCompound child = parent.getCompound(key);
            if (child != null && !child.isEmpty()) {
                return child;
            }
        }
        return null;
    }

    private static boolean isEmptyItem(NBTCompound itemTag) {
        if (itemTag == null || itemTag.isEmpty()) return true;
        String id = itemTag.getString("id");
        if (id.isEmpty()) id = itemTag.getString("Id");
        return id.isBlank() || id.equalsIgnoreCase("minecraft:air") || id.equalsIgnoreCase("air");
    }

    public static ItemStack parseItemStack(NBTCompound tag) {
        if (tag == null) return null;
        String id = tag.getString("id");
        if (id == null || id.isBlank()) id = tag.getString("Id");
        if (id == null || id.isBlank()) return null;

        if (Bukkit.getServer() == null) return null;

        Material material = Material.matchMaterial(id);
        if (material == null && id.startsWith("minecraft:")) {
            material = Material.matchMaterial(id.substring(10));
        }
        if (material == null || material.isAir()) return new ItemStack(Material.AIR);

        int count = tag.getInt("count", tag.getInt("Count", 1));
        ItemStack stack = new ItemStack(material, Math.max(1, count));
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return stack;

        NBTCompound components = tag.getCompound("components");
        if (components != null) {
            if (components.has("minecraft:custom_name")) {
                meta.displayName(Utils.guiComponent(cleanJsonText(components.getString("minecraft:custom_name"))));
            } else if (components.has("minecraft:item_name")) {
                meta.displayName(Utils.guiComponent(cleanJsonText(components.getString("minecraft:item_name"))));
            }
            if (components.has("minecraft:lore")) {
                List<Object> loreList = components.getList("minecraft:lore");
                List<Component> lore = new ArrayList<>();
                for (Object line : loreList) {
                    if (line instanceof String s) lore.add(Utils.guiComponent(cleanJsonText(s)));
                }
                meta.lore(lore);
            }
            if (components.has("minecraft:damage") && meta instanceof Damageable d) {
                d.setDamage(components.getInt("minecraft:damage"));
            }
            if (components.has("minecraft:custom_model_data")) {
                meta.setCustomModelData(components.getInt("minecraft:custom_model_data"));
            }
            if (components.has("minecraft:item_model") && ItemManager.isVersionAtLeast(1, 21, 2)) {
                String modelId = components.getString("minecraft:item_model");
                if (!modelId.isBlank()) {
                    try {
                        NamespacedKey modelKey = NamespacedKey.fromString(modelId);
                        if (modelKey != null) meta.setItemModel(modelKey);
                    } catch (Throwable ignored) {}
                }
            }
            if (components.has("minecraft:unbreakable")) {
                meta.setUnbreakable(true);
            }
            if (components.has("minecraft:dyed_color") && meta instanceof org.bukkit.inventory.meta.LeatherArmorMeta leatherMeta) {
                Object colorVal = components.get("minecraft:dyed_color");
                int rgb = 0;
                if (colorVal instanceof Number num) {
                    rgb = num.intValue();
                } else if (colorVal instanceof NBTCompound colorComp && colorComp.has("rgb")) {
                    rgb = colorComp.getInt("rgb");
                }
                if (rgb != 0) {
                    leatherMeta.setColor(org.bukkit.Color.fromRGB(rgb & 0xFFFFFF));
                }
            }
            NBTCompound enchants = components.getCompound("minecraft:enchantments");
            if (enchants != null) {
                NBTCompound levels = enchants.getCompound("levels");
                NBTCompound target = levels != null ? levels : enchants;
                for (String enchKey : target.keySet()) {
                    Enchantment ench = parseEnchantment(enchKey);
                    if (ench != null) {
                        meta.addEnchant(ench, target.getInt(enchKey), true);
                    }
                }
            }
        }

        NBTCompound legacyTag = tag.getCompound("tag");
        if (legacyTag != null) {
            NBTCompound display = legacyTag.getCompound("display");
            if (display != null) {
                if (display.has("Name")) {
                    meta.displayName(Utils.guiComponent(cleanJsonText(display.getString("Name"))));
                }
                if (display.has("Lore")) {
                    List<Object> loreList = display.getList("Lore");
                    List<Component> lore = new ArrayList<>();
                    for (Object line : loreList) {
                        if (line instanceof String s) lore.add(Utils.guiComponent(cleanJsonText(s)));
                    }
                    meta.lore(lore);
                }
            }
            if (legacyTag.has("Damage") && meta instanceof Damageable d) {
                d.setDamage(legacyTag.getInt("Damage"));
            }
            if (legacyTag.has("CustomModelData")) {
                meta.setCustomModelData(legacyTag.getInt("CustomModelData"));
            }
            List<Object> enchants = legacyTag.getList("Enchantments");
            if (enchants.isEmpty()) enchants = legacyTag.getList("ench");
            for (Object enchElem : enchants) {
                if (enchElem instanceof NBTCompound enchTag) {
                    String enchId = enchTag.getString("id");
                    int lvl = enchTag.getInt("lvl");
                    Enchantment ench = parseEnchantment(enchId);
                    if (ench != null) {
                        meta.addEnchant(ench, lvl, true);
                    }
                }
            }
        }

        stack.setItemMeta(meta);
        return stack;
    }

    private static Enchantment parseEnchantment(String enchIdentifier) {
        if (enchIdentifier == null || enchIdentifier.isBlank()) return null;
        try {
            NamespacedKey nsKey = NamespacedKey.fromString(enchIdentifier.toLowerCase(Locale.ROOT));
            if (nsKey != null) {
                Enchantment registryEnch = Registry.ENCHANTMENT.get(nsKey);
                if (registryEnch != null) return registryEnch;
            }
        } catch (Throwable ignored) {}
        String normalized = enchIdentifier.replace("minecraft:", "").toLowerCase(Locale.ROOT);
        NamespacedKey fallbackKey = NamespacedKey.minecraft(normalized);
        try {
            return Registry.ENCHANTMENT.get(fallbackKey);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String cleanJsonText(String text) {
        if (text == null) return "";
        String trimmed = text.trim();
        if (trimmed.startsWith("\"") && trimmed.endsWith("\"") && trimmed.length() >= 2) {
            return trimmed.substring(1, trimmed.length() - 1);
        }
        if (trimmed.contains("\"text\":")) {
            Matcher matcher = JSON_TEXT_PATTERN.matcher(trimmed);
            StringBuilder combined = new StringBuilder();
            while (matcher.find()) {
                String token = matcher.group(1);
                if (!token.isEmpty()) {
                    combined.append(token);
                }
            }
            if (combined.length() > 0) {
                return combined.toString();
            }
        }
        return trimmed;
    }
}

package com.muhammaddaffa.playerprofiles.inventory;

import com.muhammaddaffa.playerprofiles.PlayerProfiles;
import com.muhammaddaffa.playerprofiles.hooks.floodgate.FloodgateHook;
import com.muhammaddaffa.playerprofiles.manager.DependencyManager;
import com.muhammaddaffa.playerprofiles.manager.combat.CombatManager;
import com.muhammaddaffa.playerprofiles.manager.customgui.CustomGUI;
import com.muhammaddaffa.playerprofiles.utils.Utils;
import com.muhammaddaffa.playerprofiles.worldguardwrapper.WorldGuardWrapper;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public interface ProfileTarget {

    Pattern PAPI_TOKEN_PATTERN = Pattern.compile("%[^%\\s]+%");

    String getName();

    String getDisplayName();

    UUID getUniqueId();

    boolean isOnline();

    Player getPlayer();

    OfflinePlayer getOfflinePlayer();

    ItemStack getHelmet();

    ItemStack getChestplate();

    ItemStack getLeggings();

    ItemStack getBoots();

    ItemStack getMainHand();

    ItemStack getOffHand();

    ItemStack getItem(int slot);

    boolean isProfileLocked();

    boolean isBedrock();

    default double getHealth()
    {
        return 0.0;
    }

    default float getExp()
    {
        return 0.0f;
    }

    default int getLevel()
    {
        return 0;
    }

    default int getPing()
    {
        return 0;
    }

    default String getGameModeName()
    {
        return "OFFLINE";
    }

    default String getWorldName()
    {
        return "None";
    }

    default boolean isInCombat()
    {
        return false;
    }

    default long getCombatRemainingSeconds()
    {
        return 0L;
    }

    default @Nullable Location getCapturedLocation()
    {
        return null;
    }

    default @Nullable List<String> getCapturedRegions()
    {
        return null;
    }

    default @Nullable Map<String, String> getCapturedPlaceholders()
    {
        return null;
    }

    default boolean isCrossRegionSnapshot()
    {
        return false;
    }

    static ProfileTarget of(Player player) {
        return new OnlineProfileTarget(player);
    }

    static ProfileTarget of(OfflinePlayer offlinePlayer) {
        if (offlinePlayer instanceof Player onlinePlayer) {
            return new OnlineProfileTarget(onlinePlayer);
        }
        if (offlinePlayer != null && offlinePlayer.isOnline() && offlinePlayer.getPlayer() != null) {
            return new OnlineProfileTarget(offlinePlayer.getPlayer());
        }
        boolean isBedrock = offlinePlayer != null && FloodgateHook.isBedrockPlayer(offlinePlayer.getUniqueId());
        return new OfflineProfileTarget(offlinePlayer, null, isBedrock);
    }

    static ProfileTarget of(OfflinePlayer offlinePlayer, OfflineEquipment equipment, boolean isBedrock) {
        return new OfflineProfileTarget(offlinePlayer, equipment, isBedrock);
    }

    static CapturedTargetState captureSnapshot(Player targetPlayer)
    {
        return CapturedTargetState.capture(targetPlayer);
    }

    class OnlineProfileTarget implements ProfileTarget {
        private final Player player;

        public OnlineProfileTarget(Player player) {
            this.player = player;
        }

        @Override
        public String getName() {
            return player.getName();
        }

        @Override
        public String getDisplayName() {
            return LegacyComponentSerializer.legacySection().serialize(player.displayName());
        }

        @Override
        public UUID getUniqueId() {
            return player.getUniqueId();
        }

        @Override
        public boolean isOnline() {
            return player.isOnline();
        }

        @Override
        public Player getPlayer() {
            return player;
        }

        @Override
        public OfflinePlayer getOfflinePlayer() {
            return player;
        }

        @Override
        public ItemStack getHelmet() {
            ItemStack pieceStack = player.getInventory().getHelmet();
            return pieceStack != null ? pieceStack.clone() : new ItemStack(Material.AIR);
        }

        @Override
        public ItemStack getChestplate() {
            ItemStack pieceStack = player.getInventory().getChestplate();
            return pieceStack != null ? pieceStack.clone() : new ItemStack(Material.AIR);
        }

        @Override
        public ItemStack getLeggings() {
            ItemStack pieceStack = player.getInventory().getLeggings();
            return pieceStack != null ? pieceStack.clone() : new ItemStack(Material.AIR);
        }

        @Override
        public ItemStack getBoots() {
            ItemStack pieceStack = player.getInventory().getBoots();
            return pieceStack != null ? pieceStack.clone() : new ItemStack(Material.AIR);
        }

        @Override
        public ItemStack getMainHand() {
            ItemStack pieceStack = player.getInventory().getItemInMainHand();
            return pieceStack != null ? pieceStack.clone() : new ItemStack(Material.AIR);
        }

        @Override
        public ItemStack getOffHand() {
            ItemStack pieceStack = player.getInventory().getItemInOffHand();
            return pieceStack != null ? pieceStack.clone() : new ItemStack(Material.AIR);
        }

        @Override
        public ItemStack getItem(int slot) {
            if (slot < 0 || slot >= player.getInventory().getSize()) return new ItemStack(Material.AIR);
            ItemStack pieceStack = player.getInventory().getItem(slot);
            return pieceStack != null ? pieceStack.clone() : new ItemStack(Material.AIR);
        }

        @Override
        public boolean isProfileLocked() {
            return PlayerProfiles.getInstance().getProfileManager().isProfileLocked(player);
        }

        @Override
        public boolean isBedrock() {
            return FloodgateHook.isBedrockPlayer(player.getUniqueId());
        }

        @Override
        public double getHealth()
        {
            return player.getHealth();
        }

        @Override
        public float getExp()
        {
            return player.getExp();
        }

        @Override
        public int getLevel()
        {
            return player.getLevel();
        }

        @Override
        public int getPing()
        {
            return player.getPing();
        }

        @Override
        public String getGameModeName()
        {
            return player.getGameMode().name();
        }

        @Override
        public String getWorldName()
        {
            return player.getWorld().getName();
        }

        @Override
        public boolean isInCombat()
        {
            return CombatManager.isInCombat(player);
        }

        @Override
        public long getCombatRemainingSeconds()
        {
            return CombatManager.getRemainingSeconds(player);
        }
    }

    class CapturedTargetState implements ProfileTarget
    {
        private final Player livePlayer;
        private final UUID targetUuid;
        private final String targetName;
        private final String capturedDisplayName;
        private final ItemStack capturedHelmet;
        private final ItemStack capturedChestplate;
        private final ItemStack capturedLeggings;
        private final ItemStack capturedBoots;
        private final ItemStack capturedMainHand;
        private final ItemStack capturedOffHand;
        private final Map<Integer, ItemStack> capturedSlots;
        private final double capturedHealth;
        private final float capturedExp;
        private final int capturedLevel;
        private final int capturedPing;
        private final String capturedGameMode;
        private final String capturedWorldName;
        private final Location capturedLocation;
        private final List<String> capturedRegions;
        private final boolean capturedInCombat;
        private final long capturedCombatSeconds;
        private final boolean capturedLocked;
        private final boolean capturedBedrock;
        private final Map<String, String> capturedPlaceholders;

        public CapturedTargetState(
                Player livePlayer,
                UUID targetUuid,
                String targetName,
                String capturedDisplayName,
                ItemStack capturedHelmet,
                ItemStack capturedChestplate,
                ItemStack capturedLeggings,
                ItemStack capturedBoots,
                ItemStack capturedMainHand,
                ItemStack capturedOffHand,
                Map<Integer, ItemStack> capturedSlots,
                double capturedHealth,
                float capturedExp,
                int capturedLevel,
                int capturedPing,
                String capturedGameMode,
                String capturedWorldName,
                Location capturedLocation,
                List<String> capturedRegions,
                boolean capturedInCombat,
                long capturedCombatSeconds,
                boolean capturedLocked,
                boolean capturedBedrock,
                Map<String, String> capturedPlaceholders
        )
        {
            this.livePlayer = livePlayer;
            this.targetUuid = targetUuid;
            this.targetName = targetName;
            this.capturedDisplayName = capturedDisplayName;
            this.capturedHelmet = capturedHelmet;
            this.capturedChestplate = capturedChestplate;
            this.capturedLeggings = capturedLeggings;
            this.capturedBoots = capturedBoots;
            this.capturedMainHand = capturedMainHand;
            this.capturedOffHand = capturedOffHand;
            this.capturedSlots = capturedSlots;
            this.capturedHealth = capturedHealth;
            this.capturedExp = capturedExp;
            this.capturedLevel = capturedLevel;
            this.capturedPing = capturedPing;
            this.capturedGameMode = capturedGameMode;
            this.capturedWorldName = capturedWorldName;
            this.capturedLocation = capturedLocation;
            this.capturedRegions = capturedRegions;
            this.capturedInCombat = capturedInCombat;
            this.capturedCombatSeconds = capturedCombatSeconds;
            this.capturedLocked = capturedLocked;
            this.capturedBedrock = capturedBedrock;
            this.capturedPlaceholders = capturedPlaceholders;
        }

        public static CapturedTargetState capture(Player targetPlayer)
        {
            PlayerInventory inventory = targetPlayer.getInventory();
            ItemStack helmetStack = cloneOrAir(inventory.getHelmet());
            ItemStack chestplateStack = cloneOrAir(inventory.getChestplate());
            ItemStack leggingsStack = cloneOrAir(inventory.getLeggings());
            ItemStack bootsStack = cloneOrAir(inventory.getBoots());
            ItemStack mainHandStack = cloneOrAir(inventory.getItemInMainHand());
            ItemStack offHandStack = cloneOrAir(inventory.getItemInOffHand());

            Map<Integer, ItemStack> slotCopies = new HashMap<>();
            int inventorySize = inventory.getSize();
            for (int slotNumber = 0; slotNumber < inventorySize; slotNumber++)
            {
                ItemStack currentPiece = inventory.getItem(slotNumber);
                if (currentPiece != null && currentPiece.getType() != Material.AIR)
                {
                    slotCopies.put(slotNumber, currentPiece.clone());
                }
            }

            Location snapshotLocation = targetPlayer.getLocation().clone();
            List<String> snapshotRegions = Collections.emptyList();
            if (DependencyManager.WORLD_GUARD && Bukkit.getPluginManager() != null && Bukkit.getPluginManager().isPluginEnabled("WorldGuard"))
            {
                snapshotRegions = Collections.unmodifiableList(
                        WorldGuardWrapper.getInstance().getRegionFinder().getRegions(snapshotLocation)
                );
            }

            boolean combatFlag = CombatManager.isInCombat(targetPlayer);
            long combatSeconds = CombatManager.getRemainingSeconds(targetPlayer);
            boolean lockedFlag = PlayerProfiles.getInstance() != null
                    && PlayerProfiles.getInstance().getProfileManager().isProfileLocked(targetPlayer);
            boolean bedrockFlag = FloodgateHook.isBedrockPlayer(targetPlayer.getUniqueId());
            Map<String, String> placeholderSnapshot = resolveMenuPlaceholders(targetPlayer);
            String displayName = LegacyComponentSerializer.legacySection().serialize(targetPlayer.displayName());

            return new CapturedTargetState(
                    targetPlayer,
                    targetPlayer.getUniqueId(),
                    targetPlayer.getName(),
                    displayName,
                    helmetStack,
                    chestplateStack,
                    leggingsStack,
                    bootsStack,
                    mainHandStack,
                    offHandStack,
                    Collections.unmodifiableMap(slotCopies),
                    targetPlayer.getHealth(),
                    targetPlayer.getExp(),
                    targetPlayer.getLevel(),
                    targetPlayer.getPing(),
                    targetPlayer.getGameMode().name(),
                    targetPlayer.getWorld().getName(),
                    snapshotLocation,
                    snapshotRegions,
                    combatFlag,
                    combatSeconds,
                    lockedFlag,
                    bedrockFlag,
                    Collections.unmodifiableMap(placeholderSnapshot)
            );
        }

        private static ItemStack cloneOrAir(ItemStack pieceStack)
        {
            if (pieceStack == null || pieceStack.getType() == Material.AIR)
            {
                return new ItemStack(Material.AIR);
            }
            return pieceStack.clone();
        }

        private static Map<String, String> resolveMenuPlaceholders(Player targetPlayer)
        {
            Map<String, String> resolvedMap = new HashMap<>();
            if (!DependencyManager.PLACEHOLDER_API || PlayerProfiles.getInstance() == null)
            {
                return resolvedMap;
            }
            Set<String> placeholderTokens = new HashSet<>();
            if (PlayerProfiles.GUI_DEFAULT != null)
            {
                collectPlaceholderTokens(PlayerProfiles.GUI_DEFAULT.getConfig(), placeholderTokens);
            }
            for (String menuName : PlayerProfiles.getInstance().getCustomGUIManager().getListName())
            {
                CustomGUI customMenu = PlayerProfiles.getInstance().getCustomGUIManager().getByName(menuName);
                if (customMenu != null)
                {
                    collectPlaceholderTokens(customMenu.config(), placeholderTokens);
                }
            }
            for (String token : placeholderTokens)
            {
                String evaluated = Utils.papi(targetPlayer, token);
                if (evaluated != null)
                {
                    resolvedMap.put(token, evaluated);
                }
            }
            return resolvedMap;
        }

        private static void collectPlaceholderTokens(FileConfiguration menuConfig, Set<String> placeholderTokens)
        {
            if (menuConfig == null)
            {
                return;
            }
            extractTokens(menuConfig.getString("title"), placeholderTokens);
            ConfigurationSection itemsSection = menuConfig.getConfigurationSection("items");
            if (itemsSection == null)
            {
                return;
            }
            for (String entryKey : itemsSection.getKeys(false))
            {
                ConfigurationSection entrySection = itemsSection.getConfigurationSection(entryKey);
                if (entrySection == null)
                {
                    continue;
                }
                extractTokens(entrySection.getString("material"), placeholderTokens);
                extractTokens(entrySection.getString("type"), placeholderTokens);
                extractTokens(entrySection.getString("name"), placeholderTokens);
                for (String loreLine : entrySection.getStringList("lore"))
                {
                    extractTokens(loreLine, placeholderTokens);
                }
                for (String cmdLine : entrySection.getStringList("leftClickCommands"))
                {
                    extractTokens(cmdLine, placeholderTokens);
                }
                for (String cmdLine : entrySection.getStringList("rightClickCommands"))
                {
                    extractTokens(cmdLine, placeholderTokens);
                }
            }
        }

        private static void extractTokens(String rawLine, Set<String> placeholderTokens)
        {
            if (rawLine == null || rawLine.indexOf('%') < 0)
            {
                return;
            }
            Matcher matcher = PAPI_TOKEN_PATTERN.matcher(rawLine);
            while (matcher.find())
            {
                placeholderTokens.add(matcher.group());
            }
        }

        @Override
        public String getName()
        {
            return targetName;
        }

        @Override
        public String getDisplayName()
        {
            return capturedDisplayName;
        }

        @Override
        public UUID getUniqueId()
        {
            return targetUuid;
        }

        @Override
        public boolean isOnline()
        {
            return livePlayer != null && livePlayer.isOnline();
        }

        @Override
        public Player getPlayer()
        {
            return livePlayer;
        }

        @Override
        public OfflinePlayer getOfflinePlayer()
        {
            return livePlayer != null ? livePlayer : Bukkit.getOfflinePlayer(targetUuid);
        }

        @Override
        public ItemStack getHelmet()
        {
            return capturedHelmet.clone();
        }

        @Override
        public ItemStack getChestplate()
        {
            return capturedChestplate.clone();
        }

        @Override
        public ItemStack getLeggings()
        {
            return capturedLeggings.clone();
        }

        @Override
        public ItemStack getBoots()
        {
            return capturedBoots.clone();
        }

        @Override
        public ItemStack getMainHand()
        {
            return capturedMainHand.clone();
        }

        @Override
        public ItemStack getOffHand()
        {
            return capturedOffHand.clone();
        }

        @Override
        public ItemStack getItem(int slot)
        {
            ItemStack pieceStack = capturedSlots.get(slot);
            return pieceStack != null ? pieceStack.clone() : new ItemStack(Material.AIR);
        }

        @Override
        public boolean isProfileLocked()
        {
            return capturedLocked;
        }

        @Override
        public boolean isBedrock()
        {
            return capturedBedrock;
        }

        @Override
        public double getHealth()
        {
            return capturedHealth;
        }

        @Override
        public float getExp()
        {
            return capturedExp;
        }

        @Override
        public int getLevel()
        {
            return capturedLevel;
        }

        @Override
        public int getPing()
        {
            return capturedPing;
        }

        @Override
        public String getGameModeName()
        {
            return capturedGameMode;
        }

        @Override
        public String getWorldName()
        {
            return capturedWorldName;
        }

        @Override
        public boolean isInCombat()
        {
            return capturedInCombat;
        }

        @Override
        public long getCombatRemainingSeconds()
        {
            return capturedCombatSeconds;
        }

        @Override
        public @Nullable Location getCapturedLocation()
        {
            return capturedLocation != null ? capturedLocation.clone() : null;
        }

        @Override
        public @Nullable List<String> getCapturedRegions()
        {
            return capturedRegions;
        }

        @Override
        public @Nullable Map<String, String> getCapturedPlaceholders()
        {
            return capturedPlaceholders;
        }

        @Override
        public boolean isCrossRegionSnapshot()
        {
            return true;
        }
    }

    class OfflineProfileTarget implements ProfileTarget {
        private final OfflinePlayer offlinePlayer;
        private final OfflineEquipment equipment;
        private final boolean bedrock;

        public OfflineProfileTarget(OfflinePlayer offlinePlayer, OfflineEquipment equipment, boolean bedrock) {
            this.offlinePlayer = offlinePlayer;
            this.equipment = equipment != null ? equipment : new OfflineEquipment();
            this.bedrock = bedrock;
        }

        @Override
        public String getName() {
            String name = offlinePlayer.getName();
            return name != null ? name : "Unknown";
        }

        @Override
        public String getDisplayName() {
            return getName();
        }

        @Override
        public UUID getUniqueId() {
            return offlinePlayer.getUniqueId();
        }

        @Override
        public boolean isOnline() {
            return false;
        }

        @Override
        public Player getPlayer() {
            return null;
        }

        @Override
        public OfflinePlayer getOfflinePlayer() {
            return offlinePlayer;
        }

        @Override
        public ItemStack getHelmet() {
            return equipment.getHelmet();
        }

        @Override
        public ItemStack getChestplate() {
            return equipment.getChestplate();
        }

        @Override
        public ItemStack getLeggings() {
            return equipment.getLeggings();
        }

        @Override
        public ItemStack getBoots() {
            return equipment.getBoots();
        }

        @Override
        public ItemStack getMainHand() {
            return equipment.getMainHand();
        }

        @Override
        public ItemStack getOffHand() {
            return equipment.getOffHand();
        }

        @Override
        public ItemStack getItem(int slot) {
            return equipment.getItem(slot);
        }

        @Override
        public boolean isProfileLocked() {
            return PlayerProfiles.getInstance().getProfileManager().isProfileLocked(offlinePlayer.getUniqueId());
        }

        @Override
        public boolean isBedrock() {
            return bedrock;
        }
    }
}

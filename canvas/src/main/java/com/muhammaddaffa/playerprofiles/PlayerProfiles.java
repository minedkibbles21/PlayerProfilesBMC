package com.muhammaddaffa.playerprofiles;

import com.muhammaddaffa.playerprofiles.bedrock.BedrockMenuManager;
import com.muhammaddaffa.playerprofiles.commands.BMCPlayerProfileReloadCommand;
import com.muhammaddaffa.playerprofiles.commands.LockCommand;
import com.muhammaddaffa.playerprofiles.commands.MainCommand;
import com.muhammaddaffa.playerprofiles.commands.ProfileCommand;
import com.muhammaddaffa.playerprofiles.commands.ToggleCommand;
import com.muhammaddaffa.playerprofiles.commands.UnlockCommand;
import com.muhammaddaffa.playerprofiles.hooks.placeholderapi.PlayerProfilesExpansion;
import com.muhammaddaffa.playerprofiles.inventory.CanvasMenu;
import com.muhammaddaffa.playerprofiles.inventory.InventoryManager;
import com.muhammaddaffa.playerprofiles.listeners.PlayerInteract;
import com.muhammaddaffa.playerprofiles.manager.combat.CombatManager;
import com.muhammaddaffa.playerprofiles.manager.customgui.CustomGUIManager;
import com.muhammaddaffa.playerprofiles.manager.customgui.CustomGuiCreator;
import com.muhammaddaffa.playerprofiles.manager.profile.ProfileManager;
import com.muhammaddaffa.playerprofiles.manager.DependencyManager;
import com.muhammaddaffa.playerprofiles.proxy.ProxyBridge;
import com.muhammaddaffa.playerprofiles.utils.CanvasLogger;
import com.muhammaddaffa.playerprofiles.utils.PluginConfig;
import com.muhammaddaffa.playerprofiles.webhook.WebhookManager;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

public class PlayerProfiles extends JavaPlugin {

    private static PlayerProfiles instance;

    public static PluginConfig DATA_DEFAULT, CONFIG_DEFAULT, GUI_DEFAULT, GUI_BEDROCK, GUI_CREATOR;

    private final InventoryManager inventoryManager = new InventoryManager(this);
    private final CustomGUIManager customGUIManager = new CustomGUIManager(this);
    private final BedrockMenuManager bedrockMenuManager = new BedrockMenuManager(this);
    private final ProfileManager profileManager = new ProfileManager();
    private final PlayerInteract playerInteract = new PlayerInteract(this);
    private final CustomGuiCreator customGuiCreator = new CustomGuiCreator(this);
    private final CombatManager combatManager = new CombatManager();
    private final WebhookManager webhookManager = new WebhookManager(this);

    @Override
    public void onEnable() {
        instance = this;
        DependencyManager.checkDependency();
        if (DependencyManager.PLACEHOLDER_API) {
            new PlayerProfilesExpansion(this, "bmcplayerprofiles").register();
            new PlayerProfilesExpansion(this, "bmcplayerpoints").register();
            new PlayerProfilesExpansion(this, "playerprofiles").register();
        }
        initializeConfig();
        customGuiCreator.createCustomGui();
        ConfigValue.initialize();
        inventoryManager.initialize();
        customGUIManager.loadCustomGUI();
        bedrockMenuManager.loadMenus();
        webhookManager.loadWebhooks();
        profileManager.loadProfileData();
        Bukkit.getPluginManager().registerEvents(new CanvasMenu.MenuListener(), this);
        Bukkit.getPluginManager().registerEvents(playerInteract, this);
        Bukkit.getPluginManager().registerEvents(combatManager, this);
        ProxyBridge.initialize(this);
        registerCommands();
        CanvasLogger.info("&6[BMCPlayerProfiles] &aNative CanvasMC build (" + getPluginMeta().getVersion() + ") enabled for BendersMC.");
    }

    @Override
    public void onDisable() {
        try {
            inventoryManager.closeInventories();
            profileManager.saveProfileData();
            CombatManager.clearAll();
            ProxyBridge.shutdown();
            PluginConfig.clearRegistry();
        } finally {
            instance = null;
        }
    }

    private void initializeConfig() {
        PluginConfig.clearRegistry();
        CONFIG_DEFAULT = new PluginConfig(this, "config.yml", true);
        GUI_DEFAULT = new PluginConfig(this, "gui.yml", false);
        GUI_BEDROCK = new PluginConfig(this, "gui_bedrock.yml", false);
        DATA_DEFAULT = new PluginConfig(this, "data.yml", false);
        GUI_CREATOR = new PluginConfig(this, "gui-creator.yml", false);
    }

    public void reloadAllThing() {
        inventoryManager.closeInventories();
        PluginConfig.reloadAll();
        DependencyManager.checkDependency();
        ConfigValue.initialize();
        if (!ConfigValue.COOLDOWN_ENABLED) playerInteract.clearCooldowns();
        CombatManager.clearAll();
        ProxyBridge.shutdown();
        ProxyBridge.initialize(this);
        inventoryManager.reInitialize();
        customGuiCreator.createCustomGui();
        customGUIManager.reloadCustomGUI();
        bedrockMenuManager.reloadMenus();
        webhookManager.reloadWebhooks();
    }

    private void registerCommands() {
        new MainCommand(this).registerThisCommand();
        new BMCPlayerProfileReloadCommand(this).registerThisCommand();
        new ProfileCommand(this).registerThisCommand();
        new LockCommand(this).registerThisCommand();
        new UnlockCommand(this).registerThisCommand();
        new ToggleCommand(this).registerThisCommand();
    }

    public static PlayerProfiles getInstance() {
        return instance;
    }

    public InventoryManager getInventoryManager() {
        return inventoryManager;
    }

    public CustomGUIManager getCustomGUIManager() {
        return customGUIManager;
    }

    public BedrockMenuManager getBedrockMenuManager() {
        return bedrockMenuManager;
    }

    public ProfileManager getProfileManager() {
        return profileManager;
    }

    public WebhookManager getWebhookManager() {
        return webhookManager;
    }
}

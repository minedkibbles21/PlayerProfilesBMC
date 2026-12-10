import com.muhammaddaffa.playerprofiles.inventory.items.GUIItem;
import com.muhammaddaffa.playerprofiles.inventory.items.ItemsLoader;
import com.muhammaddaffa.playerprofiles.manager.profile.Profile;
import com.muhammaddaffa.playerprofiles.manager.profile.ProfileManager;
import com.muhammaddaffa.playerprofiles.utils.ItemManager;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.List;
import java.util.UUID;

/** Run with assertions enabled; no test framework or server is required. */
public class BehaviorChecks {
    public static void main(String[] args) throws Exception {
        ProfileManager manager = new ProfileManager();
        UUID uuid = UUID.fromString("00000000-0000-0000-0000-000000000001");
        Profile profile = manager.getOrCreate(uuid);
        assert !profile.isLocked();
        profile.setLocked(true);
        assert manager.getOrCreate(uuid.toString()) == profile;
        assert manager.getOrCreate(uuid).isLocked();
        assert manager.getOrCreate(UUID.randomUUID()) != profile;
        assert new Profile(uuid.toString(), true).isLocked();

        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("""
                items:
                  first:
                    type: HELMET
                    material: DIAMOND_HELMET
                    amount: 2
                    name: '&a{target}'
                    slots: [0, 8]
                    glowing: true
                    hideAttributes: true
                    usePermission: true
                    permission: example.permission
                    lore: ['{target_status}', '%player_name%']
                    leftClickCommands: ['[PLAYER] profile {target}']
                    rightClickCommands: ['[CLOSE]']
                    customModelData: 123
                    itemModel: minecraft:diamond_helmet
                    onlyOwner: true
                    onlyVisitor: false
                    priority: 7
                  defaults: {}
                """);
        List<GUIItem> items = ItemsLoader.readItems(config);
        assert items.size() == 2;
        assert items.getFirst().equals(new GUIItem("HELMET", "DIAMOND_HELMET", 2,
                "&a{target}", List.of(0, 8), true, true, true, "example.permission",
                List.of("{target_status}", "%player_name%"),
                List.of("[PLAYER] profile {target}"), List.of("[CLOSE]"),
                123, "minecraft:diamond_helmet", true, false, 7));
        GUIItem defaults = items.get(1);
        assert defaults.type().equals("DUMMY");
        assert defaults.material().equals("BARRIER");
        assert defaults.amount() == 0;
        assert defaults.priority() == 100;
        assert defaults.permission().equals("invalid.permission");
        assert defaults.itemModel().isEmpty();
        assert defaults.slots().isEmpty();
        assert defaults.leftCommands().isEmpty();
        assert defaults.rightCommands().isEmpty();
        assert ItemsLoader.readItems(new YamlConfiguration()).isEmpty();
        for (String resource : List.of("gui.yml", "custom-gui/punish-gui.yml")) {
            List<GUIItem> bundled = ItemsLoader.readItems(YamlConfiguration.loadConfiguration(
                    new File("canvas/src/main/resources", resource)));
            assert !bundled.isEmpty() : resource;
            assert bundled.stream().allMatch(guiItem -> !guiItem.slots().isEmpty());
        }
        for (String version : List.of("1.21.5-R0.1-SNAPSHOT", "1.21.11-R0.1-SNAPSHOT", "26.0-R0.1-SNAPSHOT", "26.3-R0.1-SNAPSHOT", "26.3.1-R0.1", "26.3.build.979-stable")) {
            assert ItemManager.isVersionAtLeast(version, 1, 9, 0);
            assert ItemManager.isVersionAtLeast(version, 1, 14, 0);
            assert ItemManager.isVersionAtLeast(version, 1, 21, 2);
        }
        assert !ItemManager.isVersionAtLeast("1.8.8-R0.1", 1, 9, 0);
        assert !ItemManager.isVersionAtLeast("1.7.10-R0.1", 1, 9, 0);
        assert !ItemManager.isVersionAtLeast("1.13.2-R0.1", 1, 14, 0);
        assert !ItemManager.isVersionAtLeast("invalid", 1, 14, 0);
        assert !ItemManager.isVersionAtLeast("1.x-R0.1", 1, 14, 0);
        for (String bad : List.of("size: 0", "size: 10", "size: 63", "size: '27'",
                "size: 9\nitems: false", "size: 9\nitems: {bad: false}",
                "size: 9\nitems: {bad: {slots: [-1]}}", "size: 9\nitems: {bad: {slots: [9]}}",
                "size: 9\nitems: {bad: {slots: ['0']}}")) {
            config.loadFromString(bad);
            boolean rejected = false;
            try {
                if (config != null) {
                    ItemsLoader.validateMenu(config);
                }
            } catch (IllegalArgumentException expected) {
                rejected |= true;
            }
            assert rejected : bad;
        }
        config.loadFromString("size: 9");
        ItemsLoader.validateMenu(config);
        config.loadFromString("size: 9\nitems: {first: {slots: [0, 8]}}");
        ItemsLoader.validateMenu(config);

        // Verify Floodgate Bedrock UUID detection
        UUID bedrockUuid = new UUID(0L, 123456789L);
        assert com.muhammaddaffa.playerprofiles.hooks.floodgate.FloodgateHook.isBedrockPlayer(bedrockUuid);
        UUID javaUuid = UUID.randomUUID();
        assert !com.muhammaddaffa.playerprofiles.hooks.floodgate.FloodgateHook.isBedrockPlayer(new UUID(1L, javaUuid.getLeastSignificantBits()));

        // Verify NBT parsing with GZIP
        java.io.ByteArrayOutputStream byteOut = new java.io.ByteArrayOutputStream();
        try (java.io.DataOutputStream out = new java.io.DataOutputStream(new java.util.zip.GZIPOutputStream(byteOut))) {
            out.writeByte(10); // TAG_Compound
            out.writeUTF("");  // Root name
            // SelectedItemSlot: 0
            out.writeByte(3); // TAG_Int
            out.writeUTF("SelectedItemSlot");
            out.writeInt(0);
            // Inventory: List of Compounds
            out.writeByte(9); // TAG_List
            out.writeUTF("Inventory");
            out.writeByte(10); // elemType = TAG_Compound
            out.writeInt(2);   // 2 entries

            // Head slot (103)
            out.writeByte(1); // TAG_Byte (Slot)
            out.writeUTF("Slot");
            out.writeByte(103);
            out.writeByte(8); // TAG_String (id)
            out.writeUTF("id");
            out.writeUTF("minecraft:diamond_helmet");
            out.writeByte(3); // TAG_Int (count)
            out.writeUTF("count");
            out.writeInt(1);
            out.writeByte(0); // TAG_End

            // MainHand in slot 0
            out.writeByte(1); // TAG_Byte (Slot)
            out.writeUTF("Slot");
            out.writeByte(0);
            out.writeByte(8); // TAG_String (id)
            out.writeUTF("id");
            out.writeUTF("minecraft:netherite_sword");
            out.writeByte(3); // TAG_Int (count)
            out.writeUTF("count");
            out.writeInt(1);
            out.writeByte(0); // TAG_End

            out.writeByte(0); // TAG_End root
        }

        com.muhammaddaffa.playerprofiles.utils.nbt.NBTCompound rootTag =
                com.muhammaddaffa.playerprofiles.utils.nbt.NBTReader.readStream(new java.io.ByteArrayInputStream(byteOut.toByteArray()));
        assert rootTag.getInt("SelectedItemSlot") == 0;
        com.muhammaddaffa.playerprofiles.inventory.OfflineEquipment equipment =
                com.muhammaddaffa.playerprofiles.utils.PlayerDataLoader.parseEquipment(rootTag);
        assert "minecraft:diamond_helmet".equals(equipment.getRawItemId(103));
        assert "minecraft:netherite_sword".equals(equipment.getRawItemId(0));
        assert equipment.getRawItemId(102) == null;

        // Verify modern 26.x "equipment" compound parsing
        java.io.ByteArrayOutputStream modernOut = new java.io.ByteArrayOutputStream();
        try (java.io.DataOutputStream out = new java.io.DataOutputStream(new java.util.zip.GZIPOutputStream(modernOut))) {
            out.writeByte(10); // TAG_Compound (root)
            out.writeUTF("");

            out.writeByte(3); // TAG_Int (SelectedItemSlot)
            out.writeUTF("SelectedItemSlot");
            out.writeInt(0);

            // equipment: TAG_Compound
            out.writeByte(10);
            out.writeUTF("equipment");

            // head: netherite_helmet
            out.writeByte(10);
            out.writeUTF("head");
            out.writeByte(8);
            out.writeUTF("id");
            out.writeUTF("minecraft:netherite_helmet");
            out.writeByte(0); // TAG_End head

            // chest: netherite_chestplate
            out.writeByte(10);
            out.writeUTF("chest");
            out.writeByte(8);
            out.writeUTF("id");
            out.writeUTF("minecraft:netherite_chestplate");
            out.writeByte(0); // TAG_End chest

            // legs: netherite_leggings
            out.writeByte(10);
            out.writeUTF("legs");
            out.writeByte(8);
            out.writeUTF("id");
            out.writeUTF("minecraft:netherite_leggings");
            out.writeByte(0); // TAG_End legs

            // feet: netherite_boots
            out.writeByte(10);
            out.writeUTF("feet");
            out.writeByte(8);
            out.writeUTF("id");
            out.writeUTF("minecraft:netherite_boots");
            out.writeByte(0); // TAG_End feet

            // offhand: totem_of_undying
            out.writeByte(10);
            out.writeUTF("offhand");
            out.writeByte(8);
            out.writeUTF("id");
            out.writeUTF("minecraft:totem_of_undying");
            out.writeByte(0); // TAG_End offhand

            // mainhand: mace
            out.writeByte(10);
            out.writeUTF("mainhand");
            out.writeByte(8);
            out.writeUTF("id");
            out.writeUTF("minecraft:mace");
            out.writeByte(0); // TAG_End mainhand

            out.writeByte(0); // TAG_End equipment
            out.writeByte(0); // TAG_End root
        }

        com.muhammaddaffa.playerprofiles.utils.nbt.NBTCompound modernRoot =
                com.muhammaddaffa.playerprofiles.utils.nbt.NBTReader.readStream(new java.io.ByteArrayInputStream(modernOut.toByteArray()));
        com.muhammaddaffa.playerprofiles.inventory.OfflineEquipment modernEquip =
                com.muhammaddaffa.playerprofiles.utils.PlayerDataLoader.parseEquipment(modernRoot);
        assert "minecraft:netherite_helmet".equals(modernEquip.getRawItemId(103));
        assert "minecraft:netherite_chestplate".equals(modernEquip.getRawItemId(102));
        assert "minecraft:netherite_leggings".equals(modernEquip.getRawItemId(101));
        assert "minecraft:netherite_boots".equals(modernEquip.getRawItemId(100));
        assert "minecraft:totem_of_undying".equals(modernEquip.getRawItemId(-106));
        assert "minecraft:mace".equals(modernEquip.getRawItemId(0));

        // Lookup path check for modern storage directory
        UUID testUuid = UUID.randomUUID();
        File testDir = new File("world/players/" + "d" + "ata");
        testDir.mkdirs();
        File testDat = new File(testDir, testUuid + ".dat");
        try {
            testDat.createNewFile();
            File found = com.muhammaddaffa.playerprofiles.utils.PlayerDataLoader.getPlayerDataFile(testUuid);
            assert found != null && found.exists() : "Failed to find 26.x storage file";
        } finally {
            testDat.delete();
            testDir.delete();
            new File("world/players").delete();
            new File("world").delete();
        }

        // Verify 30-second combat timer functionality
        UUID combatUuid = UUID.randomUUID();
        long now = System.currentTimeMillis();
        com.muhammaddaffa.playerprofiles.ConfigValue.DISABLE_IN_COMBAT_ENABLED = true;
        com.muhammaddaffa.playerprofiles.ConfigValue.DISABLE_IN_COMBAT_DURATION = 30;
        com.muhammaddaffa.playerprofiles.manager.combat.CombatManager.tagCombat(combatUuid, 30, now);
        assert com.muhammaddaffa.playerprofiles.manager.combat.CombatManager.isInCombat(combatUuid, now) : "Should be in combat at t=0";
        assert com.muhammaddaffa.playerprofiles.manager.combat.CombatManager.getRemainingSeconds(combatUuid, now) == 30L : "Remaining seconds should be 30";
        assert com.muhammaddaffa.playerprofiles.manager.combat.CombatManager.getRemainingSeconds(combatUuid, now + 10_000L) == 20L : "Remaining seconds should be 20 at t+10s";
        assert !com.muhammaddaffa.playerprofiles.manager.combat.CombatManager.isInCombat(combatUuid, now + 31_000L) : "Should no longer be in combat after 30 seconds";
        com.muhammaddaffa.playerprofiles.manager.combat.CombatManager.clear(combatUuid);

        // Verify bmcplayerprofile and bmcplayerprofilereload in config and plugin descriptors
        YamlConfiguration configDesc = YamlConfiguration.loadConfiguration(new File("canvas/src/main/resources/config.yml"));
        List<String> bmcAliases = configDesc.getStringList("commandAliases.bmcplayerprofile");
        assert bmcAliases.contains("bmcplayerprofiles") && bmcAliases.contains("playerprofile");
        List<String> reloadAliases = configDesc.getStringList("commandAliases.bmcplayerprofilereload");
        assert reloadAliases.contains("bmcprofilereload");

        YamlConfiguration pluginDesc = YamlConfiguration.loadConfiguration(new File("canvas/src/main/resources/plugin.yml"));
        assert pluginDesc.contains("commands.bmcplayerprofile");
        assert pluginDesc.contains("commands.bmcplayerprofilereload");
        assert pluginDesc.contains("commands.vprofile");

        System.out.println("Behavior checks passed: profile state, entry defaults/order, version boundaries, offline NBT parsing, Bedrock detection, 26.x equipment, directory paths, 30s combat timer, and bmcplayerprofile commands.");
        // Verify proxy config options
        assert !configDesc.getBoolean("proxy.enabled");
        assert "AUTO".equalsIgnoreCase(configDesc.getString("proxy.mode"));
        assert configDesc.getString("proxy.secretFile").equals("secret.pem");

        // Verify SecretManager generation and verification
        File testSecretDir = new File("build_test_secrets");
        testSecretDir.mkdirs();
        try {
            com.muhammaddaffa.playerprofiles.proxy.SecretManager secretManager =
                    new com.muhammaddaffa.playerprofiles.proxy.SecretManager(testSecretDir, "secret.pem");
            secretManager.ensureSecretLoaded();
            File secretFile = secretManager.getSecretFile();
            assert secretFile.exists() : "secret.pem should be generated";
            String secretFileText = java.nio.file.Files.readString(secretFile.toPath());
            assert secretFileText.contains(com.muhammaddaffa.playerprofiles.proxy.SecretManager.PEM_HEADER);
            assert secretFileText.contains(com.muhammaddaffa.playerprofiles.proxy.SecretManager.PEM_FOOTER);

            byte[] sampleMessage = "test_player_payload".getBytes(java.nio.charset.StandardCharsets.UTF_8);
            byte[] hmacSig = secretManager.computeHmac(sampleMessage);
            assert secretManager.verifyHmac(sampleMessage, hmacSig) : "Valid HMAC signature should pass";
            byte[] corruptedSig = hmacSig.clone();
            corruptedSig[0] ^= 0xFF;
            assert !secretManager.verifyHmac(sampleMessage, corruptedSig) : "Corrupted HMAC signature should fail";

            // Verify ProxyProtocol packet serialization and parsing
            UUID testQueryId = UUID.randomUUID();
            UUID testTargetUuid = UUID.randomUUID();
            byte[] serializedQuery = com.muhammaddaffa.playerprofiles.proxy.ProxyProtocol.serializeQuery(
                    testQueryId, testTargetUuid, secretManager
            );
            com.muhammaddaffa.playerprofiles.proxy.ProxyProtocol.InboundQuery parsedQuery =
                    com.muhammaddaffa.playerprofiles.proxy.ProxyProtocol.parseQuery(serializedQuery, secretManager);
            assert parsedQuery != null && parsedQuery.authenticated() : "Parsed query should be authenticated";
            assert testQueryId.equals(parsedQuery.queryIdentifier());
            assert testTargetUuid.equals(parsedQuery.requestedPlayerUuid());

            byte[] serializedResponse = com.muhammaddaffa.playerprofiles.proxy.ProxyProtocol.serializeResponse(
                    testQueryId,
                    com.muhammaddaffa.playerprofiles.proxy.ProxyProtocol.STATUS_SUCCESS,
                    sampleMessage,
                    secretManager
            );
            com.muhammaddaffa.playerprofiles.proxy.ProxyProtocol.InboundResponse parsedResponse =
                    com.muhammaddaffa.playerprofiles.proxy.ProxyProtocol.parseResponse(serializedResponse, secretManager);
            assert parsedResponse != null && parsedResponse.authenticated() : "Parsed response should be authenticated";
            assert testQueryId.equals(parsedResponse.queryIdentifier());
            assert parsedResponse.statusIndicator() == com.muhammaddaffa.playerprofiles.proxy.ProxyProtocol.STATUS_SUCCESS;
            assert java.util.Arrays.equals(sampleMessage, parsedResponse.contentBytes());

            // Verify ProxyStorageFinder
            File testPlayerFile = new File(testSecretDir, testTargetUuid + ".dat");
            testPlayerFile.createNewFile();
            assert com.muhammaddaffa.playerprofiles.proxy.ProxyStorageFinder.locatePlayerFile(testSecretDir, testTargetUuid) != null;
            testPlayerFile.delete();
        } finally {
            new File(testSecretDir, "secret.pem").delete();
            testSecretDir.delete();
        }

        // Verify gui.yml console commands for zMenu with boolean argument
        YamlConfiguration guiConfig = YamlConfiguration.loadConfiguration(new File("canvas/src/main/resources/gui.yml"));
        List<String> reportLeftCmds = guiConfig.getStringList("items.reportTarget.leftClickCommands");
        assert reportLeftCmds.contains("[CONSOLE] zmenu open report {player} false target:{target}") : "reportTarget should run [CONSOLE] zmenu open report {player} false target:{target}";
        List<String> payRightCmds = guiConfig.getStringList("items.payTarget.rightClickCommands");
        assert payRightCmds.contains("[CONSOLE] zmenu open payments {player} false target:{target}") : "payTarget should run [CONSOLE] zmenu open payments {player} false target:{target}";
        List<String> ignoreRightCmds = guiConfig.getStringList("items.ignoreTarget.rightClickCommands");
        assert ignoreRightCmds.contains("[CONSOLE] zmenu open player_ignore_menu {player} false target:{target}") : "ignoreTarget should run [CONSOLE] zmenu open player_ignore_menu {player} false target:{target}";
        List<String> profileLeftCmds = guiConfig.getStringList("items.PlayerProfile.leftClickCommands");
        assert profileLeftCmds.contains("[CONSOLE] zmenu open profile {player} false") : "PlayerProfile should run [CONSOLE] zmenu open profile {player} false";

        // Verify zMenu player scope and boolean auto-normalization
        assert "zmenu open report MinedKibbles21 false target:9RHC".equals(
                com.muhammaddaffa.playerprofiles.utils.ClickManager.ensureZMenuPlayerScope("zmenu open report target:9RHC", "MinedKibbles21")
        );
        assert "zmenu open report MinedKibbles21 false target:9RHC".equals(
                com.muhammaddaffa.playerprofiles.utils.ClickManager.ensureZMenuPlayerScope("zmenu open report MinedKibbles21 target:9RHC", "MinedKibbles21")
        );
        assert "zmenu open report MinedKibbles21 false target:9RHC".equals(
                com.muhammaddaffa.playerprofiles.utils.ClickManager.ensureZMenuPlayerScope("zmenu open report MinedKibbles21 false target:9RHC", "MinedKibbles21")
        );
        assert "zmenu open report MinedKibbles21 true target:9RHC".equals(
                com.muhammaddaffa.playerprofiles.utils.ClickManager.ensureZMenuPlayerScope("zmenu open report MinedKibbles21 true target:9RHC", "MinedKibbles21")
        );
        assert "/zm open payments MinedKibbles21 false target:9RHC".equals(
                com.muhammaddaffa.playerprofiles.utils.ClickManager.ensureZMenuPlayerScope("/zm open payments target:9RHC", "MinedKibbles21")
        );
        assert "zmenu open profile MinedKibbles21 false".equals(
                com.muhammaddaffa.playerprofiles.utils.ClickManager.ensureZMenuPlayerScope("zmenu open profile", "MinedKibbles21")
        );
        assert "zmenu open profile MinedKibbles21 false".equals(
                com.muhammaddaffa.playerprofiles.utils.ClickManager.ensureZMenuPlayerScope("zmenu open profile MinedKibbles21", "MinedKibbles21")
        );
        assert "pay 9RHC 1000".equals(
                com.muhammaddaffa.playerprofiles.utils.ClickManager.ensureZMenuPlayerScope("pay 9RHC 1000", "MinedKibbles21")
        );

        // Verify Folia helpers and cross-region target snapshot fallback behavior outside live server
        assert com.muhammaddaffa.playerprofiles.utils.Utils.isOwnedByCurrentRegion(null);
        java.util.concurrent.atomic.AtomicBoolean actionRan = new java.util.concurrent.atomic.AtomicBoolean(false);
        com.muhammaddaffa.playerprofiles.utils.Utils.runOnGlobalThread(() -> actionRan.set(true));
        assert actionRan.get() : "runOnGlobalThread should execute immediately when server is null";

        UUID snapshotUuid = UUID.randomUUID();
        com.muhammaddaffa.playerprofiles.inventory.ProfileTarget.CapturedTargetState snapshotState =
                new com.muhammaddaffa.playerprofiles.inventory.ProfileTarget.CapturedTargetState(
                        null,
                        snapshotUuid,
                        "9RHC",
                        "9RHC",
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        java.util.Collections.emptyMap(),
                        20.0,
                        0.5f,
                        12,
                        42,
                        "SURVIVAL",
                        "world",
                        null,
                        java.util.List.of("spawn"),
                        true,
                        15L,
                        false,
                        false,
                        java.util.Map.of("%essentials_nickname%", "NineRHC")
                );
        assert snapshotState.isCrossRegionSnapshot();
        assert "9RHC".equals(snapshotState.getName());
        assert snapshotState.getHealth() == 20.0;
        assert snapshotState.getPing() == 42;
        assert snapshotState.isInCombat();
        assert snapshotState.getCombatRemainingSeconds() == 15L;
        assert java.util.List.of("spawn").equals(snapshotState.getCapturedRegions());
        assert "NineRHC".equals(snapshotState.getCapturedPlaceholders().get("%essentials_nickname%"));

        // Verify playerprofiles.vp permission registration and view permission logic
        YamlConfiguration pluginDescriptor = YamlConfiguration.loadConfiguration(new File("canvas/src/main/resources/plugin.yml"));
        assert pluginDescriptor.isConfigurationSection("permissions.playerprofiles.vp")
                : "plugin.yml should declare playerprofiles.vp";
        org.bukkit.permissions.Permissible vpHolder = createPermissible(java.util.Set.of("playerprofiles.vp"), java.util.Set.of());
        assert com.muhammaddaffa.playerprofiles.inventory.InventoryManager.hasOwnViewPermission(vpHolder);
        assert com.muhammaddaffa.playerprofiles.inventory.InventoryManager.hasOthersViewPermission(vpHolder);
        org.bukkit.permissions.Permissible vpOwnOnly = createPermissible(java.util.Set.of("playerprofiles.vp"), java.util.Set.of("playerprofiles.vp.others"));
        assert com.muhammaddaffa.playerprofiles.inventory.InventoryManager.hasOwnViewPermission(vpOwnOnly);
        assert !com.muhammaddaffa.playerprofiles.inventory.InventoryManager.hasOthersViewPermission(vpOwnOnly);
        org.bukkit.permissions.Permissible noPerms = createPermissible(java.util.Set.of(), java.util.Set.of());
        assert !com.muhammaddaffa.playerprofiles.inventory.InventoryManager.hasOwnViewPermission(noPerms);
        assert !com.muhammaddaffa.playerprofiles.inventory.InventoryManager.hasOthersViewPermission(noPerms);

        // Verify granular admin subcommand permission modules
        for (String permNode : java.util.List.of(
                "playerprofiles.reload",
                "playerprofiles.combattimer",
                "playerprofiles.setcombattimer",
                "playerprofiles.listgui",
                "playerprofiles.openprofile",
                "playerprofiles.opengui")) {
            assert pluginDescriptor.isConfigurationSection("permissions." + permNode)
                    : "plugin.yml should declare " + permNode;
        }
        com.muhammaddaffa.playerprofiles.commands.subcommands.ReloadCommand reloadSub =
                new com.muhammaddaffa.playerprofiles.commands.subcommands.ReloadCommand();
        com.muhammaddaffa.playerprofiles.commands.subcommands.SetCombatTimerCommand combatSub =
                new com.muhammaddaffa.playerprofiles.commands.subcommands.SetCombatTimerCommand();
        com.muhammaddaffa.playerprofiles.commands.subcommands.ListGUICommand listGuiSub =
                new com.muhammaddaffa.playerprofiles.commands.subcommands.ListGUICommand();
        com.muhammaddaffa.playerprofiles.commands.subcommands.OpenProfileCommand openProfileSub =
                new com.muhammaddaffa.playerprofiles.commands.subcommands.OpenProfileCommand();
        com.muhammaddaffa.playerprofiles.commands.subcommands.OpenGUICommand openGuiSub =
                new com.muhammaddaffa.playerprofiles.commands.subcommands.OpenGUICommand();

        org.bukkit.command.CommandSender reloadOnly = createSender(java.util.Set.of("playerprofiles.reload"));
        assert reloadSub.isPermitted(reloadOnly);
        assert !combatSub.isPermitted(reloadOnly);
        assert !listGuiSub.isPermitted(reloadOnly);

        org.bukkit.command.CommandSender combatOnly = createSender(java.util.Set.of("playerprofiles.combattimer"));
        assert combatSub.isPermitted(combatOnly);
        assert combatSub.isPermitted(createSender(java.util.Set.of("playerprofiles.setcombattimer")));
        assert listGuiSub.isPermitted(createSender(java.util.Set.of("playerprofiles.listgui")));
        assert openProfileSub.isPermitted(createSender(java.util.Set.of("playerprofiles.openprofile")));
        assert openGuiSub.isPermitted(createSender(java.util.Set.of("playerprofiles.opengui")));

        org.bukkit.command.CommandSender adminHolder = createSender(java.util.Set.of("playerprofiles.admin"));
        assert reloadSub.isPermitted(adminHolder)
                && combatSub.isPermitted(adminHolder)
                && listGuiSub.isPermitted(adminHolder)
                && openProfileSub.isPermitted(adminHolder)
                && openGuiSub.isPermitted(adminHolder);

        assert !com.muhammaddaffa.playerprofiles.manager.DependencyManager.ZMENU;
        assert !com.muhammaddaffa.playerprofiles.manager.DependencyManager.FLOODGATE;

        // Verify native Canvas plugin descriptor and color/MiniMessage rendering
        YamlConfiguration canvasDescriptor = YamlConfiguration.loadConfiguration(new File("canvas/src/main/resources/plugin.yml"));
        assert canvasDescriptor.getBoolean("canvas-supported") : "canvas plugin.yml must declare canvas-supported: true";
        assert !canvasDescriptor.contains("folia-supported") : "canvas plugin.yml should use canvas-supported instead of folia-supported";
        assert canvasDescriptor.isConfigurationSection("permissions.playerprofiles.vp");
        assert canvasDescriptor.isConfigurationSection("permissions.playerprofiles.reload");
        String renderedLegacy = com.muhammaddaffa.playerprofiles.utils.Utils.color("&aHello {#55ff55}World");
        assert renderedLegacy != null && renderedLegacy.contains("Hello") && renderedLegacy.contains("World");

        // Verify Part 2 zMenu soft-dependency & Java/Bedrock routing separator
        assert configDesc.getBoolean("zmenu.fallbackOnDeny");
        assert configDesc.getBoolean("zmenu.java.enabled");
        assert !configDesc.getBoolean("zmenu.bedrock.enabled");
        assert com.muhammaddaffa.playerprofiles.inventory.InventoryManager.resolveMainMenuRoute(false, true, true, true, false, true)
                == com.muhammaddaffa.playerprofiles.inventory.InventoryManager.ZMenuRoute.DELEGATE_JAVA;
        assert com.muhammaddaffa.playerprofiles.inventory.InventoryManager.resolveMainMenuRoute(true, true, true, true, false, false)
                == com.muhammaddaffa.playerprofiles.inventory.InventoryManager.ZMenuRoute.FALLBACK_NATIVE;
        assert com.muhammaddaffa.playerprofiles.inventory.InventoryManager.resolveMainMenuRoute(true, true, true, true, true, true)
                == com.muhammaddaffa.playerprofiles.inventory.InventoryManager.ZMenuRoute.DELEGATE_BEDROCK;
        assert com.muhammaddaffa.playerprofiles.inventory.InventoryManager.resolveMainMenuRoute(true, false, true, true, true, true)
                == com.muhammaddaffa.playerprofiles.inventory.InventoryManager.ZMenuRoute.FALLBACK_NATIVE;
        assert com.muhammaddaffa.playerprofiles.inventory.InventoryManager.resolveMainMenuRoute(true, false, true, true, true, false)
                == com.muhammaddaffa.playerprofiles.inventory.InventoryManager.ZMenuRoute.DENY;
        assert com.muhammaddaffa.playerprofiles.inventory.InventoryManager.resolveMainMenuRoute(false, false, true, true, false, false)
                == com.muhammaddaffa.playerprofiles.inventory.InventoryManager.ZMenuRoute.DENY;
        assert "say hi".equals(com.muhammaddaffa.playerprofiles.utils.ClickManager.resolvePlatformCommand("[JAVA] say hi", false));
        assert com.muhammaddaffa.playerprofiles.utils.ClickManager.resolvePlatformCommand("[JAVA] say hi", true) == null;
        assert "say bedrock".equals(com.muhammaddaffa.playerprofiles.utils.ClickManager.resolvePlatformCommand("[BEDROCK] say bedrock", true));
        assert com.muhammaddaffa.playerprofiles.utils.ClickManager.resolvePlatformCommand("[BEDROCK] say bedrock", false) == null;
        assert com.muhammaddaffa.playerprofiles.utils.ClickManager.isZMenuCommand("zmenu open report Steve false");
        assert com.muhammaddaffa.playerprofiles.utils.ClickManager.isZMenuCommand("/zm open profile Steve false");
        assert !com.muhammaddaffa.playerprofiles.utils.ClickManager.isZMenuCommand("say hello");

        // Verify Part 3 dedicated webhooks/*.yml parsing, token substitution, JSON escaping, and URL masking
        YamlConfiguration reportsHookYaml = YamlConfiguration.loadConfiguration(new File("canvas/src/main/resources/webhooks/reports.yml"));
        YamlConfiguration punishHookYaml = YamlConfiguration.loadConfiguration(new File("canvas/src/main/resources/webhooks/punishments.yml"));
        com.muhammaddaffa.playerprofiles.webhook.WebhookConfig reportsHook =
                com.muhammaddaffa.playerprofiles.webhook.WebhookConfig.parse("reports", reportsHookYaml);
        com.muhammaddaffa.playerprofiles.webhook.WebhookConfig punishHook =
                com.muhammaddaffa.playerprofiles.webhook.WebhookConfig.parse("punishments", punishHookYaml);
        assert reportsHook.enabled() && reportsHook.embeds().size() == 1;
        assert reportsHook.embeds().get(0).color() == 0xFF1744;
        assert !punishHook.enabled() && punishHook.embeds().get(0).color() == 0xFF9800;
        assert "reports".equals(com.muhammaddaffa.playerprofiles.webhook.WebhookManager.normalizeName("Reports.yml"));

        String payload = com.muhammaddaffa.playerprofiles.webhook.DiscordWebhookService.buildPayload(
                reportsHook,
                java.util.Map.of(
                        "player", "Steve",
                        "target", "9RHC",
                        "category", "Claim Griefing",
                        "reason", "Quoted \"test\"\nLine2"
                )
        );
        assert payload.contains("\"color\":16717636");
        assert payload.contains("`9RHC`") && payload.contains("`Steve`");
        assert payload.contains("Quoted \\\"test\\\"\\nLine2");
        assert "https://discord.com/api/webhooks/123/***".equals(
                com.muhammaddaffa.playerprofiles.webhook.DiscordWebhookService.maskUrl("https://discord.com/api/webhooks/123/secret_token")
        );
        String[] webhookParts = com.muhammaddaffa.playerprofiles.utils.ClickManager.parseWebhookAction("punishments Kicked for griefing");
        assert "punishments".equals(webhookParts[0]) && "Kicked for griefing".equals(webhookParts[1]);

        // Part 4: Bedrock Cumulus forms YAML model, hex->§ palette conversion, and Hybrid config assertions
        YamlConfiguration part4MainConfig = YamlConfiguration.loadConfiguration(new File("canvas/src/main/resources/config.yml"));
        assert part4MainConfig.getBoolean("bedrockForms.enabled");
        assert "HYBRID".equalsIgnoreCase(part4MainConfig.getString("bedrockForms.equipment.mode"));

        YamlConfiguration guiDefaults = YamlConfiguration.loadConfiguration(new File("canvas/src/main/resources/gui.yml"));
        assert "gui_bedrock.yml".equals(guiDefaults.getString("bedrock_menu"));
        YamlConfiguration punishDefaults = YamlConfiguration.loadConfiguration(new File("canvas/src/main/resources/custom-gui/punish-gui.yml"));
        assert "punish-bedrock.yml".equals(punishDefaults.getString("bedrock_menu"));

        YamlConfiguration bedrockMainCfg = YamlConfiguration.loadConfiguration(new File("canvas/src/main/resources/gui_bedrock.yml"));
        com.muhammaddaffa.playerprofiles.bedrock.BedrockMenu bedrockMainMenu =
                com.muhammaddaffa.playerprofiles.bedrock.BedrockMenu.parse("gui_bedrock.yml", bedrockMainCfg);
        assert bedrockMainMenu.formType() == com.muhammaddaffa.playerprofiles.bedrock.BedrockMenu.FormType.SIMPLE;
        assert bedrockMainMenu.buttons().size() == 6;
        assert bedrockMainMenu.buttons().get(0).priority() == 1;
        assert "equipment".equals(bedrockMainMenu.buttons().get(0).id());
        assert bedrockMainMenu.buttons().get(2).onlyVisitor();

        YamlConfiguration bedrockPunishCfg = YamlConfiguration.loadConfiguration(new File("canvas/src/main/resources/bedrock_menus/punish-bedrock.yml"));
        com.muhammaddaffa.playerprofiles.bedrock.BedrockMenu bedrockPunishMenu =
                com.muhammaddaffa.playerprofiles.bedrock.BedrockMenu.parse("punish-bedrock", bedrockPunishCfg);
        assert bedrockPunishMenu.formType() == com.muhammaddaffa.playerprofiles.bedrock.BedrockMenu.FormType.SIMPLE;
        assert bedrockPunishMenu.buttons().size() >= 5;
        assert bedrockPunishMenu.buttons().get(0).usePermission();
        assert "playerprofiles.kick".equals(bedrockPunishMenu.buttons().get(0).permission());

        String bedrockHexRed = com.muhammaddaffa.playerprofiles.bedrock.BedrockMenu.toBedrockText("&#FF1744&lReport {target}");
        assert !bedrockHexRed.contains("&#FF1744") && bedrockHexRed.startsWith("\u00A7") && bedrockHexRed.contains("\u00A7lReport {target}");
        String bedrockMiniText = com.muhammaddaffa.playerprofiles.bedrock.BedrockMenu.toBedrockText("<#00E5FF><bold>Profile</bold> <reset>{#FFAA00}Tag");
        assert !bedrockMiniText.contains("<#00E5FF>") && !bedrockMiniText.contains("<bold>") && !bedrockMiniText.contains("{#FFAA00}");
        assert bedrockMiniText.contains("\u00A7l") && bedrockMiniText.contains("\u00A7r");

        // Part 5 bridge: /vp web permission & config checks
        assert "https://ps.kibbles.dev/".equals(part4MainConfig.getString("webEditor.url"));
        assert com.muhammaddaffa.playerprofiles.commands.ProfileCommand.hasWebPermission(createSender(java.util.Set.of("playerprofiles.web")));
        assert com.muhammaddaffa.playerprofiles.commands.ProfileCommand.hasWebPermission(createSender(java.util.Set.of("playerprofiles.admin")));
        assert !com.muhammaddaffa.playerprofiles.commands.ProfileCommand.hasWebPermission(createSender(java.util.Set.of("playerprofiles.vp")));

        assert 18 == com.muhammaddaffa.playerprofiles.bedrock.BedrockFormRenderer.computeVisualEquipmentMenuSize(6);
        assert 18 == com.muhammaddaffa.playerprofiles.bedrock.BedrockFormRenderer.computeVisualEquipmentMenuSize(8);
        assert 36 == com.muhammaddaffa.playerprofiles.bedrock.BedrockFormRenderer.computeVisualEquipmentMenuSize(9);

        System.out.println("Behavior checks passed: profile state, entry defaults/order, version boundaries, offline NBT parsing, Bedrock detection, 26.x equipment, directory paths, 30s combat timer, bmcplayerprofile commands, proxy secret linkage, operator zmenu actions, webhooks, Bedrock Cumulus forms, and Folia snapshot/threading helpers.");
    }

    private static org.bukkit.command.CommandSender createSender(java.util.Set<String> granted) {
        return createPermissible(granted, java.util.Set.of());
    }

    private static org.bukkit.command.CommandSender createPermissible(java.util.Set<String> granted, java.util.Set<String> explicitlySetDenied) {
        return (org.bukkit.command.CommandSender) java.lang.reflect.Proxy.newProxyInstance(
                BehaviorChecks.class.getClassLoader(),
                new Class<?>[]{org.bukkit.command.CommandSender.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "hasPermission" -> {
                        String perm = String.valueOf(args[0]);
                        yield granted.contains(perm) && !explicitlySetDenied.contains(perm);
                    }
                    case "isPermissionSet" -> {
                        String perm = String.valueOf(args[0]);
                        yield granted.contains(perm) || explicitlySetDenied.contains(perm);
                    }
                    default -> false;
                }
        );
    }
}

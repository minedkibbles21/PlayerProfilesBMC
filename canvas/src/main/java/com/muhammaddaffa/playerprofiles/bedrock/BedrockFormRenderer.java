package com.muhammaddaffa.playerprofiles.bedrock;

import com.muhammaddaffa.playerprofiles.ConfigValue;
import com.muhammaddaffa.playerprofiles.PlayerProfiles;
import com.muhammaddaffa.playerprofiles.inventory.CanvasMenu;
import com.muhammaddaffa.playerprofiles.inventory.ProfileTarget;
import com.muhammaddaffa.playerprofiles.inventory.items.GUIItem;
import com.muhammaddaffa.playerprofiles.manager.DependencyManager;
import com.muhammaddaffa.playerprofiles.manager.customgui.CustomGUI;
import com.muhammaddaffa.playerprofiles.utils.ClickManager;
import com.muhammaddaffa.playerprofiles.utils.Utils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.geysermc.cumulus.form.CustomForm;
import org.geysermc.cumulus.form.Form;
import org.geysermc.cumulus.form.ModalForm;
import org.geysermc.cumulus.form.SimpleForm;
import org.geysermc.cumulus.response.CustomFormResponse;
import org.geysermc.cumulus.util.FormImage;
import org.geysermc.floodgate.api.FloodgateApi;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class BedrockFormRenderer {

    private static final List<String> REPORT_CATEGORIES = List.of(
            "Hacking", "Claim_Griefing", "Scamming", "Use_of_Slurs", "TP_Trapping", "Glitch_Abuse", "Other"
    );

    private BedrockFormRenderer() {
    }

    public static void openProfileForm(Player viewer, ProfileTarget target, boolean forced)
    {
        PlayerProfiles plugin = PlayerProfiles.getInstance();
        if (plugin == null)
        {
            return;
        }
        FileConfiguration guiConfig = PlayerProfiles.GUI_DEFAULT != null ? PlayerProfiles.GUI_DEFAULT.getConfig() : null;
        String declared = guiConfig != null ? guiConfig.getString("bedrock_menu") : null;
        BedrockMenu explicit = declared != null ? plugin.getBedrockMenuManager().getMenu(declared) : null;
        if (explicit != null)
        {
            openConfiguredForm(viewer, explicit, target, forced, null);
            return;
        }
        List<GUIItem> items = plugin.getInventoryManager().getMainMenuItems();
        String title = guiConfig != null ? guiConfig.getString("title", "{target}'s Profile") : "{target}'s Profile";
        openConvertedForm(viewer, title, items, target, forced);
    }

    public static void openCustomBedrockForm(Player viewer, CustomGUI customGui, ProfileTarget target, boolean forced)
    {
        PlayerProfiles plugin = PlayerProfiles.getInstance();
        if (plugin == null)
        {
            return;
        }
        BedrockMenu linked = customGui.bedrockMenu() != null
                ? plugin.getBedrockMenuManager().getMenu(customGui.bedrockMenu())
                : null;
        if (linked != null)
        {
            openConfiguredForm(viewer, linked, target, forced, null);
            return;
        }
        openConvertedForm(viewer, customGui.title(), customGui.items(), target, forced);
    }

    public static void openConfiguredForm(
            Player viewer,
            BedrockMenu menu,
            ProfileTarget target,
            boolean forced,
            @Nullable BedrockMenu backMenu
    )
    {
        String title = formatText(menu.title(), viewer, target, Collections.emptyMap());
        String content = formatText(menu.content(), viewer, target, Collections.emptyMap());

        switch (menu.formType())
        {
            case MODAL -> {
                BedrockMenu.ModalSpec modal = menu.modal();
                String b1 = formatText(modal != null ? modal.button1() : "Confirm", viewer, target, Collections.emptyMap());
                String b2 = formatText(modal != null ? modal.button2() : "Cancel", viewer, target, Collections.emptyMap());
                ModalForm form = ModalForm.builder()
                        .title(title)
                        .content(content)
                        .button1(b1)
                        .button2(b2)
                        .validResultHandler(response -> Utils.runOnEntityThread(viewer, () ->
                        {
                            if (!viewer.isOnline() || modal == null)
                            {
                                return;
                            }
                            List<String> actions = response.clickedFirst() ? modal.button1Actions() : modal.button2Actions();
                            ClickManager.executeActions(actions, viewer, target, forced, Collections.emptyMap());
                        }))
                        .build();
                sendForm(viewer, form);
            }
            case CUSTOM -> buildAndSendCustomForm(viewer, menu, title, target, forced);
            case SIMPLE -> {
                List<BedrockMenu.BedrockButton> visibleButtons = filterVisibleButtons(menu.buttons(), viewer, target);
                SimpleForm.Builder builder = SimpleForm.builder().title(title).content(content);
                for (BedrockMenu.BedrockButton button : visibleButtons)
                {
                    String label = formatText(button.text(), viewer, target, Collections.emptyMap());
                    FormImage image = resolveImage(button.iconType(), formatTextPlain(button.icon(), viewer, target));
                    if (image != null)
                    {
                        builder.button(label, image);
                    }
                    else
                    {
                        builder.button(label);
                    }
                }
                if (backMenu != null)
                {
                    builder.button("\u00A7cBack", FormImage.Type.PATH, "textures/blocks/barrier");
                }
                builder.validResultHandler(response -> Utils.runOnEntityThread(viewer, () ->
                {
                    if (!viewer.isOnline())
                    {
                        return;
                    }
                    int index = response.clickedButtonId();
                    if (backMenu != null && index == visibleButtons.size())
                    {
                        openConfiguredForm(viewer, backMenu, target, forced, null);
                        return;
                    }
                    if (index < 0 || index >= visibleButtons.size())
                    {
                        return;
                    }
                    BedrockMenu.BedrockButton clicked = visibleButtons.get(index);
                    List<String> actions = resolveButtonActions(clicked, viewer, target);
                    ClickManager.executeActions(actions, viewer, target, forced, Collections.emptyMap());
                }));
                sendForm(viewer, builder.build());
            }
        }
    }

    private static void buildAndSendCustomForm(Player viewer, BedrockMenu menu, String title, ProfileTarget target, boolean forced)
    {
        CustomForm.Builder builder = CustomForm.builder().title(title);
        List<BedrockMenu.BedrockElement> elements = menu.elements();
        for (BedrockMenu.BedrockElement element : elements)
        {
            String label = formatText(element.label(), viewer, target, Collections.emptyMap());
            switch (element.type())
            {
                case LABEL -> builder.label(label);
                case INPUT -> builder.input(
                        label,
                        formatTextPlain(element.placeholder(), viewer, target),
                        formatTextPlain(element.defaultValue(), viewer, target)
                );
                case TOGGLE -> builder.toggle(label, Boolean.parseBoolean(element.defaultValue()));
                case SLIDER -> {
                    float defVal = element.min();
                    if (!element.defaultValue().isBlank())
                    {
                        try
                        {
                            defVal = Float.parseFloat(element.defaultValue());
                        }
                        catch (NumberFormatException ignored) {}
                    }
                    builder.slider(label, element.min(), element.max(), Math.max(0.1f, element.step()), defVal);
                }
                case DROPDOWN -> {
                    List<String> opts = element.options().stream()
                            .map(opt -> formatText(opt, viewer, target, Collections.emptyMap()))
                            .toList();
                    builder.dropdown(label, opts);
                }
            }
        }
        builder.validResultHandler(response -> Utils.runOnEntityThread(viewer, () ->
        {
            if (!viewer.isOnline())
            {
                return;
            }
            Map<String, String> inputs = extractCustomResponses(elements, response);
            ClickManager.executeActions(menu.submitActions(), viewer, target, forced, inputs);
        }));
        sendForm(viewer, builder.build());
    }

    private static Map<String, String> extractCustomResponses(List<BedrockMenu.BedrockElement> elements, CustomFormResponse response)
    {
        Map<String, String> inputs = new HashMap<>();
        int index = 0;
        for (BedrockMenu.BedrockElement element : elements)
        {
            if (element.type() == BedrockMenu.ElementType.LABEL)
            {
                continue;
            }
            String value = switch (element.type())
            {
                case DROPDOWN -> {
                    int selected = response.asDropdown();
                    yield (selected >= 0 && selected < element.options().size())
                            ? element.options().get(selected)
                            : String.valueOf(selected);
                }
                case INPUT -> response.asInput();
                case TOGGLE -> String.valueOf(response.asToggle());
                case SLIDER -> {
                    float raw = response.asSlider();
                    yield raw == Math.floor(raw) ? String.valueOf((long) raw) : String.valueOf(raw);
                }
                case LABEL -> "";
            };
            inputs.put("input_" + index, value != null ? value : "");
            inputs.put("input_" + element.id(), value != null ? value : "");
            index++;
        }
        return inputs;
    }

    private static void openConvertedForm(Player viewer, String rawTitle, List<GUIItem> rawItems, ProfileTarget target, boolean forced)
    {
        boolean isOwner = viewer.getUniqueId().equals(target.getUniqueId());
        List<GUIItem> sorted = new ArrayList<>(rawItems);
        sorted.sort(Comparator.comparingInt(GUIItem::priority));

        StringBuilder headerBuilder = new StringBuilder();
        boolean hasEquipmentItem = false;
        List<GUIItem> actionItems = new ArrayList<>();

        for (GUIItem item : sorted)
        {
            if ((item.usePermission() && !viewer.hasPermission(item.permission()))
                    || (item.onlyVisitor() && isOwner)
                    || (item.onlyOwner() && !isOwner))
            {
                continue;
            }
            String upperType = item.type().toUpperCase(Locale.ROOT).replace(" ", "_").replace("-", "_");
            if (isEquipmentType(upperType))
            {
                hasEquipmentItem = true;
                continue;
            }
            if (item.material().toUpperCase(Locale.ROOT).startsWith("HEAD;"))
            {
                for (String line : item.lore())
                {
                    String formattedLine = formatText(line, viewer, target, Collections.emptyMap());
                    if (!formattedLine.isBlank())
                    {
                        if (headerBuilder.length() > 0) headerBuilder.append('\n');
                        headerBuilder.append(formattedLine);
                    }
                }
            }
            if (!item.leftCommands().isEmpty() || !item.rightCommands().isEmpty())
            {
                actionItems.add(item);
            }
        }

        SimpleForm.Builder builder = SimpleForm.builder()
                .title(formatText(rawTitle, viewer, target, Collections.emptyMap()))
                .content(headerBuilder.toString());

        List<Runnable> callbacks = new ArrayList<>();
        if (hasEquipmentItem)
        {
            builder.button("\u00A7e\u00A7lArmor & Held Items\n\u00A77View gear & custom textures",
                    FormImage.Type.PATH, "textures/items/diamond_chestplate");
            callbacks.add(() -> openBuiltInForm(viewer, "equipment", target, forced));
        }
        for (GUIItem item : actionItems)
        {
            String btnLabel = formatText(item.name(), viewer, target, Collections.emptyMap());
            builder.button(btnLabel);
            callbacks.add(() -> handleConvertedItemClick(viewer, item, target, forced));
        }

        builder.validResultHandler(response -> Utils.runOnEntityThread(viewer, () ->
        {
            if (!viewer.isOnline())
            {
                return;
            }
            int idx = response.clickedButtonId();
            if (idx >= 0 && idx < callbacks.size())
            {
                callbacks.get(idx).run();
            }
        }));
        sendForm(viewer, builder.build());
    }

    private static void handleConvertedItemClick(Player viewer, GUIItem item, ProfileTarget target, boolean forced)
    {
        List<String> left = item.leftCommands();
        List<String> right = item.rightCommands();
        if (!left.isEmpty() && !right.isEmpty() && !left.equals(right))
        {
            String itemName = formatText(item.name(), viewer, target, Collections.emptyMap());
            ModalForm chooser = ModalForm.builder()
                    .title(itemName)
                    .content("\u00A77Choose an action for \u00A7e" + target.getName() + "\u00A77:")
                    .button1("\u00A7aPrimary Action")
                    .button2("\u00A7eSecondary Action")
                    .validResultHandler(resp -> Utils.runOnEntityThread(viewer, () ->
                    {
                        if (!viewer.isOnline())
                        {
                            return;
                        }
                        List<String> chosen = resp.clickedFirst() ? left : right;
                        ClickManager.executeActions(chosen, viewer, target, forced, Collections.emptyMap());
                    }))
                    .build();
            sendForm(viewer, chooser);
            return;
        }
        List<String> actions = !left.isEmpty() ? left : right;
        ClickManager.executeActions(actions, viewer, target, forced, Collections.emptyMap());
    }

    public static void openBuiltInForm(Player viewer, String rawKind, ProfileTarget target, boolean forced)
    {
        String kind = rawKind == null ? "" : rawKind.trim().toLowerCase(Locale.ROOT);
        switch (kind)
        {
            case "equipment" -> {
                String mode = ConfigValue.BEDROCK_EQUIPMENT_MODE != null
                        ? ConfigValue.BEDROCK_EQUIPMENT_MODE.trim().toUpperCase(Locale.ROOT)
                        : "HYBRID";
                if ("VISUAL_CHEST".equals(mode))
                {
                    openVisualEquipmentStrip(viewer, target, forced);
                }
                else
                {
                    openEquipmentForm(viewer, target, forced, !"FORM_ONLY".equals(mode));
                }
            }
            case "equipment_chest" -> openVisualEquipmentStrip(viewer, target, forced);
            case "report" -> openReportForm(viewer, target);
            case "pay" -> openPayForm(viewer, target);
            case "tpa" -> openTpaForm(viewer, target);
            case "ignore" -> openIgnoreForm(viewer, target);
            default -> openProfileForm(viewer, target, forced);
        }
    }

    private record GearSlot(String label, String defaultIconPath, ItemStack stack) {}

    private static List<GearSlot> collectGearSlots(ProfileTarget target)
    {
        List<GearSlot> list = new ArrayList<>();
        list.add(new GearSlot("Helmet", "textures/items/diamond_helmet", target.getHelmet()));
        list.add(new GearSlot("Chestplate", "textures/items/diamond_chestplate", target.getChestplate()));
        list.add(new GearSlot("Leggings", "textures/items/diamond_leggings", target.getLeggings()));
        list.add(new GearSlot("Boots", "textures/items/diamond_boots", target.getBoots()));
        list.add(new GearSlot("Main Hand", "textures/items/diamond_sword", target.getMainHand()));
        list.add(new GearSlot("Off Hand", "textures/items/shield", target.getOffHand()));

        PlayerProfiles plugin = PlayerProfiles.getInstance();
        if (ConfigValue.BEDROCK_EQUIPMENT_INCLUDE_SLOTS && plugin != null)
        {
            for (GUIItem item : plugin.getInventoryManager().getMainMenuItems())
            {
                String raw = item.type().toUpperCase(Locale.ROOT);
                String mat = item.material().toUpperCase(Locale.ROOT);
                String slotArg = raw.startsWith("SLOT;") || raw.startsWith("SLOTS;")
                        ? raw.split(";", 2)[1]
                        : (mat.startsWith("SLOT;") || mat.startsWith("SLOTS;") ? mat.split(";", 2)[1] : null);
                if (slotArg != null)
                {
                    try
                    {
                        int slotNum = Integer.parseInt(slotArg.trim());
                        ItemStack extra = target.getItem(slotNum);
                        if (extra != null && extra.getType() != Material.AIR)
                        {
                            list.add(new GearSlot("Slot " + slotNum, "textures/items/chest_minecart", extra));
                        }
                    }
                    catch (NumberFormatException ignored) {}
                }
            }
        }
        return list;
    }

    private static void openEquipmentForm(Player viewer, ProfileTarget target, boolean forced, boolean showVisualChestButton)
    {
        List<GearSlot> gear = collectGearSlots(target);
        SimpleForm.Builder builder = SimpleForm.builder()
                .title("\u00A76\u00A7l" + target.getName() + "'s Equipment")
                .content("\u00A77Tap any piece for enchants & lore"
                        + (showVisualChestButton ? ", or use Visual Preview for custom item textures." : "."));

        List<Runnable> actions = new ArrayList<>();
        if (showVisualChestButton)
        {
            builder.button("\u00A7b\u00A7lVisual Item Preview\n\u00A77View real custom textures & models",
                    FormImage.Type.PATH, "textures/blocks/ender_chest_front");
            actions.add(() -> openVisualEquipmentStrip(viewer, target, forced));
        }

        for (GearSlot slot : gear)
        {
            boolean empty = slot.stack() == null || slot.stack().getType() == Material.AIR;
            String itemName = empty ? "\u00A7cEmpty" : describeItemName(slot.stack());
            String buttonText = "\u00A7e" + slot.label() + "\n" + itemName;
            String iconPath = empty ? "textures/blocks/barrier" : slot.defaultIconPath();
            builder.button(buttonText, FormImage.Type.PATH, iconPath);
            actions.add(() ->
            {
                if (!empty)
                {
                    openItemDetailsForm(viewer, slot.label(), slot.stack(), target, forced, showVisualChestButton);
                }
                else
                {
                    openEquipmentForm(viewer, target, forced, showVisualChestButton);
                }
            });
        }

        builder.button("\u00A7cBack to Profile", FormImage.Type.PATH, "textures/blocks/barrier");
        actions.add(() -> openProfileForm(viewer, target, forced));

        builder.validResultHandler(response -> Utils.runOnEntityThread(viewer, () ->
        {
            if (!viewer.isOnline())
            {
                return;
            }
            int idx = response.clickedButtonId();
            if (idx >= 0 && idx < actions.size())
            {
                actions.get(idx).run();
            }
        }));
        sendForm(viewer, builder.build());
    }

    private static void openItemDetailsForm(
            Player viewer,
            String slotLabel,
            ItemStack stack,
            ProfileTarget target,
            boolean forced,
            boolean showVisualChestButton
    )
    {
        StringBuilder details = new StringBuilder();
        details.append("\u00A7eSlot: \u00A7f").append(slotLabel).append('\n');
        details.append("\u00A7eItem: ").append(describeItemName(stack)).append('\n');
        details.append("\u00A77Material: \u00A7f").append(stack.getType().name()).append(" x").append(stack.getAmount()).append('\n');

        ItemMeta meta = stack.getItemMeta();
        if (meta != null)
        {
            if (meta.hasEnchants())
            {
                details.append("\n\u00A7bEnchantments:\n");
                for (Map.Entry<Enchantment, Integer> ench : meta.getEnchants().entrySet())
                {
                    details.append(" \u00A78* \u00A7f").append(ench.getKey().getKey().getKey())
                            .append(" ").append(ench.getValue()).append('\n');
                }
            }
            if (meta instanceof Damageable damageable && stack.getType().getMaxDurability() > 0)
            {
                int max = stack.getType().getMaxDurability();
                int rem = Math.max(0, max - damageable.getDamage());
                details.append("\u00A77Durability: \u00A7a").append(rem).append("\u00A77/").append(max).append('\n');
            }
            if (meta.isUnbreakable())
            {
                details.append("\u00A79Unbreakable\n");
            }
            List<Component> lore = meta.lore();
            if (lore != null && !lore.isEmpty())
            {
                details.append("\n\u00A77Lore:\n");
                for (Component line : lore)
                {
                    details.append(LegacyComponentSerializer.legacySection().serialize(line)).append('\n');
                }
            }
        }

        SimpleForm form = SimpleForm.builder()
                .title("\u00A76" + slotLabel)
                .content(details.toString())
                .button("\u00A7cBack to Equipment", FormImage.Type.PATH, "textures/blocks/barrier")
                .validResultHandler(resp -> Utils.runOnEntityThread(viewer, () ->
                {
                    if (viewer.isOnline())
                    {
                        openEquipmentForm(viewer, target, forced, showVisualChestButton);
                    }
                }))
                .build();
        sendForm(viewer, form);
    }

    /** Returns inventory size (>= 18, 9x2 pairs of label row + item row) for visual equipment strip. */
    public static int computeVisualEquipmentMenuSize(int gearCount)
    {
        int columnPairs = Math.max(1, (Math.max(1, gearCount) + 7) / 8);
        return Math.min(54, Math.max(18, columnPairs * 18));
    }

    private static ItemStack createStripLabelPane(Material paneMaterial, String displayName, @Nullable String loreLine)
    {
        ItemStack pane = new ItemStack(paneMaterial);
        ItemMeta meta = pane.getItemMeta();
        if (meta != null)
        {
            meta.displayName(Utils.guiComponent(displayName));
            if (loreLine != null && !loreLine.isEmpty())
            {
                meta.lore(List.of(Utils.guiComponent(loreLine)));
            }
            pane.setItemMeta(meta);
        }
        return pane;
    }

    private static void openVisualEquipmentStrip(Player viewer, ProfileTarget target, boolean forced)
    {
        List<GearSlot> gear = collectGearSlots(target);
        int size = computeVisualEquipmentMenuSize(gear.size());
        String rawTitle = ConfigValue.BEDROCK_EQUIPMENT_PREVIEW_TITLE != null
                ? ConfigValue.BEDROCK_EQUIPMENT_PREVIEW_TITLE
                : "&8{target}'s Equipment";
        Component title = Utils.component(Utils.tryParsePAPI(rawTitle, viewer, target));

        CanvasMenu strip = new CanvasMenu(size, title);

        int maxGearPerBand = 8;
        int gearIndex = 0;
        for (int bandStart = 0; bandStart + 17 < size && gearIndex < gear.size(); bandStart += 18)
        {
            int itemRowStart = bandStart + 9;
            for (int col = 0; col < maxGearPerBand && gearIndex < gear.size(); col++)
            {
                GearSlot entry = gear.get(gearIndex++);
                boolean empty = entry.stack() == null || entry.stack().getType() == Material.AIR;
                String belowNote = empty
                        ? "&7Item below: &cEmpty"
                        : "&7Item below: " + describeItemName(entry.stack());
                strip.setItem(bandStart + col, createStripLabelPane(
                        Material.RED_STAINED_GLASS_PANE,
                        "&e&l" + entry.label(),
                        belowNote
                ));
                if (!empty)
                {
                    strip.setItem(itemRowStart + col, entry.stack().clone());
                }
            }
            for (int col = 0; col < maxGearPerBand; col++)
            {
                if (strip.getInventory().getItem(bandStart + col) == null)
                {
                    strip.setItem(bandStart + col, createStripLabelPane(Material.BLACK_STAINED_GLASS_PANE, "&f", null));
                }
            }
        }

        int backLabelSlot = size - 10;
        strip.setItem(backLabelSlot, createStripLabelPane(
                Material.RED_STAINED_GLASS_PANE,
                "&c&lBack",
                "&7Click below to return to Bedrock Form"
        ));

        ItemStack backButton = createStripLabelPane(
                Material.BARRIER,
                "&c&lBack to Bedrock Form",
                "&7Click to return to your profile menu"
        );
        strip.setItem(size - 1, backButton, event ->
        {
            viewer.closeInventory();
            Utils.runOnEntityThread(viewer, () ->
            {
                if (viewer.isOnline())
                {
                    openEquipmentForm(viewer, target, forced, true);
                }
            });
        });
        strip.open(viewer);
    }

    private static void openReportForm(Player viewer, ProfileTarget target)
    {
        List<String> displayCategories = REPORT_CATEGORIES.stream()
                .map(c -> c.replace('_', ' '))
                .toList();
        CustomForm form = CustomForm.builder()
                .title("\u00A7c\u00A7lReport " + target.getName())
                .dropdown("\u00A7eReport Category", displayCategories)
                .input("\u00A7eReason / Details", "Describe what happened...")
                .validResultHandler(response -> Utils.runOnEntityThread(viewer, () ->
                {
                    if (!viewer.isOnline())
                    {
                        return;
                    }
                    int catIdx = response.asDropdown();
                    String category = (catIdx >= 0 && catIdx < REPORT_CATEGORIES.size())
                            ? REPORT_CATEGORIES.get(catIdx)
                            : "Other";
                    String reason = response.asInput();
                    if (reason == null || reason.isBlank())
                    {
                        viewer.sendMessage(Utils.component(ConfigValue.PREFIX + " &cPlease provide a report reason."));
                        return;
                    }
                    String command = "bmcplayerprofile reportwebhook " + viewer.getName() + " " + target.getName()
                            + " " + category + " " + reason.trim();
                    Utils.runOnGlobalThread(() -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command));
                    viewer.sendMessage(Utils.component(ConfigValue.PREFIX + " &aYour report against &e" + target.getName() + " &ahas been submitted."));
                }))
                .build();
        sendForm(viewer, form);
    }

    private static void openPayForm(Player viewer, ProfileTarget target)
    {
        CustomForm form = CustomForm.builder()
                .title("\u00A76\u00A7lPay " + target.getName())
                .input("\u00A7eAmount to send", "e.g. 1000")
                .validResultHandler(response -> Utils.runOnEntityThread(viewer, () ->
                {
                    if (!viewer.isOnline())
                    {
                        return;
                    }
                    String amount = response.asInput();
                    if (amount == null || amount.isBlank())
                    {
                        return;
                    }
                    viewer.performCommand("pay " + target.getName() + " " + amount.trim());
                }))
                .build();
        sendForm(viewer, form);
    }

    private static void openTpaForm(Player viewer, ProfileTarget target)
    {
        ModalForm form = ModalForm.builder()
                .title("\u00A7a\u00A7lTPA Request")
                .content("\u00A77Select teleport request type for \u00A7e" + target.getName() + "\u00A77:")
                .button1("\u00A7a/tpa " + target.getName())
                .button2("\u00A7d/tpahere " + target.getName())
                .validResultHandler(resp -> Utils.runOnEntityThread(viewer, () ->
                {
                    if (!viewer.isOnline())
                    {
                        return;
                    }
                    String cmd = resp.clickedFirst() ? "tpa " + target.getName() : "tpahere " + target.getName();
                    viewer.performCommand(cmd);
                }))
                .build();
        sendForm(viewer, form);
    }

    private static void openIgnoreForm(Player viewer, ProfileTarget target)
    {
        ModalForm form = ModalForm.builder()
                .title("\u00A7c\u00A7lIgnore " + target.getName())
                .content("\u00A77Block chat messages, whispers, and requests from \u00A7e" + target.getName() + "\u00A77?")
                .button1("\u00A7cToggle Ignore (/ignore)")
                .button2("\u00A77Cancel")
                .validResultHandler(resp -> Utils.runOnEntityThread(viewer, () ->
                {
                    if (viewer.isOnline() && resp.clickedFirst())
                    {
                        viewer.performCommand("ignore " + target.getName());
                    }
                }))
                .build();
        sendForm(viewer, form);
    }

    private static List<BedrockMenu.BedrockButton> filterVisibleButtons(
            List<BedrockMenu.BedrockButton> buttons,
            Player viewer,
            ProfileTarget target
    )
    {
        boolean isOwner = viewer.getUniqueId().equals(target.getUniqueId());
        List<BedrockMenu.BedrockButton> result = new ArrayList<>();
        for (BedrockMenu.BedrockButton button : buttons)
        {
            if (button.onlyOwner() && !isOwner) continue;
            if (button.onlyVisitor() && isOwner) continue;
            if (button.usePermission() && !viewer.hasPermission(button.permission())) continue;
            result.add(button);
        }
        return result;
    }

    private static List<String> resolveButtonActions(
            BedrockMenu.BedrockButton button,
            Player viewer,
            ProfileTarget target
    )
    {
        BedrockMenu.ConditionSpec cond = button.condition();
        if (cond == null)
        {
            return button.actions();
        }
        boolean passed = true;
        if (cond.permission() != null && !cond.permission().isBlank() && !viewer.hasPermission(cond.permission()))
        {
            passed = false;
        }
        if (passed && cond.zmenuRequired() != null && DependencyManager.ZMENU != cond.zmenuRequired())
        {
            passed = false;
        }
        if (passed && cond.targetLockedRequired() != null && target.isProfileLocked() != cond.targetLockedRequired())
        {
            passed = false;
        }
        List<String> chosen = passed ? cond.successActions() : cond.denyActions();
        return chosen.isEmpty() ? button.actions() : chosen;
    }

    private static boolean isEquipmentType(String upperType)
    {
        return switch (upperType)
        {
            case "HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS", "MAIN_HAND", "MAINHAND", "MAIN", "HAND",
                    "OFF_HAND", "OFFHAND", "OFF" -> true;
            default -> upperType.startsWith("SLOT;") || upperType.startsWith("SLOTS;");
        };
    }

    private static String describeItemName(ItemStack stack)
    {
        ItemMeta meta = stack.getItemMeta();
        if (meta != null && meta.hasDisplayName() && meta.displayName() != null)
        {
            return BedrockMenu.toBedrockText(LegacyComponentSerializer.legacySection().serialize(meta.displayName()));
        }
        return "\u00A7f" + stack.getType().name().toLowerCase(Locale.ROOT).replace('_', ' ');
    }

    private static String formatText(String raw, Player viewer, ProfileTarget target, Map<String, String> extraTokens)
    {
        return BedrockMenu.toBedrockText(formatTextPlain(raw, viewer, target, extraTokens));
    }

    private static String formatTextPlain(String raw, Player viewer, ProfileTarget target)
    {
        return formatTextPlain(raw, viewer, target, Collections.emptyMap());
    }

    private static String formatTextPlain(String raw, Player viewer, ProfileTarget target, Map<String, String> extraTokens)
    {
        if (raw == null || raw.isEmpty())
        {
            return "";
        }
        String text = Utils.tryParsePAPI(raw, viewer, target);
        for (Map.Entry<String, String> entry : extraTokens.entrySet())
        {
            text = text.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        return text;
    }

    @Nullable
    private static FormImage resolveImage(BedrockMenu.IconType type, String path)
    {
        if (type == BedrockMenu.IconType.NONE || path == null || path.isBlank())
        {
            return null;
        }
        return FormImage.of(
                type == BedrockMenu.IconType.URL ? FormImage.Type.URL : FormImage.Type.PATH,
                path.trim()
        );
    }

    private static void sendForm(Player viewer, Form form)
    {
        try
        {
            FloodgateApi.getInstance().sendForm(viewer.getUniqueId(), form);
        }
        catch (Throwable ignored)
        {
        }
    }
}

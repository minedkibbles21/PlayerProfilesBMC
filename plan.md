# CanvasMC v2.2.0 Plan — CanvasMC/Folia + Velocity Only, Native Bedrock Forms & zMenu Soft-Dependency

Target runtime platforms: **CanvasMC / Folia (`canvas/`, Java 25, `26.3.build.1047-stable`, output `target/BMCPlayerProfiles-Canvas-2.2.0.jar`)** and **Velocity (`velocity/`, output `target/BMCPlayerProfiles-Velocity.jar`)**.  
Related plan: [website-plan.md](file:///c:/Users/prach/Desktop/bmc%20dev/playerProfilesBMC/PlayerProfilesBMC/website-plan.md) (Visual Web Studio for multi-menu, main GUI, custom art, & Bedrock Form editing).

---

## 0. Repository Cleanup — Maintain Only Folia/CanvasMC & Velocity
Remove all non-Folia/CanvasMC and non-Velocity modules so only CanvasMC/Folia and Velocity are maintained:
- **Remove:**
  - `core/` (legacy Paper/Spigot/MDLib module)
  - `bungee/` (BungeeCord proxy module)
  - `dist/` (previously packaged `core/` into `BMCPlayerProfiles.jar`; replace with direct `maven-antrun-plugin` or output configuration copying `BMCPlayerProfiles-Canvas-2.2.0.jar` and `BMCPlayerProfiles-Velocity.jar` into `target/`)
- **Keep (Required — DO NOT remove):**
  - `canvas/` (CanvasMC/Folia native server plugin)
  - `velocity/` (Velocity proxy companion plugin)
  - `proxy-common/` (shared `ProxyProtocol`, `SecretManager`, `ProxyStorageFinder` used by `canvas/` + `velocity/`)
  - `api/`, `worldguard-wrapper/`, `worldguard6/`, `worldguard7/` (WorldGuard region hooks used by `canvas/`)
  - `zmenu_inventories/` (local zMenu configuration templates)
  - `checks/` (Java behavior assertions targeting `canvas/`)
- **Update config/log text & docs:**
  - Update `README.md`, `ProxyBridge.java` log lines, and `canvas/src/main/resources/config.yml` comments so they refer only to **CanvasMC/Folia & Velocity** (removing BungeeCord mentions while preserving the existing proxy config keys `proxy.enabled`, `proxy.mode`, `proxy.secretFile`, etc.).

---

## 1. Version & Dependencies
- Bump `canvas/pom.xml` version from `2.1.0` -> **`2.2.0`** (`finalName`: `BMCPlayerProfiles-Canvas-2.2.0`).
- Add OpenCollab repository (`https://repo.opencollab.dev/main/`) and `org.geysermc.floodgate:api:2.2.5-SNAPSHOT` (`scope: provided`) to `canvas/pom.xml`.
- Keep `Floodgate` and `zMenu` strictly optional (`softdepend: [..., zMenu, floodgate]` in `canvas/src/main/resources/plugin.yml`) with runtime checks in `DependencyManager` so the plugin loads and works cleanly whether either plugin is installed or missing.

---

## 2. Java / Bedrock + zMenu Routing (`config.yml`)

Separate Java and Bedrock behavior explicitly with a clear `success` / `deny` (enabled / fallback) model:

```yaml
zmenu:
  # Master toggle for zMenu integration (ignored safely if zMenu plugin is not installed)
  enabled: false
  # Fallback behavior when zMenu is disabled, missing, or a condition fails (deny branch):
  # - true: fall back to native Canvas GUI (Java) / native Bedrock Forms (Bedrock)
  # - false: send deny message and stop
  fallbackOnDeny: true
  denyMessage: "{prefix} &cRequested menu is currently unavailable."

  java:
    enabled: true                  # true -> run Java zMenu command; false -> open native Canvas GUI (gui.yml)
    profileMenu: "profile"
    command: "zmenu open {menu} {player} false target:{target}"

  bedrock:
    enabled: false                 # true -> run Bedrock zMenu command directly; false -> open native Bedrock Form
    profileMenu: "profile_bedrock" # Bedrock-friendly zMenu menu name (if using zMenu for Bedrock too)
    command: "zmenu open {menu} {player} false target:{target}"
```

### Main Menu & Submenu Declaration (`gui.yml`, `gui_bedrock.yml`, `bedrock_menus/`)
- **Main Profile (`gui.yml` -> `gui_bedrock.yml`):**
  - Add optional key in `gui.yml`:
    ```yaml
    bedrock_menu: "gui_bedrock.yml"
    autoConvertIfMissing: true
    ```
  - **Resolution order for Bedrock viewers (when `zmenu.bedrock` is disabled/unavailable):**
    1. If `gui.yml` declares `bedrock_menu` (e.g. `gui_bedrock.yml`) and that file exists in `plugins/BMCPlayerProfiles/` or `plugins/BMCPlayerProfiles/bedrock_menus/`, open it as a native Bedrock Form.
    2. Otherwise (`autoConvertIfMissing: true`), automatically convert `gui.yml` into a structured native Bedrock `SimpleForm` (filtering out filler panes, showing player info in the header body, grouping armor/hands into an **Equipment** button, and handling dual left/right clicks cleanly).
- **Submenus (`custom-gui/*.yml` -> `bedrock_menus/<name>.yml`):**
  - Add new folder **`plugins/BMCPlayerProfiles/bedrock_menus/`** (bundled with starter examples, e.g. `punish-bedrock.yml`).
  - Any file in `custom-gui/*.yml` can declare:
    ```yaml
    bedrock_menu: "punish-bedrock.yml"
    ```
  - When a Bedrock player opens that submenu (via `[OPENGUIMENU]` or `/pp opengui`), it opens `bedrock_menus/punish-bedrock.yml` if present, or auto-converts the chest `CustomGUI` into a `SimpleForm` if no dedicated file is configured.

### Routing Decision Flow (Java vs. Bedrock + If/Else Success/Deny)

```text
Viewer opens Profile / Menu
  │
  ├── Viewer is Bedrock? (FloodgateHook.isBedrockPlayer)
  │     ├── IF zmenu.enabled && DependencyManager.ZMENU && zmenu.bedrock.enabled
  │     │     └── SUCCESS: Dispatch zmenu.bedrock.command (e.g. zmenu open <bedrockMenu> ...)
  │     └── ELSE (zMenu missing / bedrock zMenu disabled / DENY)
  │           ├── IF fallbackOnDeny == false -> send zmenu.denyMessage
  │           └── ELSE -> Open Native Bedrock Form:
  │                 ├── Submenu with bedrock_menu -> bedrock_menus/<file>
  │                 ├── Main profile with gui_bedrock.yml -> gui_bedrock.yml
  │                 └── Otherwise -> Auto-converted SimpleForm from GUI items
  │
  └── Viewer is Java
        ├── IF zmenu.enabled && DependencyManager.ZMENU && zmenu.java.enabled
        │     └── SUCCESS: Dispatch zmenu.java.command
        └── ELSE -> Open Native CanvasMenu (gui.yml / custom-gui/*.yml)
```

---

## 3. Bedrock Form Engine & Menu Features (`hooks/floodgate/` + `bedrock/`)

Uses Floodgate + bundled **Cumulus** (`SimpleForm`, `ModalForm`, `CustomForm`, `FormImage`) behind safe class-loading guards:

### Supported Form Types
1. **`SIMPLE` (Main Profile, Punish, Action Hubs):**
   - Rendered header text (`title` + multi-line `content` with `{target}`, `{player}`, `{target_status}`, PAPI placeholders, converted cleanly to Bedrock `§` formatting).
   - Optional player skin head avatar (`https://mc-heads.net/avatar/{target}/64.png` or `textures/...` icon path).
   - Buttons respect `onlyOwner`, `onlyVisitor`, `usePermission`, `permission`, `priority`.
2. **`MODAL` (Confirmations & Dual-Action Choice):**
   - Two-button prompt (`button1` / `button2` with separate `onButton1` / `onButton2` or `success` / `deny` action lists).
   - Used automatically whenever an auto-converted `gui.yml` item has distinct `leftClickCommands` and `rightClickCommands` (e.g., `/tpa {target}` vs `/tpahere {target}`).
3. **`CUSTOM` (Inputs, Dropdowns, Toggles, Sliders — No Chest Hack Needed):**
   - **Native Report Form:** Dropdown for categories (`Hacking`, `Claim_Griefing`, `Scamming`, `Use_of_Slurs`, `TP_Trapping`, `Glitch_Abuse`, `Other`) + Input box for reason -> runs `/bmcplayerprofile reportwebhook ...` directly on the viewer/global scheduler (works with zero zMenu dependency!).
   - **Native Pay Form:** Numeric input box (`amount`) -> validates positive input and runs `/pay {target} {input_amount}`.
   - **Custom `bedrock_menus/*.yml` `CUSTOM` forms:** Expose input responses via `{input_0}`, `{input_<id>}` placeholders inside `submitActions`.
4. **Hybrid Bedrock Equipment & Custom Items Viewer (`SimpleForm` + Compact Visual Chest Strip):**
   - Because BendersMC uses **custom items** (`customModelData` / `itemModel` / Geyser resource-pack mappings) that Cumulus Form static icons cannot display natively, equipment uses a two-part viewer configurable in `config.yml`:
     ```yaml
     bedrockForms:
       enabled: true
       equipment:
         mode: "HYBRID"            # FORM_ONLY | VISUAL_CHEST | HYBRID (Form list + Visual Chest button)
         visualPreviewTitle: "&8{target}'s Equipment"
         includeExtraSlotItems: true # Also include any SLOT;<n> items from gui.yml in the visual strip
     ```
   - **Step 1 — Equipment `SimpleForm`:** Lists **Helmet, Chestplate, Leggings, Boots, Main Hand, Off Hand** (plus any extra `SLOT;<n>` equipment items) as clean readable buttons (`Item Name + summary`), plus a top **"Visual Item Preview (Custom Textures)"** button. Tapping an individual item opens an **Item Details `SimpleForm`** showing full custom display name, enchantments, lore lines, durability, and `itemModel`/`CustomModelData`.
   - **Step 2 — Compact Visual Chest Strip (`CanvasMenu`, auto-sized 9/18 slots):** Opens a minimal read-only chest row containing **only** the target's actual `ItemStack`s (`[Helmet, Chestplate, Leggings, Boots, (spacer/Back), Main Hand, Off Hand]`, plus configured `SLOT;<n>` items) with no cluttered glass panes — so **Geyser renders the real custom item textures, models, enchant glints, and Bedrock hover tooltips** cleanly, with a "Back to Bedrock Form" barrier/arrow item on close or click.

### Platform-Aware Actions & `success` / `deny` Handling in `ClickManager`
Extend action parsing in `ClickManager` so configs stay unified across Java & Bedrock and tolerate `zMenu` being absent:
- `[ZMENU] <menu>` / `[ZM] <menu>`:
  - If `DependencyManager.ZMENU` is `true` (**Success**): dispatches `zmenu open ...` cleanly on GlobalRegionScheduler.
  - If `DependencyManager.ZMENU` is `false` (**Deny**): executes fallback instead of failing silently (or sends `denyMessage` if configured).
- `[BEDROCKMENU] <file.yml>`: Opens `bedrock_menus/<file.yml>` (if Bedrock) or falls back cleanly.
- `[BEDROCKFORM] equipment | report | pay | tpa | ignore`: Opens built-in native Cumulus Forms for that feature directly.
- `[JAVA] ...` / `[BEDROCK] ...` prefixes and optional `success` / `deny` action blocks inside `bedrock_menus/*.yml` buttons (evaluating permissions, lock state, or zMenu availability).
- Clean Bedrock text sanitization: converts `&#RRGGBB` / `{#RRGGBB}` / MiniMessage tags into Bedrock-compatible `§` color codes (`§0-§f`, `§l`, `§o`, `§r`, mapping hex colors to nearest standard Bedrock formatting code) so titles and buttons never show raw `<#FF1744>` or `&#FFD700` strings on Bedrock clients.

---

## 4. CanvasMC Thread Safety Guarantees
- Floodgate/Cumulus form callbacks run on Floodgate/Netty worker threads, **not** on a Canvas region tick thread.
- Every form submission/click callback will immediately hop onto:
  - `Utils.runOnEntityThread(viewer, ...)` before checking permissions, opening another form/inventory, sending messages, playing sounds, or dispatching player commands (`player.performCommand(...)`).
  - `Utils.runOnGlobalThread(...)` before dispatching `[CONSOLE]` or `zmenu open` commands.
- Cross-region targets continue using `ProfileTarget.CapturedTargetState` captured on the target's owning region thread before opening the form for the Bedrock viewer.

---

## 5. Planned File Changes (`canvas/` only)

### New Files
- `canvas/src/main/resources/gui_bedrock.yml` — Default Bedrock main profile form layout.
- `canvas/src/main/resources/bedrock_menus/punish-bedrock.yml` — Bedrock counterpart for `custom-gui/punish-gui.yml`.
- `canvas/src/main/java/com/muhammaddaffa/playerprofiles/bedrock/BedrockMenu.java` — YAML model for `gui_bedrock.yml` & `bedrock_menus/*.yml` (`SIMPLE`, `MODAL`, `CUSTOM` forms, buttons, icons, elements, `success`/`deny` branches).
- `canvas/src/main/java/com/muhammaddaffa/playerprofiles/bedrock/BedrockMenuManager.java` — Loads/reloads `gui_bedrock.yml` and `plugins/BMCPlayerProfiles/bedrock_menus/*.yml`.
- `canvas/src/main/java/com/muhammaddaffa/playerprofiles/bedrock/BedrockFormRenderer.java` — Builds and sends Floodgate Cumulus forms (configured forms, auto-converted GUIs, Equipment viewer, Report form, Pay form, Dual-action chooser) with Canvas entity-thread safety and Bedrock text formatting.

### Updated Files
- `canvas/pom.xml` & `dist/pom.xml` — Bump Canvas artifact version to `2.2.0` (`BMCPlayerProfiles-Canvas-2.2.0.jar`) and add `org.geysermc.floodgate:api:2.2.5-SNAPSHOT` (`provided`).
- `canvas/src/main/java/com/muhammaddaffa/playerprofiles/manager/DependencyManager.java` — Detect `ZMENU` and `FLOODGATE` at startup/reload.
- `canvas/src/main/java/com/muhammaddaffa/playerprofiles/hooks/floodgate/FloodgateHook.java` — Add `sendForm(UUID, Object form)` / native Floodgate Form bridge safely guarded against missing Floodgate plugin.
- `canvas/src/main/java/com/muhammaddaffa/playerprofiles/ConfigValue.java` & `canvas/src/main/resources/config.yml` — Add `zmenu.java` / `zmenu.bedrock` / `fallbackOnDeny` + `bedrockForms` settings while remaining backward-compatible with old `config.yml` files.
- `canvas/src/main/resources/gui.yml` & `canvas/src/main/resources/custom-gui/punish-gui.yml` — Add `bedrock_menu` declaration examples.
- `canvas/src/main/java/com/muhammaddaffa/playerprofiles/inventory/InventoryManager.java` — Apply the Java/Bedrock + zMenu `if/else` (`success`/`deny`) routing flow cleanly.
- `canvas/src/main/java/com/muhammaddaffa/playerprofiles/manager/customgui/CustomGUI.java` & `CustomGUIManager.java` — Read optional `bedrock_menu` field from `custom-gui/*.yml`.
- `canvas/src/main/java/com/muhammaddaffa/playerprofiles/utils/ClickManager.java` — Soft-depend `zMenu` checks (`success`/`deny` fallback) + `[BEDROCKMENU]`, `[BEDROCKFORM]`, `[JAVA]`, `[BEDROCK]`.
- `canvas/src/main/java/com/muhammaddaffa/playerprofiles/PlayerProfiles.java` — Initialize/reload `BedrockMenuManager` and `gui_bedrock.yml` / `bedrock_menus/`.
- `checks/BehaviorChecks.java` — Add unit checks for Java vs Bedrock routing, zMenu soft-dependency fallback (`success`/`deny`), Bedrock text color normalization, and `bedrock_menu` parsing.

---

## 6. Verification Plan
1. `mvn clean package` across all modules (producing `target/BMCPlayerProfiles-Canvas-2.2.0.jar`).
2. Run `checks/BehaviorChecks.java` (`-ea`) verifying:
   - `zmenu.java` vs `zmenu.bedrock` routing decisions and `success`/`deny` fallback when `zMenu` is absent.
   - `bedrock_menu` parsing on `custom-gui` & `gui_bedrock.yml` loading.
   - Auto-conversion & dual-action splitting for Bedrock.
   - Zero crashes if Floodgate or zMenu is absent.
3. Wait for explicit user approval before committing.

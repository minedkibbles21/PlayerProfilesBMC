# CanvasMC v2.2.0 Master Plan — Split Into Lightweight Parts

Target runtime platforms: **CanvasMC / Folia (`canvas/`, Java 25, `26.3.build.1047-stable`, output `target/BMCPlayerProfiles-Canvas-2.2.0.jar`)** and **Velocity (`velocity/`, output `target/BMCPlayerProfiles-Velocity.jar`)**.  
Website plan: [website-plan.md](file:///c:/Users/prach/Desktop/bmc%20dev/playerProfilesBMC/PlayerProfilesBMC/website-plan.md).

Each part below is small, self-contained, and verified with `mvn clean package` + `checks/BehaviorChecks.java` before moving to the next. Nothing is committed until you explicitly ask.

---

## Quick Roadmap Overview

| Part | Goal | Artifact / Outcome | Verify Gate |
| :--- | :--- | :--- | :--- |
| **Part 1** | Cleanup (`CanvasMC + Velocity` only) & `2.2.0` bump | Drop `core/`, `bungee/`, `dist/`; add `ZMENU`/`FLOODGATE` flags | `mvn clean package` + `BehaviorChecks` |
| **Part 2** | `zMenu` soft-depend + Java/Bedrock `if/else` routing | `zmenu.java` / `zmenu.bedrock` (`success`/`deny`), `[JAVA]`/`[BEDROCK]` tags | `mvn clean package` + routing checks |
| **Part 3** | Dedicated `webhooks/*.yml` Discord system | `WebhookManager`, `DiscordWebhookService`, `[WEBHOOK] <name>` | `mvn clean package` + webhook JSON checks |
| **Part 4** | Native Bedrock Cumulus Forms + `bedrock_menus/` + Hybrid Equipment | `gui_bedrock.yml`, `bedrock_menus/*.yml`, `bedrock_menu:`, Hybrid custom-item strip | `mvn clean package` + form/auto-convert checks |
| **Part 5** | Visual Multi-Menu & GUI Studio Website (**Hallmark v2.0.0**) | Browser SPA per [website-plan.md](file:///c:/Users/prach/Desktop/bmc%20dev/playerProfilesBMC/PlayerProfilesBMC/website-plan.md) (5A–5D) | Web build + `sloplint --render` |

---

## Part 1 — Repository Cleanup (CanvasMC/Folia + Velocity Only) & `2.2.0` Setup
**Goal:** Remove legacy non-Folia/CanvasMC and non-Velocity modules safely, bump `canvas/` to `2.2.0`, and keep all shared dependencies intact.

- **Delete (Only Legacy Modules):**
  - `core/` (legacy Paper/Spigot/MDLib module)
  - `bungee/` (BungeeCord proxy module)
  - `dist/` (replaced by copying `BMCPlayerProfiles-Canvas-2.2.0.jar` and `BMCPlayerProfiles-Velocity.jar` into `target/` via root `pom.xml`)
- **Keep Protected (DO NOT remove):**
  - `canvas/`, `velocity/`, `proxy-common/`, `api/`, `worldguard-wrapper/`, `worldguard6/`, `worldguard7/`, `zmenu_inventories/`, `checks/`
- **Edits:**
  - `pom.xml` — Remove `core`, `bungee`, `dist` modules; copy `canvas` & `velocity` JARs to `target/`.
  - `canvas/pom.xml` — Bump version `2.1.0` -> `2.2.0` (`BMCPlayerProfiles-Canvas-2.2.0`).
  - `canvas/src/main/java/com/muhammaddaffa/playerprofiles/manager/DependencyManager.java` — Detect `ZMENU` (`pm.isPluginEnabled("zMenu")`) and `FLOODGATE` (`pm.isPluginEnabled("floodgate")`).
  - Clean BungeeCord mentions in `ProxyBridge.java`, `canvas/src/main/resources/config.yml` comments, and `README.md` (preserving all `proxy.*` keys).
  - Point `checks/BehaviorChecks.java` exclusively at `canvas/`.
- **Stop & Verify:** Run `mvn clean package` + `BehaviorChecks.java`.

---

## Part 2 — `zMenu` Soft-Dependency & Java / Bedrock Routing Separator
**Goal:** Make `zMenu` 100% optional (`softdepend`) with explicit `if/else` (`success`/`deny`) Java vs. Bedrock routing and direct Bedrock `zMenu` command support.

- **Config Schema (`canvas/src/main/resources/config.yml` & `ConfigValue.java`):**
  ```yaml
  zmenu:
    enabled: false
    fallbackOnDeny: true
    denyMessage: "{prefix} &cRequested menu is currently unavailable."
    java:
      enabled: true                  # true -> Java zMenu command; false -> native CanvasMenu
      profileMenu: "profile"
      command: "zmenu open {menu} {player} false target:{target}"
    bedrock:
      enabled: false                 # true -> Bedrock zMenu command; false -> native Bedrock Form
      profileMenu: "profile_bedrock"
      command: "zmenu open {menu} {player} false target:{target}"
  ```
- **Routing Decision Flow (`InventoryManager.java`):**
  ```text
  Viewer opens Profile / Menu
    ├── IF Bedrock (FloodgateHook.isBedrockPlayer)
    │     ├── IF zmenu.enabled && DependencyManager.ZMENU && zmenu.bedrock.enabled
    │     │     └── SUCCESS: Dispatch zmenu.bedrock.command on GlobalRegionScheduler
    │     └── ELSE (DENY / zMenu missing / bedrock zMenu disabled)
    │           ├── IF !fallbackOnDeny -> send zmenu.denyMessage
    │           └── ELSE -> Open Native Bedrock Form (Part 4) / fallback
    └── ELSE (Java)
          ├── IF zmenu.enabled && DependencyManager.ZMENU && zmenu.java.enabled
          │     └── SUCCESS: Dispatch zmenu.java.command on GlobalRegionScheduler
          └── ELSE -> Open Native CanvasMenu (gui.yml / custom-gui/*.yml)
  ```
- **Action Routing (`ClickManager.java`):**
  - `[ZMENU] <menu>` / `[ZM] <menu>` checks `DependencyManager.ZMENU`: **Success** runs `zmenu open ...`; **Deny** falls back gracefully (Bedrock native forms or configurable message, never `"Unknown command"`).
  - Support `[JAVA] ...` and `[BEDROCK] ...` action prefixes cleanly.
- **Stop & Verify:** Run `mvn clean package` + routing & fallback checks in `BehaviorChecks.java`.

---

## Part 3 — Dedicated Discord Webhook System (`webhooks/*.yml`)
**Goal:** Give Discord webhooks their own folder (`plugins/BMCPlayerProfiles/webhooks/`) with unlimited independent `.yml` configs usable across menus, Bedrock forms, and reports.

- **New Directory & Starter Files:**
  - `plugins/BMCPlayerProfiles/webhooks/` (`webhooks/reports.yml`, `webhooks/punishments.yml`)
  - `reports.yml` falls back to legacy `reports.webhookUrl` in `config.yml` if `url` is blank.
- **Per-File Format (`webhooks/<name>.yml`):**
  - Fields: `enabled`, `url`, `username`, `avatarUrl`, `content` (optional text / role ping `<@&ID>`), and `embeds` list (`title`, `description`, `color`, `thumbnailUrl`, `imageUrl`, `footer`, `timestamp`, `fields: [{name, value, inline}]`).
- **New Classes:**
  - `webhook/WebhookConfig.java` & `webhook/WebhookManager.java` (load/reload `webhooks/*.yml` on `/bmcplayerprofilereload`).
  - `webhook/DiscordWebhookService.java` (thread-safe snapshot/PAPI placeholder resolution on region thread + async `HttpClient.sendAsync` JSON dispatch with URL masking in logs).
- **Wiring:**
  - Refactor `ReportWebhookCommand` to use `WebhookManager` / `DiscordWebhookService`.
  - Add `[WEBHOOK] <name>` (and `[WEBHOOK] <name> <reason/args>`) in `ClickManager`.
  - Optional lock-audit webhook key in `config.yml` (`webhooks.profileLockWebhook`).
- **Stop & Verify:** Run `mvn clean package` + webhook YAML parsing & JSON escaping assertions in `BehaviorChecks.java`.

---

## Part 4 — Native Bedrock Forms (`bedrock_menus/` + `gui_bedrock.yml` + Hybrid Equipment)
**Goal:** Replace cramped Java chest GUIs for Bedrock players with native Floodgate **Cumulus Forms** (`SimpleForm`, `ModalForm`, `CustomForm`) while keeping **custom items visible** via Hybrid Equipment Preview.

- **Build & Bridge:**
  - Add OpenCollab repo (`https://repo.opencollab.dev/main/`) + `org.geysermc.floodgate:api:2.2.5-SNAPSHOT` (`scope: provided`) to `canvas/pom.xml`.
  - Add safe lazy/guarded `FloodgateHook.sendForm(UUID, Object)` so plugin still starts if Floodgate is absent.
- **Folder & Menu Counterparts:**
  - `plugins/BMCPlayerProfiles/bedrock_menus/` (bundled `bedrock_menus/punish-bedrock.yml`).
  - `plugins/BMCPlayerProfiles/gui_bedrock.yml` (default Bedrock main profile form).
  - Add optional `bedrock_menu: <file.yml>` support to `gui.yml` and `custom-gui/*.yml` (`CustomGUI` / `CustomGUIManager`): opens dedicated Bedrock counterpart if present, otherwise **auto-converts** `gui.yml` / `CustomGUI` into a clean `SimpleForm` (filtering filler glass, placing target stats in header, splitting distinct left/right clicks into a `ModalForm` chooser).
- **Form Engine (`bedrock/BedrockMenu.java`, `BedrockMenuManager.java`, `BedrockFormRenderer.java`):**
  - `SIMPLE`, `MODAL`, and `CUSTOM` forms (dropdowns, text inputs, toggles, sliders with `{input_<id>}` placeholders).
  - Built-in `[BEDROCKMENU] <file.yml>` and `[BEDROCKFORM] equipment | report | pay | tpa | ignore`:
    - **Native Report `CustomForm`:** Category dropdown + reason input -> triggers `webhooks/reports.yml` + staff alerts directly (zero zMenu needed).
    - **Native Pay `CustomForm`:** Amount input -> runs `/pay {target} <amount>`.
  - **Hybrid Equipment & Custom Items Viewer (`bedrockForms.equipment.mode: HYBRID`):**
    1. **Equipment `SimpleForm`:** Lists Helmet, Chestplate, Leggings, Boots, Main Hand, Off Hand (+ extra `SLOT;<n>` items) with 1-tap **Item Details `SimpleForm`** (name, enchants, lore, durability, `CustomModelData`/`itemModel`).
    2. **Top "Visual Item Preview (Custom Textures)" Button:** Opens a minimal 9/18-slot read-only `CanvasMenu` containing **only** the player's actual `ItemStack` gear (no filler panes) so Geyser renders real **custom item models/textures, enchant glint, and hover tooltips**, with a **Back** action to return to the Bedrock Form.
  - Bedrock text formatting: converts `&#RRGGBB`, `{#RRGGBB}`, and MiniMessage tags to Bedrock `§` codes cleanly.
  - **CanvasMC Thread Safety:** Every Floodgate callback immediately hops via `Utils.runOnEntityThread(viewer, ...)` or `Utils.runOnGlobalThread(...)` before touching players, inventories, or commands; cross-region targets use `CapturedTargetState`.
- **Stop & Verify:** Run `mvn clean package` + `BehaviorChecks.java` covering `bedrock_menu:` parsing, auto-conversion, dual-click split, color normalization, and safe execution without Floodgate installed.

---

## Part 5 — Visual Multi-Menu & GUI Studio Website (Built with Hallmark)
Tracked in full detail in [website-plan.md](file:///c:/Users/prach/Desktop/bmc%20dev/playerProfilesBMC/PlayerProfilesBMC/website-plan.md), built using the **Hallmark (`v2.0.0`)** design skill (`tokens.css`, `theme.mjs deal`, `sloplint.mjs --render`) in 4 sub-steps (`5A`–`5D`):
- **5A:** Hallmark app shell + multi-menu workspace (`gui.yml`, `custom-gui/*.yml`, `bedrock_menus/*.yml`, `webhooks/*.yml`) + 9x1–9x6 slot grid + YAML/ZIP import-export.
- **5B:** Java <-> Bedrock Form Studio + 1-click Auto-Converter + Hybrid Equipment preview.
- **5C:** Discord Webhook & Embed visual builder + MiniMessage/Hex/Sound/Placeholder toolbox.
- **5D:** Pixel Menu Painter + Custom GUI Art Visualizer (`height`/`ascent`/`title-shift` + Bedrock background flags) + Escape/Overlay Aligner.

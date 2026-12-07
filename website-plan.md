# BMCPlayerProfiles Visual Menu & GUI Studio — Website Plan

A browser-based visual development studio tailored specifically for **BMCPlayerProfiles (CanvasMC + Bedrock Forms + zMenu)** — combining the multi-menu grid editor & toolbox workflow of `minecraft-inventory-builder.com`, pixel/layer GUI drawing from `pixel-inventory-builder`, and exact texture/glyph/Bedrock alignment from Nexo's `gui-visualizer` & `escape-menu`.

---

## 1. Core Concept & Workspace Architecture

### Multi-Menu Project Workspace (Not Single-File Only)
- **Project Explorer Sidebar:** Manage an entire `plugins/BMCPlayerProfiles/` folder in one workspace:
  - **Main Menu:** `gui.yml` (Java Chest GUI) + paired `gui_bedrock.yml` (Bedrock Form)
  - **Submenus:** `custom-gui/*.yml` (e.g. `punish-gui.yml`) + paired `bedrock_menus/*.yml` (`bedrock_menu:` auto-linked)
  - **Webhooks:** `webhooks/*.yml` (`reports.yml`, `punishments.yml`, and custom webhook files)
  - **Config & Creators:** `gui-creator.yml`, `config.yml` (`zmenu.java` / `zmenu.bedrock` routing + `bedrockForms` settings)
- **Visual Node / Navigation Map:** Click a button's `[OPENGUIMENU]` / `[BEDROCKMENU]` / `[ZMENU]` action to see or jump directly to the target menu in a split graph view, catching broken links or missing files before uploading to the server.
- **Zero-Login Local Storage + Optional Sync:**
  - Works 100% offline/client-side in the browser (Import/Export individual `.yml` or full `.zip` matching `plugins/BMCPlayerProfiles/`).
  - Optional future **Live Server Sync** via lightweight local/token WebSocket or HTTP endpoint inside the CanvasMC plugin (`/pp websync` or `config.yml` `webSync`), allowing instant menu push without FTP or restarts.

---

## 2. Five Integrated Visual Modes (Inspired by Your 4 References)

### Mode A: Inventory & Submenu Grid Builder *(ref: `minecraft-inventory-builder.com`)*
- **Interactive 9x1 to 9x6 Slot Grid:**
  - Drag-and-drop items across slots, multi-select slots (`slots: [10, 11, 12]`), toggle `fillItems` preview (`BLACK_STAINED_GLASS_PANE`, `customModelData`, `itemModel`).
  - Toggle **Viewer Perspective Preview**: **Owner View** (`onlyOwner`) vs **Visitor View** (`onlyVisitor`) vs **Admin/Permission Mock** (`usePermission: true`) so you immediately see what each player role sees.
- **BMCPlayerProfiles Item Inspector Panel:**
  - `type`: `DUMMY`, `HELMET`, `CHESTPLATE`, `LEGGINGS`, `BOOTS`, `MAIN_HAND`, `OFF_HAND`, `SLOT;<n>`, `HEAD;<who>`
  - `material`: Searchable 1.21+ / 26.3 Minecraft item picker (plus custom `itemModel` / `customModelData` preview support via uploaded resource pack `.zip`!)
  - Flags & Sorting: `amount`, `glowing` (enchant glint animation), `hideAttributes`, `priority`
  - **Action Builder (`leftClickCommands` & `rightClickCommands`):** Visual blocks instead of raw string typing for `[CONSOLE]`, `[PLAYER]`, `[MESSAGE]`, `[MESSAGEPLAYER]`, `[MESSAGETARGET]`, `[OPENGUIMENU]`, `[ZMENU]`/`[ZM]`, `[BEDROCKMENU]`, `[BEDROCKFORM]`, `[WEBHOOK]`, `[SOUND]`, `[CLOSE]`, plus `[JAVA]`/`[BEDROCK]` & `success`/`deny` branches.
- **Live Placeholder & Text Sandbox:**
  - Mock values panel (`{player}`, `{target}`, `%essentials_nickname%`, `%luckperms_prefix%`, `%levelrewards_level%`, `{target_health}`, `{target_status}`) so Minecraft hover tooltips render **live** over every slot in the grid using Minecraft pixel font!

### Mode B: Split Java <-> Bedrock Form Studio *(for `gui_bedrock.yml` & `bedrock_menus/*.yml`)*
- **Side-by-Side Live Preview:** View the Java 54-slot chest GUI on the left and the exact **Bedrock Cumulus Form** look on the right (Dark/Bedrock UI frame: `SIMPLE`, `MODAL`, or `CUSTOM`).
- **1-Click "Auto-Convert from Java Menu" Button:** Runs the exact same conversion logic as the plugin (strips filler glass, turns head/stat lore into form header text, groups equipment into Hybrid Equipment Viewer, and turns left+right clicks into clear choice buttons) so you can start from an auto-generated Bedrock Form and polish it visually!
- **Bedrock Element Builder:**
  - `SIMPLE`: Add/reorder buttons, pick icon (`https://mc-heads.net/avatar/{target}/64.png`, Bedrock `textures/items/...`, or custom uploaded icon preview), configure `success`/`deny` action branches.
  - `MODAL`: Configure `button1` / `button2` labels & actions.
  - `CUSTOM`: Drag-and-drop `dropdown`, `input`, `toggle`, and `slider` components and test `{input_<id>}` variable substitution live.
- **Hybrid Equipment Preview Simulator:** Preview both the Bedrock Equipment `SimpleForm` and the 9-slot **Compact Visual Chest Strip** (showing custom item models/textures).

### Mode C: Pixel Menu Painter & Texture Layer Editor *(ref: `pixel-inventory-builder`)*
- Browser pixel-canvas editor sized for Minecraft container overlays (e.g., 256x256 texture sheet / 176px+ custom menu panels):
  - Layer stack (background panel, slot frames, badges/icons, text banners), pencil/fill/eraser/eyedropper, grid snap (`18x18px` slot grid overlay so drawn slots match Minecraft's exact slot spacing).
  - Export ready-to-use PNG textures + resource-pack `font/default.json` glyph definitions.

### Mode D: Custom GUI Art Visualizer & Alignment Tool *(ref: `nexomc.com/tools/gui-visualizer`)*
- Upload custom GUI PNG textures (or pick one created in Mode C) and align them over a live 9x1..9x6 Minecraft container mockup:
  - Drag to move, Alt/Right-drag to scale, arrow-key nudge (`1px`, `0.5px` Alt, `8px` Shift), opacity sliders for GUI vs Art, snap-to-pixel toggle.
  - Live outputs on screen:
    - **Java Glyph Config:** `height`, `ascent`, `title-shift` (plus ready-to-copy negative-space Unicode title string for `gui.yml` / `custom-gui/*.yml`!).
    - **Bedrock Background / Scaffolding Export:** Preview & export `Window`, `Storage half only`, `Inventory rows only`, or `None` background masks + Bedrock offsets.

### Mode E: HUD / Escape / Overlay Button Aligner *(ref: `nexomc.com/tools/escape-menu`)*
- Optional tab for designing stacked glyphs and shifted text labels over pause/escape or hub buttons (multi-piece layer order, horizontal pixel shifts, zoom 1x-4x, YAML glyph + lang export).

---

## 3. Built-In Creator Toolbox Utilities *(ref: `minecraft-inventory-builder.com` Tools)*
- **Discord Webhook & Embed Visual Builder (`webhooks/*.yml`):** Create/edit standalone `webhooks/*.yml` files with a live Discord message embed preview card (multiple embeds, color bar, username/avatar, role ping `content`, fields, thumbnail, image, footer, timestamp, `{player}`/`{target}`/`{input_*}` pills) and link them cleanly via `[WEBHOOK] <name>` in menus/forms.
- **MiniMessage + Hex + Legacy Converter:** Live preview converting between `<#RRGGBB>`, `&#RRGGBB`, `{#RRGGBB}`, `&x`, and Bedrock `§` codes simultaneously.
- **Placeholder & Sound Browser:** Filterable cheat-sheet of all built-in `{player_*}` / `{target_*}` placeholders, `%bmcplayerprofiles_*%` PAPI placeholders, and 26.3 Registry sound IDs (with clickable audio preview).
- **Live YAML Inspector & Validator:** Real-time split code view with schema validation matching `ItemsLoader.validateMenu(...)` (catches out-of-bounds slots, invalid sizes, missing `bedrock_menu` targets, invalid `NamespacedKey` models, etc.) before saving.

---

## 4. Visual Design System — Built with Hallmark (`v2.0.0`)
The studio UI and landing screen will be designed and verified using the **Hallmark** skill (`SKILL.md` + `references/flow.md § App screens`) so the interface looks crafted rather than generic:
- **Hallmark Workflow:** Pre-flight check -> single tone/audience prompt -> theme deal via `theme.mjs deal` (e.g., `modern-minimal` or custom workbench direction) -> Picks block -> `tokens.css` + `:root` design tokens -> automated `node <skill-dir>/scripts/sloplint.mjs <output> --render` sweep until zero `FAIL` / resolved `REFLEX` gates.
- **Hallmark Floor Compliance:**
  - All colors and typography tokens live strictly inside `tokens.css` `:root` variables (no inline hex/font literals in components; Hallmark stamp at top of CSS).
  - Real SVG/custom icons (never emoji icons), sentence-case untracked UI labels (no eyebrows or tracked small-caps), no purple-to-blue gradients, no nested card-in-card clutter, `overflow-x: clip` on `html`/`body`, `:focus-visible` outlines, and `prefers-reduced-motion: reduce` support.
  - Zero `transition: all` or layout-animating `width`/`height`/`top`/`left` transitions.

---

## 5. Recommended Tech Stack & Hosting
- **Frontend SPA:** Vite + **React** + **TypeScript** + tokenized CSS (`tokens.css` via Hallmark; lightweight static build deployable to Cloudflare Pages, Netlify, GitHub Pages, or self-hosted).
- **Canvas & State:**
  - HTML5 `<canvas>` for Pixel Painter + GUI Texture Aligner + Minecraft font rendering.
  - `js-yaml` for lossless YAML parsing/serialization matching `gui.yml` / `custom-gui/*.yml` / `bedrock_menus/*.yml` / `webhooks/*.yml`.
  - `jszip` for importing/exporting full `plugins/BMCPlayerProfiles/` workspace zips and custom resource-pack `.zip` item model textures.
- **Optional Plugin Sync Addon (Phase 4):** Authenticated REST/WebSocket bridge in `canvas/` (disabled by default, bound to localhost/token) so clicking **Push to Dev Server** hot-reloads `gui.yml`, `custom-gui/`, `bedrock_menus/`, and `webhooks/` directly into CanvasMC.

---

## 6. Phased Implementation Roadmap
1. **Phase 1 (`5A`) — Hallmark App Shell + Multi-Menu Core + Chest Grid + YAML Import/Export + Live Text/Tooltip Preview** (immediately usable to design `gui.yml` and all `custom-gui/*.yml` files visually, verified with `sloplint --render`).
2. **Phase 2 (`5B`) — Bedrock Cumulus Form Studio + 1-Click Auto-Converter + Hybrid Equipment Preview + `gui_bedrock.yml` / `bedrock_menus/` Export**.
3. **Phase 3 (`5C`) — Discord Webhook & Embed Visual Builder (`webhooks/*.yml`) + MiniMessage/PAPI/Sound Toolbox**.
4. **Phase 4 (`5D`) — Custom GUI Art Visualizer (`height`/`ascent`/`title-shift`) + Pixel Painter + Escape/Overlay Aligner + Optional Live Server Sync**.

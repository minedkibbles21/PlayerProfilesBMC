# BMCPlayerProfiles (`2.2.1`)

A high-performance, lightweight player profile menu plugin custom-built for **CanvasMC / Folia** Minecraft **26.3** (with backward compatibility for **26.x** and **1.21.11**), paired with native **Floodgate / Cumulus Bedrock Forms**, standalone **Discord Webhooks**, **Velocity Proxy** support, **zMenu** platform delegation, and the **BMC PlayerProfiles Web Studio** (`studio/`).

- **Author**: `aglerr, Starfruit2210, MinedKibbles21`
- **Data Folder**: `plugins/BMCPlayerProfiles/`
- **Java Runtime**: **Java 25 LTS**
- **Web Editor**: Configured via `webEditor.url` (`https://ps.kibbles.dev/`) and `/vp web`

---

## Features

- **Native Bedrock Cumulus Forms**: Automatically presents `SimpleForm`, `ModalForm`, and `CustomForm` UIs (`gui_bedrock.yml`, `bedrock_menus/*.yml`) to Floodgate Bedrock players, with 1-tap **Hybrid Equipment Viewer** (Cumulus gear list + item details + optional 9/18-slot visual chest strip for custom item models/textures) and runtime Java-to-Bedrock auto-conversion fallback when `bedrock_menu:` is omitted.
- **Independent Discord Webhooks (`webhooks/*.yml`)**: Define multiple webhook configs (`reports.yml`, `punishments.yml`, or custom files) with multi-embed formatting, role ping content, `{player}` / `{target}` / `{category}` / `{reason}` / `{args}` tokens, and `[WEBHOOK] <name>` click actions.
- **Web Menu Studio & Cross-Platform Validator (`studio/`)**: Visual multi-menu workbench (Chest grid, Bedrock Cumulus simulator & auto-converter, Discord embed previewer, pixel painter & GUI texture aligner, and live Java/Bedrock parity diagnostics) deployable on Vercel (`vercel.json`).
- **Platform-Split zMenu Routing**: Independently route Java (`zmenu.java`) and Bedrock (`zmenu.bedrock`) players to zMenu inventories, or mix `[JAVA]` / `[BEDROCK]` prefixes on any click action line.
- **Custom GUI Engine**: Create unlimited submenus inside `custom-gui/` with `itemModel` (`NamespacedKey`), `customModelData`, per-item permissions, priorities, visitor/owner visibility, and click tags (`[CONSOLE]`, `[PLAYER]`, `[MESSAGE]`, `[MESSAGEPLAYER]`, `[MESSAGETARGET]`, `[OPENGUIMENU]`, `[BEDROCKMENU]`, `[BEDROCKFORM]`, `[ZMENU]`/`[ZM]`, `[WEBHOOK]`, `[SOUND]`, `[CLOSE]`).
- **CanvasMC / Folia Thread Safety**: All profile opens, region distance checks, combat timers, offline player lookups, and Floodgate callbacks hop safely onto entity/region/global schedulers with immutable cross-region target snapshots.

---

## Placeholders

### 1. Built-in GUI, Form & Action Placeholders
Used inside `gui.yml`, `custom-gui/*.yml`, `gui_bedrock.yml`, `bedrock_menus/*.yml`, `webhooks/*.yml`, and click actions:

| Placeholder | Description | Example Output |
|---|---|---|
| `{player}` | Username of the player opening the menu | `Steve` |
| `{target}` | Username of the target whose profile is opened | `Alex` |
| `{player_displayname}` | Display name / nickname of the viewer | `[VIP] Steve` |
| `{target_displayname}` | Display name / nickname of the target | `[Mod] Alex` |
| `{player_status}` | Formatted lock status with color | `&aUnlocked` / `&cLocked` |
| `{target_status}` | Formatted lock status of the target with color | `&aUnlocked` / `&cLocked` |
| `{player_status_plain}` | Plain lock status without colors | `Unlocked` / `Locked` |
| `{target_status_plain}` | Plain lock status of target without colors | `Unlocked` / `Locked` |
| `{player_status_symbol}` | Visual lock symbol of the viewer | `🔓` / `🔒` |
| `{target_status_symbol}` | Visual lock symbol of the target player | `🔓` / `🔒` |
| `{player_health}` / `{target_health}` | Health of the viewer / target | `20.0` / `18.5` |
| `{player_level}` / `{target_level}` | Experience level of viewer / target | `30` / `42` |
| `{player_exp}` / `{target_exp}` | Experience progress of viewer / target | `0.45` / `0.80` |
| `{player_ping}` / `{target_ping}` | Network ping latency of viewer / target | `24` / `38` |
| `{player_gamemode}` / `{target_gamemode}` | Game mode of viewer / target | `SURVIVAL` |
| `{player_uuid}` / `{target_uuid}` | UUID of viewer / target | `e06197f6-...` |
| `{player_world}` / `{target_world}` | Current world of viewer / target | `world` |
| `{target_in_combat}` | Target combat status label | `In Combat (18s)` / `Safe` |
| `{input_<id>}` | Submitted field value inside Bedrock `CUSTOM` forms | `Claim_Griefing` |
| `{category}`, `{reason}`, `{args}` | Report / webhook trigger metadata tokens | `Scamming` |

> Any external PlaceholderAPI placeholder (e.g. `%essentials_nickname%`, `%luckperms_prefix%`, `%levelrewards_level%`) is also resolved when PlaceholderAPI is installed.

### 2. PlaceholderAPI Expansion
Registered under `%bmcplayerprofiles_*%` (with legacy `%playerprofiles_*%` and `%bmcplayerpoints_*%` aliases):

| Placeholder | Description | Output |
|---|---|---|
| `%bmcplayerprofiles_locked%` | Check if player's profile is locked | `true` / `false` |
| `%bmcplayerprofiles_is_locked%` | Yes/no lock state | `yes` / `no` |
| `%bmcplayerprofiles_status%` | Formatted lock status with colors | `&aUnlocked` / `&cLocked` |
| `%bmcplayerprofiles_status_plain%` | Plain text lock status | `Unlocked` / `Locked` |
| `%bmcplayerprofiles_symbol%` | Visual lock icon | `🔓` / `🔒` |
| `%bmcplayerprofiles_lock_symbol%` | Alias for lock icon | `🔓` / `🔒` |
| `%bmcplayerprofiles_locked_<player>%` | Check lock boolean for target `<player>` | `true` / `false` |
| `%bmcplayerprofiles_is_locked_<player>%` | Yes/no lock state for target `<player>` | `yes` / `no` |
| `%bmcplayerprofiles_status_<player>%` | Formatted lock status for target `<player>` | `&aUnlocked` / `&cLocked` |
| `%bmcplayerprofiles_status_plain_<player>%` | Plain lock status for target `<player>` | `Unlocked` / `Locked` |
| `%bmcplayerprofiles_symbol_<player>%` | Visual lock icon for target `<player>` | `🔓` / `🔒` |
| `%bmcplayerprofiles_lock_symbol_<player>%` | Alias for target lock icon | `🔓` / `🔒` |
| `%bmcplayerprofiles_can_view_<player>%` | Checks view permissions, world, and combat state | `true` / `false` |

---

## Commands & Permissions

| Command | Usage | Description | Permission |
|---|---|---|---|
| `/vprofile` | `/vprofile [player]` | Open your own or another player's profile | `playerprofiles.vp` (own & others)<br>`playerprofiles.vprofile` (own)<br>`playerprofiles.vprofile.others` (others) |
| `/vprofile web` | `/vp web` | Send clickable link to the configured Web Menu Studio | `playerprofiles.web` (or `playerprofiles.admin`) |
| `/lockprofile` | `/lockprofile <player>` | (Admin) Lock a player's profile | `playerprofiles.admin` or `playerprofiles.lockprofile.others` |
| `/unlockprofile` | `/unlockprofile <player>` | (Admin) Unlock a player's profile | `playerprofiles.admin` or `playerprofiles.unlockprofile.others` |
| `/toggleprofile` | `/toggleprofile <player>` | (Admin) Toggle a player's profile lock state | `playerprofiles.admin` or `playerprofiles.toggleprofile.others` |
| `/bmcplayerprofilereload` | `/bmcplayerprofilereload` | Reload config, menus, Bedrock forms, and webhooks | `playerprofiles.reload` (or `playerprofiles.admin`) |
| `/bmcplayerprofile help` | `/bmcplayerprofile help` | Show administrative help menu | None |
| `/bmcplayerprofile opengui` | `/pp opengui <player> <target> <gui>` | Open a custom Java or Bedrock menu for a player | `playerprofiles.opengui` (or `playerprofiles.admin`) |
| `/bmcplayerprofile openprofile` | `/pp openprofile <target> <player>` | Force open target's profile for another player | `playerprofiles.openprofile` (or `playerprofiles.admin`) |
| `/bmcplayerprofile listgui` | `/pp listgui` | List all loaded custom GUIs | `playerprofiles.listgui` (or `playerprofiles.admin`) |
| `/bmcplayerprofile setcombattimer` | `/pp setcombattimer <seconds>` | View or update combat protection duration | `playerprofiles.combattimer` / `playerprofiles.setcombattimer` |
| `/bmcplayerprofile reportwebhook` | `/pp reportwebhook <target> <category> [reason...]` | Dispatch player report webhook + notify staff | `playerprofiles.report` (or `playerprofiles.admin`) |

### Command Aliases
Configured under `commandAliases` in `config.yml`:
- `/vprofile`: `/viewprofile`, `/vp`
- `/bmcplayerprofile`: `/bmcplayerprofiles`, `/playerprofiles`, `/playerprofile`, `/playerp`, `/pp`
- `/bmcplayerprofilereload`: `/bmcprofilereload`, `/playerprofilesreload`
- `/lockprofile`: `/profilelock`, `/lock`
- `/unlockprofile`: `/profileunlock`, `/unlock`
- `/toggleprofile`: `/profiletoggle`, `/togglep`

---

## LuckPerms Permission Setup

All permission nodes default to `false` except `playerprofiles.admin` (`default: op`). Grant exact nodes cleanly per group using **LuckPerms**:

### 1. Default Players (`default` group)
Allows viewing profiles (`/vp`, `/vp <player>`, shift-right-click) and submitting reports:
```sh
lp group default permission set playerprofiles.vp true
lp group default permission set playerprofiles.report true
```
*(Note: `playerprofiles.vp` automatically grants `playerprofiles.vp.others`, `playerprofiles.vprofile`, `playerprofiles.vprofile.others`, `playerprofiles.profile`, and `playerprofiles.profile.others`.)*

To allow viewing only one's own profile (without inspecting other players):
```sh
lp group default permission set playerprofiles.vprofile true
```

### 2. Staff / Moderators (`staff` / `mod` group)
Receives in-game player report alerts, can inspect locked/other profiles, and can use bundled `punish-gui.yml` / `punish-bedrock.yml` buttons:
```sh
lp group staff permission set playerprofiles.staff true
lp group staff permission set playerprofiles.lockprofile.others true
lp group staff permission set playerprofiles.unlockprofile.others true
lp group staff permission set playerprofiles.toggleprofile.others true
lp group staff permission set playerprofiles.openprofile true
lp group staff permission set playerprofiles.opengui true
lp group staff permission set playerprofiles.listgui true
# Optional item-level permissions used in bundled punish-gui.yml & punish-bedrock.yml:
lp group staff permission set playerprofiles.kick true
lp group staff permission set playerprofiles.mute true
lp group staff permission set playerprofiles.ban true
lp group staff permission set playerprofiles.kill true
lp group staff permission set playerprofiles.clearinventory true
```

### 3. Developers & Builders (`dev` / `builder` group)
Allows opening the live Web Menu Studio via `/vp web` and reloading plugin YAML configs:
```sh
lp group dev permission set playerprofiles.web true
lp group dev permission set playerprofiles.reload true
lp group dev permission set playerprofiles.listgui true
lp group dev permission set playerprofiles.opengui true
```

### 4. Administrators (`admin` group)
Grants all plugin management, reload, combat timer, report, staff alert, and `/vp web` permissions (does not include `playerprofiles.vp`; assign `playerprofiles.vp` via inheritance or explicitly):
```sh
lp group admin permission set playerprofiles.admin true
```

---

## Bedrock Cumulus Forms (`gui_bedrock.yml` & `bedrock_menus/`)

When **Floodgate** is installed and `bedrockForms.enabled: true` in `config.yml` (unless overridden by `zmenu.bedrock`), Bedrock players receive native **Cumulus Forms** instead of Java chest inventories:

- **Dedicated Form Counterparts**: `gui.yml` points to `bedrock_menu: "gui_bedrock.yml"` and `custom-gui/punish-gui.yml` points to `bedrock_menu: "punish-bedrock.yml"` inside `plugins/BMCPlayerProfiles/bedrock_menus/`.
- **Auto-Conversion Fallback**: Any Java menu without a matching `bedrock_menu:` automatically converts into a `SimpleForm` (filtering filler panes, moving head stats to header lines, grouping equipment slots into Hybrid Equipment Viewer, and splitting differing left/right clicks into a choice `ModalForm`).
- **Hybrid Equipment Mode (`config.yml`)**:
  ```yaml
  bedrockForms:
    enabled: true
    equipment:
      mode: "HYBRID" # HYBRID | VISUAL_CHEST | FORM_ONLY
      visualPreviewTitle: "&8{target}'s Equipment"
      includeExtraSlotItems: true
  ```
  - `HYBRID`: Shows the Cumulus gear list with 1-tap **Item Details** plus a top **Visual Item Preview** button that opens a compact 9/18-slot chest strip rendering custom `itemModel` textures and enchant glints through Geyser.

---

## Discord Webhooks (`webhooks/*.yml`)

Add any number of standalone YAML files inside `plugins/BMCPlayerProfiles/webhooks/`:
- Bundled presets: `webhooks/reports.yml` and `webhooks/punishments.yml`.
- Trigger from any Java or Bedrock button using `[WEBHOOK] <name> <optional args>` (for example, `[WEBHOOK] punishments Kicked {target}`).
- Optional lock/unlock audit alerts via `webhooks.profileLockWebhook` in `config.yml`.
- Reports sent via `/bmcplayerprofile reportwebhook` or Bedrock's native Report form dispatch asynchronously to `webhooks/reports.yml` (falling back to `reports.webhookUrl` in `config.yml` if `url` is blank).

---

## zMenu & DeluxeMenus Integration

In `config.yml`:
```yaml
zmenu:
  enabled: false
  fallbackOnDeny: true
  denyMessage: "{prefix} &cRequested menu is currently unavailable."
  java:
    enabled: true
    profileMenu: "profile"
    command: "zmenu open {menu} {player} false target:{target}"
  bedrock:
    enabled: false
    profileMenu: "profile_bedrock"
    command: "zmenu open {menu} {player} false target:{target}"
```
Any item or Bedrock button can also invoke `[ZMENU] <inventory>`, `[ZM] <inventory>`, `[OPENGUIMENU] <custom-gui>`, `[BEDROCKMENU] <file>`, or `[BEDROCKFORM] <equipment|report|pay|tpa|ignore>`, with optional `[JAVA] ` / `[BEDROCK] ` platform filters.

---

## Velocity Proxy Integration

BMCPlayerProfiles scales across **Velocity** proxy networks. Backend CanvasMC servers can query Velocity for a player's `player.dat` using HMAC-SHA256 authentication via `secret.pem`:
- Enable `proxy.enabled: true` in `config.yml`, then copy `plugins/BMCPlayerProfiles/secret.pem` to Velocity at `plugins/bmcplayerprofiles/secret.pem`.

---

## Web Menu Studio (`studio/`) & `/vp web`

Link your deployed Studio URL in `config.yml`:
```yaml
webEditor:
  url: "https://ps.kibbles.dev/"
  message: "{prefix} &7Open Menu Studio & Validator: &b&n{url}"
```
Run the Studio locally or deploy via root [vercel.json](vercel.json):
```sh
cd studio
npm install
npm run dev
```

---

## Building from Source

Requires **JDK 25** and **Maven 3.9+**:

```sh
mvn clean package
```

Build outputs:
- `target/BMCPlayerProfiles-Canvas-2.2.1.jar` (CanvasMC / Folia backend server)
- `target/BMCPlayerProfiles-Velocity.jar` (Velocity proxy)

Run Java behavior checks (requires built classes + dependency classpath):
```powershell
mvn -pl canvas dependency:build-classpath "-Dmdep.outputFile=target/check-classpath.txt"
$cp = (Get-Content canvas/target/check-classpath.txt -Raw).Trim()
java -ea -cp "canvas/target/classes;proxy-common/target/classes;api/target/classes;$cp" checks/BehaviorChecks.java
```

---

## License & Usage Restrictions

**All Rights Reserved.**
This project is private and proprietary to **BendersMC Developers (`BMC Dev`)**.

Unauthorized copying, redistribution, public hosting, modification, or usage of this codebase or its compiled artifacts outside of authorized BendersMC development Team is strictly prohibited. Original underlying base by `aglerr` and `Starfruit2210`; customized and maintained by `MinedKibbles21`.

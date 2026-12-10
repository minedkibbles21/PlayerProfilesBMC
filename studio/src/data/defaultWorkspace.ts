import type { WorkspaceFile } from '../types/studio';

export const DEFAULT_WORKSPACE_FILES: WorkspaceFile[] = [
  {
    path: 'gui.yml',
    kind: 'java-main',
    rawYaml: `title: "&8✦ &c&lB&b&lM&a&lC &8┃ &f&l{target}'s Profile &8✦"
size: 54
bedrock_menu: "gui_bedrock.yml"

fillItems:
  enabled: true
  material: BLACK_STAINED_GLASS_PANE
  name: "&f"
  lore: []

items:
  targetHead:
    material: "head;{target}"
    name: "&#FFD700&l{target}"
    slots: [ 4 ]
    glowing: false
    hideAttributes: true
    customModelData: 0
    onlyOwner: false
    onlyVisitor: false
    usePermission: false
    permission: "custom.permission"
    lore:
      - "&8* &7Username: &f{target}"
      - "&8* &7Nickname: &f%essentials_nickname%"
      - "&8* &7Rank: %luckperms_prefix%"
      - "&8* &7Journey Level: &eTier %levelrewards_level%"

  exampleHelmet:
    type: HELMET
    material: RED_STAINED_GLASS_PANE
    name: "&eHelmet"
    slots: [ 10 ]
    glowing: true
    hideAttributes: false
    customModelData: 0
    onlyOwner: false
    onlyVisitor: false
    usePermission: false
    permission: "custom.permission"
    lore:
      - "&cEmpty!"

  exampleChestplate:
    type: CHESTPLATE
    material: RED_STAINED_GLASS_PANE
    name: "&eChestplate"
    slots: [ 19 ]
    glowing: true
    hideAttributes: false
    customModelData: 0
    onlyOwner: false
    onlyVisitor: false
    usePermission: false
    permission: "custom.permission"
    lore:
      - "&cEmpty!"

  exampleMainHand:
    type: MAIN_HAND
    material: RED_STAINED_GLASS_PANE
    name: "&eMain Hand"
    slots: [ 20 ]
    glowing: true
    hideAttributes: false
    customModelData: 0
    onlyOwner: false
    onlyVisitor: false
    usePermission: false
    permission: "custom.permission"
    lore:
      - "&cEmpty!"

  exampleLeggings:
    type: LEGGINGS
    material: RED_STAINED_GLASS_PANE
    name: "&eLeggings"
    slots: [ 28 ]
    glowing: true
    hideAttributes: false
    customModelData: 0
    onlyOwner: false
    onlyVisitor: false
    usePermission: false
    permission: "custom.permission"
    lore:
      - "&cEmpty!"

  exampleOffhand:
    type: OFF_HAND
    material: RED_STAINED_GLASS_PANE
    name: "&eOff Hand"
    slots: [ 29 ]
    glowing: true
    hideAttributes: false
    customModelData: 0
    onlyOwner: false
    onlyVisitor: false
    usePermission: false
    permission: "custom.permission"
    lore:
      - "&cEmpty!"

  exampleBoots:
    type: BOOTS
    material: RED_STAINED_GLASS_PANE
    name: "&eBoots"
    slots: [ 37 ]
    glowing: true
    hideAttributes: false
    customModelData: 0
    onlyOwner: false
    onlyVisitor: false
    usePermission: false
    permission: "custom.permission"
    lore:
      - "&cEmpty!"

  reportTarget:
    material: REDSTONE
    name: "&#FF1744&lReport {target}"
    slots: [ 24 ]
    glowing: false
    hideAttributes: true
    customModelData: 0
    onlyOwner: false
    onlyVisitor: false
    usePermission: false
    permission: "custom.permission"
    lore:
      - "&7Report &e{target}&7 to online staff."
      - ""
      - "&8* &cClick &7-> Open Report Categories"
    leftClickCommands:
      - "[CONSOLE] zmenu open report {player} false target:{target}"
    rightClickCommands:
      - "[CONSOLE] zmenu open report {player} false target:{target}"

  tpaTarget:
    material: EMERALD
    name: "&#88CF17&lTPA Request"
    slots: [ 25 ]
    glowing: false
    hideAttributes: true
    customModelData: 0
    onlyOwner: false
    onlyVisitor: false
    usePermission: false
    permission: "custom.permission"
    lore:
      - "&7Send a teleport request to &e{target}&7."
      - ""
      - "&8* &aLeft-Click &7-> Send &e/tpa {target}"
      - "&8* &dRight-Click &7-> Send &e/tpahere {target}"
    leftClickCommands:
      - "[PLAYER] tpa {target}"
      - "[CLOSE]"
    rightClickCommands:
      - "[PLAYER] tpahere {target}"
      - "[CLOSE]"

  payTarget:
    material: SUNFLOWER
    name: "&#EDAE28&lPay {target}"
    slots: [ 33 ]
    glowing: false
    hideAttributes: true
    customModelData: 0
    onlyOwner: false
    onlyVisitor: false
    usePermission: false
    permission: "custom.permission"
    lore:
      - "&7Send coins directly to &e{target}&7."
      - ""
      - "&8* &aLeft-Click &7-> Quick Pay 10k &e/pay {target}"
      - "&8* &eRight-Click &7-> Open Payment prompt"
    leftClickCommands:
      - "[PLAYER] pay {target} 10000"
      - "[CLOSE]"
    rightClickCommands:
      - "[CONSOLE] zmenu open payments {player} false target:{target}"

  ignoreTarget:
    material: RED_DYE
    name: "&#EF5350&lIgnore {target}"
    slots: [ 34 ]
    glowing: false
    hideAttributes: true
    customModelData: 0
    onlyOwner: false
    onlyVisitor: false
    usePermission: false
    permission: "custom.permission"
    lore:
      - "&7Block chat, whispers, and requests from &e{target}&7."
      - ""
      - "&8* &cLeft-Click &7-> Ignore &e{target}"
      - "&8* &eRight-Click &7-> Open Ignore Management menu"
    leftClickCommands:
      - "[PLAYER] ignore {target}"
      - "[CLOSE]"
    rightClickCommands:
      - "[CONSOLE] zmenu open player_ignore_menu {player} false target:{target}"

  PlayerProfile:
    material: NETHER_STAR
    name: "&#00E5FF&lBendersMC Profile Hub"
    slots: [ 49 ]
    glowing: true
    hideAttributes: true
    customModelData: 0
    onlyOwner: false
    onlyVisitor: false
    usePermission: false
    permission: "custom.permission"
    lore:
      - "&7Access your main BendersMC profile:"
      - " &8* &fBending Elements & Combat Stats"
      - " &8* &fDaily Streak & Quests"
      - " &8* &fEconomy & Server Shops"
      - " &8* &fClaims & Utilities"
      - ""
      - "&eClick to open Profile Hub"
    leftClickCommands:
      - "[CONSOLE] zmenu open profile {player} false"
    rightClickCommands:
      - "[CONSOLE] zmenu open profile {player} false"
`
  },
  {
    path: 'gui_bedrock.yml',
    kind: 'bedrock-main',
    rawYaml: `formType: SIMPLE
title: "&#00E5FF&l{target}'s Profile"
showAvatarHeader: true

content:
  - "&7Username: &f{target}"
  - "&7Nickname: &f%essentials_nickname%"
  - "&7Rank: %luckperms_prefix%"
  - "&7Journey Level: &eTier %levelrewards_level%"
  - "&7Status: {target_status} &8| &7Combat: &e{target_in_combat}"
  - "&7Health: &c{target_health} &8| &7Level: &6{target_level} &8| &7World: &a{target_world}"

buttons:
  equipment:
    text: "&e&lArmor & Held Items\\n&7View gear details & custom textures"
    iconType: PATH
    icon: "textures/items/diamond_chestplate"
    priority: 1
    actions:
      - "[BEDROCKFORM] equipment"

  reportTarget:
    text: "&#FF1744&lReport {target}\\n&7Submit a report to staff & Discord"
    iconType: PATH
    icon: "textures/items/redstone_dust"
    priority: 2
    actions:
      - "[BEDROCKFORM] report"

  tpaTarget:
    text: "&#88CF17&lTPA Request\\n&7Send /tpa or /tpahere to {target}"
    iconType: PATH
    icon: "textures/items/ender_pearl"
    onlyVisitor: true
    priority: 3
    actions:
      - "[BEDROCKFORM] tpa"

  payTarget:
    text: "&#EDAE28&lPay {target}\\n&7Send coins to {target}"
    iconType: PATH
    icon: "textures/items/gold_ingot"
    onlyVisitor: true
    priority: 4
    actions:
      - "[BEDROCKFORM] pay"

  ignoreTarget:
    text: "&#EF5350&lIgnore {target}\\n&7Block chat & requests from {target}"
    iconType: PATH
    icon: "textures/items/dye_powder_red"
    onlyVisitor: true
    priority: 5
    actions:
      - "[BEDROCKFORM] ignore"

  profileHub:
    text: "&#00E5FF&lBendersMC Profile Hub\\n&7Open main profile menu"
    iconType: PATH
    icon: "textures/items/nether_star"
    priority: 6
    actions:
      - "[ZMENU] profile {player}"
`
  },
  {
    path: 'custom-gui/punish-gui.yml',
    kind: 'java-custom',
    rawYaml: `title: "&8Punish (&a{target}&8)"
size: 27
bedrock_menu: "punish-bedrock.yml"

fillItems:
  enabled: true
  material: BLACK_STAINED_GLASS_PANE
  name: "&f"
  lore: []

items:
  targetInformation:
    material: head;{target}
    name: "&6{target}'s Information"
    slots: [ 4 ]
    glowing: false
    hideAttributes: false
    customModelData: 0
    onlyVisitor: false
    onlyOwner: false
    usePermission: false
    permission: "custom.permission"
    lore:
      - ""
      - " * &7Profile Status: {target_status}"
      - " * &7Health: &c{target_health}"
      - " * &7Level: &6{target_level}"
      - " * &7World: &6{target_world}"
    leftClickCommands: []
    rightClickCommands: []
  kickPlayer:
    material: GOLDEN_BOOTS
    name: "&6Kick {target}"
    slots: [ 11 ]
    glowing: false
    hideAttributes: true
    customModelData: 0
    onlyVisitor: false
    onlyOwner: false
    usePermission: true
    permission: "playerprofiles.kick"
    lore:
      - "&7Click to kick {target}"
    leftClickCommands:
      - "[CONSOLE] kick {target}"
      - "[MESSAGE] &8[&6Profile&8] &aYou have kicked &e{target}"
      - "[WEBHOOK] punishments Kicked {target} via staff menu"
      - "[CLOSE]"
    rightClickCommands:
      - "[CONSOLE] kick {target}"
      - "[CLOSE]"
  banPlayer:
    material: DIAMOND_AXE
    name: "&6Ban {target}"
    slots: [ 12 ]
    glowing: false
    hideAttributes: true
    customModelData: 0
    onlyVisitor: false
    onlyOwner: false
    usePermission: true
    permission: "playerprofiles.ban"
    lore:
      - "&7Click to ban {target}"
    leftClickCommands:
      - "[CONSOLE] ban {target}"
      - "[WEBHOOK] punishments Banned {target}"
      - "[CLOSE]"
    rightClickCommands:
      - "[CONSOLE] ban {target}"
      - "[CLOSE]"
  mutePlayer:
    material: RED_CARPET
    name: "&6Mute {target} for 5 minutes"
    slots: [ 13 ]
    glowing: false
    hideAttributes: false
    customModelData: 0
    onlyVisitor: false
    onlyOwner: false
    usePermission: true
    permission: "playerprofiles.mute"
    lore:
      - "&7Click to mute {target} for 5 minutes!"
    leftClickCommands:
      - "[CONSOLE] mute {target} 5m"
      - "[CLOSE]"
    rightClickCommands:
      - "[CONSOLE] mute {target} 5m"
      - "[CLOSE]"
  backButton:
    material: head;eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMWMwNjQ2YTI4YjQ1MWRhNzQzOTRlNjk4YjA0ZmFjOTM1YmExOTc1ZjQyODI5MDY3YTBmYmZlZDE4MWEzNjU5NCJ9fX0=
    name: "&cBack"
    slots: [ 18 ]
    glowing: false
    hideAttributes: false
    customModelData: 0
    onlyVisitor: false
    onlyOwner: false
    usePermission: false
    permission: "custom.permission"
    lore: []
    leftClickCommands:
      - "[CONSOLE] bmcplayerprofile openprofile {target} {player}"
`
  },
  {
    path: 'bedrock_menus/punish-bedrock.yml',
    kind: 'bedrock-custom',
    rawYaml: `formType: SIMPLE
title: "&8Punish (&a{target}&8)"
content:
  - "&7Target: &f{target}"
  - "&7Status: {target_status} &8| &7World: &e{target_world}"
  - "&7Select a moderation action:"

buttons:
  kickPlayer:
    text: "&6&lKick {target}\\n&7Disconnect {target} from server"
    iconType: PATH
    icon: "textures/items/gold_boots"
    usePermission: true
    permission: "playerprofiles.kick"
    priority: 1
    actions:
      - "[CONSOLE] kick {target}"
      - "[MESSAGEPLAYER] &8[&6Profile&8] &aYou have kicked &e{target}"

  banPlayer:
    text: "&c&lBan {target}\\n&7Ban {target} from server"
    iconType: PATH
    icon: "textures/items/diamond_axe"
    usePermission: true
    permission: "playerprofiles.ban"
    priority: 2
    actions:
      - "[CONSOLE] ban {target}"
      - "[MESSAGEPLAYER] &8[&6Profile&8] &aYou have banned &e{target}"

  mutePlayer:
    text: "&e&lMute {target} (5m)\\n&7Temporarily mute {target}"
    iconType: PATH
    icon: "textures/items/paper"
    usePermission: true
    permission: "playerprofiles.mute"
    priority: 3
    actions:
      - "[CONSOLE] mute {target} 5m"
      - "[MESSAGEPLAYER] &8[&6Profile&8] &aYou have muted &e{target} &afor 5 minutes!"

  backButton:
    text: "&cBack to Profile\\n&7Return to {target}'s profile"
    iconType: PATH
    icon: "textures/items/arrow"
    priority: 10
    actions:
      - "[BEDROCKMENU] gui_bedrock.yml"
`
  },
  {
    path: 'webhooks/reports.yml',
    kind: 'webhook',
    rawYaml: `enabled: true
url: ""
username: "BMC Reports"
avatarUrl: "https://mc-heads.net/avatar/{target}/128.png"
content: ""

embeds:
  - title: "New Player Report"
    description: ""
    color: "#FF1744"
    thumbnailUrl: "https://mc-heads.net/avatar/{target}/100.png"
    imageUrl: ""
    footer: "BendersMC Moderation | PlayerProfilesBMC Canvas"
    timestamp: true
    fields:
      - name: "Reported player:"
        value: "\`{target}\`"
        inline: true
      - name: "Reported by:"
        value: "\`{player}\`"
        inline: true
      - name: "Type:"
        value: "**{category}**"
        inline: false
      - name: "Reason:"
        value: "{reason}"
        inline: false
`
  },
  {
    path: 'webhooks/punishments.yml',
    kind: 'webhook',
    rawYaml: `enabled: false
url: ""
username: "BMC Staff Logs"
avatarUrl: "https://mc-heads.net/avatar/{target}/128.png"
content: ""

embeds:
  - title: "Profile Moderation Action"
    description: ""
    color: "#FF9800"
    thumbnailUrl: "https://mc-heads.net/avatar/{target}/100.png"
    imageUrl: ""
    footer: "BendersMC Staff Audit | CanvasMC"
    timestamp: true
    fields:
      - name: "Staff / Actor"
        value: "\`{player}\`"
        inline: true
      - name: "Target"
        value: "\`{target}\`"
        inline: true
      - name: "Details"
        value: "{args}"
        inline: false
`
  },
  {
    path: 'config.yml',
    kind: 'config',
    rawYaml: `zmenu:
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

bedrockForms:
  enabled: true
  equipment:
    mode: "HYBRID"
    visualPreviewTitle: "&8{target}'s Equipment"
    includeExtraSlotItems: true

reports:
  webhookUrl: ""
  notifyStaffInGame: true
  staffPermission: "playerprofiles.staff"

webhooks:
  profileLockWebhook: ""

webEditor:
  url: "https://ps.kibbles.dev/"
  message: "{prefix} &7Open Menu Studio & Validator: &b&n{url}"
`
  }
];

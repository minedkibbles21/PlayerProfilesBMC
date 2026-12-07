import yaml from 'js-yaml';
import type {
  BedrockMenuConfig,
  JavaMenuConfig,
  MenuParityStatus,
  ValidationIssue,
  ValidationReport,
  WebhookConfigSpec,
  WorkspaceFile
} from '../types/studio';
import {
  parseBedrockMenu,
  parseJavaMenu,
  parseWebhookConfig
} from './yamlParsers';

const KNOWN_ACTION_TAGS = new Set([
  '[CONSOLE]',
  '[PLAYER]',
  '[SOUND]',
  '[MESSAGE]',
  '[MESSAGEPLAYER]',
  '[MESSAGETARGET]',
  '[OPENGUIMENU]',
  '[BEDROCKMENU]',
  '[BEDROCKFORM]',
  '[ZMENU]',
  '[ZM]',
  '[WEBHOOK]',
  '[CLOSE]'
]);

const VALID_ITEM_TYPES = new Set([
  'DUMMY',
  'HELMET',
  'CHESTPLATE',
  'LEGGINGS',
  'BOOTS',
  'MAIN_HAND',
  'OFF_HAND'
]);

const BUILTIN_BEDROCK_FORMS = new Set(['equipment', 'report', 'pay', 'tpa', 'ignore']);
const NAMESPACED_KEY_RE = /^[a-z0-9_.-]+:[a-z0-9/._-]+$/;

function normalizeName(name: string): string {
  return name.trim().toLowerCase().replace(/\.yml$/, '');
}

function stripPlatformPrefix(action: string): { platform: 'both' | 'java' | 'bedrock'; body: string } {
  const trimmed = action.trim();
  const upper = trimmed.toUpperCase();
  if (upper.startsWith('[JAVA] ')) {
    return { platform: 'java', body: trimmed.slice(7).trim() };
  }
  if (upper.startsWith('[BEDROCK] ')) {
    return { platform: 'bedrock', body: trimmed.slice(10).trim() };
  }
  return { platform: 'both', body: trimmed };
}

function validateActionCommand(
  rawAction: string,
  filePath: string,
  subject: string,
  declaredPlatform: 'java' | 'bedrock',
  customGuiNames: Set<string>,
  bedrockMenuMap: Map<string, WorkspaceFile>,
  webhookMap: Map<string, WebhookConfigSpec>,
  issues: ValidationIssue[]
): void {
  const trimmed = rawAction.trim();
  if (!trimmed || trimmed.startsWith('#')) return;

  const { platform, body } = stripPlatformPrefix(trimmed);
  const tagMatch = /^\[([A-Za-z0-9_]+)\](?:\s+(.*))?$/.exec(body);
  if (!tagMatch) {
    issues.push({
      id: `${filePath}:${subject}:bad-action`,
      severity: 'warning',
      platform: declaredPlatform,
      filePath,
      subject,
      message: `Action "${trimmed}" does not start with a recognized BMCPlayerProfiles tag.`,
      fixHint: 'Prefix commands with [CONSOLE], [PLAYER], [OPENGUIMENU], [BEDROCKMENU], [BEDROCKFORM], [ZMENU], [WEBHOOK], [MESSAGE], [SOUND], or [CLOSE].'
    });
    return;
  }

  const tag = `[${tagMatch[1].toUpperCase()}]`;
  const payload = (tagMatch[2] ?? '').trim();

  if (!KNOWN_ACTION_TAGS.has(tag)) {
    issues.push({
      id: `${filePath}:${subject}:unknown-tag:${tag}`,
      severity: 'warning',
      platform: declaredPlatform,
      filePath,
      subject,
      message: `Unknown action tag ${tag}. ClickManager will ignore it at runtime.`,
      fixHint: 'Use a supported action tag such as [CONSOLE], [PLAYER], [OPENGUIMENU], [BEDROCKMENU], [BEDROCKFORM], or [WEBHOOK].'
    });
    return;
  }

  const effectivePlatform = platform === 'both' ? declaredPlatform : platform;

  if (tag === '[OPENGUIMENU]') {
    const key = normalizeName(payload);
    if (!key || !customGuiNames.has(key)) {
      issues.push({
        id: `${filePath}:${subject}:missing-gui:${key}`,
        severity: 'error',
        platform: effectivePlatform,
        filePath,
        subject,
        message: `[OPENGUIMENU] references "${payload}" which is missing from custom-gui/*.yml.`,
        fixHint: `Create custom-gui/${key || 'menu'}.yml or fix the menu name.`
      });
    }
  } else if (tag === '[BEDROCKMENU]') {
    const clean = payload.replace(/^bedrock_menus\//i, '').trim();
    const key = normalizeName(clean);
    if (!key || (!bedrockMenuMap.has(key) && clean.toLowerCase() !== 'gui_bedrock.yml')) {
      issues.push({
        id: `${filePath}:${subject}:missing-bedrock:${clean}`,
        severity: 'error',
        platform: 'bedrock',
        filePath,
        subject,
        message: `[BEDROCKMENU] references "${payload}", which is missing from bedrock_menus/.`,
        fixHint: `Create bedrock_menus/${key || 'menu'}.yml or point to an existing form.`
      });
    }
  } else if (tag === '[BEDROCKFORM]') {
    const formKey = payload.toLowerCase();
    if (!BUILTIN_BEDROCK_FORMS.has(formKey)) {
      issues.push({
        id: `${filePath}:${subject}:bad-bedrockform:${formKey}`,
        severity: 'error',
        platform: 'bedrock',
        filePath,
        subject,
        message: `[BEDROCKFORM] "${payload}" is invalid. Supported built-in forms: equipment, report, pay, tpa, ignore.`,
        fixHint: 'Change payload to equipment, report, pay, tpa, or ignore.'
      });
    }
  } else if (tag === '[WEBHOOK]') {
    const webhookName = normalizeName(payload.split(/\s+/)[0] ?? '');
    const webhook = webhookMap.get(webhookName);
    if (!webhookName || !webhook) {
      issues.push({
        id: `${filePath}:${subject}:missing-webhook:${webhookName}`,
        severity: 'error',
        platform: effectivePlatform,
        filePath,
        subject,
        message: `[WEBHOOK] references "${webhookName || '(empty)'}" but no webhooks/${webhookName || 'name'}.yml exists.`,
        fixHint: `Add webhooks/${webhookName || 'custom'}.yml in the Webhook tab.`
      });
    } else if (!webhook.enabled) {
      issues.push({
        id: `${filePath}:${subject}:disabled-webhook:${webhookName}`,
        severity: 'warning',
        platform: effectivePlatform,
        filePath,
        subject,
        message: `Webhook "${webhookName}.yml" has enabled: false, so triggers will silently skip it.`,
        fixHint: `Set enabled: true in webhooks/${webhookName}.yml.`
      });
    }
  }
}

export function validateWorkspace(files: WorkspaceFile[]): ValidationReport {
  const issues: ValidationIssue[] = [];
  const parity: MenuParityStatus[] = [];

  const customGuiNames = new Set<string>();
  const bedrockMenuFiles = new Map<string, WorkspaceFile>();
  const parsedWebhooks = new Map<string, WebhookConfigSpec>();
  let fallbackReportWebhookUrl = '';
  let bedrockFormsEnabled = true;
  let zmenuBedrockEnabled = false;
  let zmenuGlobalEnabled = false;

  for (const file of files) {
    if (file.kind === 'java-custom') {
      const base = file.path.split('/').pop() ?? file.path;
      customGuiNames.add(normalizeName(base));
    } else if (file.kind === 'bedrock-custom' || file.kind === 'bedrock-main') {
      const base = file.path.split('/').pop() ?? file.path;
      bedrockMenuFiles.set(normalizeName(base), file);
    } else if (file.kind === 'webhook') {
      try {
        const raw = yaml.load(file.rawYaml);
        const parsed = parseWebhookConfig(raw);
        const base = file.path.split('/').pop() ?? file.path;
        parsedWebhooks.set(normalizeName(base), parsed);
      } catch (err) {
        issues.push({
          id: `${file.path}:yaml`,
          severity: 'error',
          platform: 'webhook',
          filePath: file.path,
          subject: 'YAML syntax',
          message: err instanceof Error ? err.message : 'Invalid YAML syntax',
          fixHint: 'Fix indentation or quoting in this YAML file.'
        });
      }
    } else if (file.kind === 'config') {
      try {
        const cfg = (yaml.load(file.rawYaml) ?? {}) as Record<string, unknown>;
        const reports = (cfg.reports ?? {}) as Record<string, unknown>;
        fallbackReportWebhookUrl = typeof reports.webhookUrl === 'string' ? reports.webhookUrl.trim() : '';
        const bedrockForms = (cfg.bedrockForms ?? {}) as Record<string, unknown>;
        bedrockFormsEnabled = bedrockForms.enabled !== false;
        const equip = (bedrockForms.equipment ?? {}) as Record<string, unknown>;
        const mode = String(equip.mode ?? 'HYBRID').toUpperCase();
        if (!['HYBRID', 'VISUAL_CHEST', 'FORM_ONLY'].includes(mode)) {
          issues.push({
            id: `${file.path}:equip-mode`,
            severity: 'error',
            platform: 'bedrock',
            filePath: file.path,
            subject: 'bedrockForms.equipment.mode',
            message: `Invalid equipment mode "${mode}". Must be HYBRID, VISUAL_CHEST, or FORM_ONLY.`,
            fixHint: 'Set bedrockForms.equipment.mode to HYBRID.'
          });
        }
        const zmenu = (cfg.zmenu ?? {}) as Record<string, unknown>;
        zmenuGlobalEnabled = zmenu.enabled === true;
        const zmenuBedrock = (zmenu.bedrock ?? {}) as Record<string, unknown>;
        zmenuBedrockEnabled = zmenuBedrock.enabled === true;
        if (zmenuGlobalEnabled && zmenuBedrockEnabled && bedrockFormsEnabled) {
          issues.push({
            id: `${file.path}:zmenu-precedence`,
            severity: 'info',
            platform: 'bedrock',
            filePath: file.path,
            subject: 'zmenu.bedrock.enabled',
            message: 'Both zmenu.bedrock and bedrockForms are enabled. zMenu runs first when installed; native Cumulus forms are the fallback.',
            fixHint: 'Disable zmenu.bedrock.enabled if you want native Cumulus forms on every Bedrock view.'
          });
        }
      } catch (err) {
        issues.push({
          id: `${file.path}:yaml`,
          severity: 'error',
          platform: 'both',
          filePath: file.path,
          subject: 'YAML syntax',
          message: err instanceof Error ? err.message : 'Invalid YAML syntax',
          fixHint: 'Fix YAML formatting in config.yml.'
        });
      }
    }
  }

  // Validate Java menus & Bedrock parity
  for (const file of files) {
    if (file.kind !== 'java-main' && file.kind !== 'java-custom') continue;
    let parsed: JavaMenuConfig;
    try {
      const raw = yaml.load(file.rawYaml);
      parsed = parseJavaMenu(raw);
    } catch (err) {
      issues.push({
        id: `${file.path}:yaml`,
        severity: 'error',
        platform: 'java',
        filePath: file.path,
        subject: 'YAML syntax',
        message: err instanceof Error ? err.message : 'Invalid YAML syntax',
        fixHint: 'Fix YAML indentation or quotes.'
      });
      parity.push({
        javaFile: file.path,
        javaReady: false,
        bedrockFile: null,
        bedrockMode: 'missing',
        bedrockReady: false,
        errors: 1,
        warnings: 0
      });
      continue;
    }

    const beforeErrs = issues.length;
    if (![9, 18, 27, 36, 45, 54].includes(parsed.size)) {
      issues.push({
        id: `${file.path}:size`,
        severity: 'error',
        platform: 'java',
        filePath: file.path,
        subject: 'size',
        message: `Inventory size ${parsed.size} is invalid for ItemsLoader.validateMenu(). Allowed: 9, 18, 27, 36, 45, 54.`,
        fixHint: 'Change size to a valid chest multiple of 9 (e.g., 27 or 54).'
      });
    }
    if (!parsed.title.trim()) {
      issues.push({
        id: `${file.path}:title`,
        severity: 'warning',
        platform: 'both',
        filePath: file.path,
        subject: 'title',
        message: 'Menu title is empty.',
        fixHint: 'Provide a descriptive title using {target} or server branding.'
      });
    }

    const slotOwners = new Map<number, string>();
    let hasDualClickSplit = false;

    for (const item of parsed.items) {
      const upperType = item.type.trim().toUpperCase().replaceAll(' ', '_').replaceAll('-', '_');
      const validSlotType = upperType.startsWith('SLOT;') || upperType.startsWith('HEAD;');
      if (!VALID_ITEM_TYPES.has(upperType) && !validSlotType) {
        issues.push({
          id: `${file.path}:${item.id}:type`,
          severity: 'warning',
          platform: 'java',
          filePath: file.path,
          subject: item.id,
          message: `Unrecognized item type "${item.type}". Defaulting to DUMMY.`,
          fixHint: 'Use DUMMY, HELMET, CHESTPLATE, LEGGINGS, BOOTS, MAIN_HAND, OFF_HAND, SLOT;<n>, or HEAD;<who>.'
        });
      }

      if (!item.material.trim()) {
        issues.push({
          id: `${file.path}:${item.id}:material`,
          severity: 'error',
          platform: 'java',
          filePath: file.path,
          subject: item.id,
          message: `Item "${item.id}" is missing a material.`,
          fixHint: 'Set a Bukkit material name or head;{target}.'
        });
      }

      if (item.itemModel && !NAMESPACED_KEY_RE.test(item.itemModel.trim().toLowerCase())) {
        issues.push({
          id: `${file.path}:${item.id}:itemModel`,
          severity: 'error',
          platform: 'both',
          filePath: file.path,
          subject: item.id,
          message: `itemModel "${item.itemModel}" is not a valid NamespacedKey (namespace:key).`,
          fixHint: 'Use lowercase namespace:key format, e.g. bendersmc:icons/profile.'
        });
      }

      for (const slot of item.slots) {
        if (!Number.isInteger(slot) || slot < 0 || slot >= parsed.size) {
          issues.push({
            id: `${file.path}:${item.id}:slot:${slot}`,
            severity: 'error',
            platform: 'java',
            filePath: file.path,
            subject: item.id,
            message: `Slot ${slot} is outside 0..${parsed.size - 1}. ItemsLoader.validateMenu() will reject this menu.`,
            fixHint: `Move slot inside 0..${parsed.size - 1} or increase menu size.`
          });
        } else if (!item.onlyOwner && !item.onlyVisitor && !item.usePermission) {
          const prev = slotOwners.get(slot);
          if (prev) {
            issues.push({
              id: `${file.path}:${item.id}:overlap:${slot}`,
              severity: 'warning',
              platform: 'java',
              filePath: file.path,
              subject: item.id,
              message: `Slot ${slot} collides with "${prev}" without mutually exclusive onlyOwner/onlyVisitor/permission flags.`,
              fixHint: 'Assign distinct slots or separate items by priority and permission conditions.'
            });
          } else {
            slotOwners.set(slot, item.id);
          }
        }
      }

      if (item.usePermission && (!item.permission.trim() || item.permission === 'custom.permission')) {
        issues.push({
          id: `${file.path}:${item.id}:perm`,
          severity: 'warning',
          platform: 'both',
          filePath: file.path,
          subject: item.id,
          message: `usePermission is true on "${item.id}" while permission is still "${item.permission || '(empty)'}".`,
          fixHint: 'Replace custom.permission with a real LuckPerms node or set usePermission: false.'
        });
      }

      const leftStr = JSON.stringify(item.leftClickCommands);
      const rightStr = JSON.stringify(item.rightClickCommands);
      if (item.leftClickCommands.length > 0 && item.rightClickCommands.length > 0 && leftStr !== rightStr) {
        hasDualClickSplit = true;
      }

      for (const cmd of [...item.leftClickCommands, ...item.rightClickCommands]) {
        validateActionCommand(cmd, file.path, item.id, 'java', customGuiNames, bedrockMenuFiles, parsedWebhooks, issues);
      }
    }

    // Check paired Bedrock counterpart status
    let bedrockFile: string | null = null;
    let bedrockMode: MenuParityStatus['bedrockMode'] = 'auto-converted';
    let bedrockReady = true;

    if (file.kind === 'java-main' && zmenuGlobalEnabled && zmenuBedrockEnabled) {
      bedrockMode = 'zmenu-delegated';
    }

    if (parsed.bedrockMenu) {
      const targetKey = normalizeName(parsed.bedrockMenu.replace(/^bedrock_menus\//i, ''));
      const matched = bedrockMenuFiles.get(targetKey);
      if (!matched) {
        bedrockMode = 'missing';
        bedrockReady = false;
        issues.push({
          id: `${file.path}:bedrock_menu:missing`,
          severity: 'error',
          platform: 'bedrock',
          filePath: file.path,
          subject: 'bedrock_menu',
          message: `Declared bedrock_menu "${parsed.bedrockMenu}" was not found in the workspace.`,
          fixHint: `Create bedrock_menus/${targetKey}.yml or remove bedrock_menu to use auto-conversion.`
        });
      } else {
        bedrockFile = matched.path;
        bedrockMode = bedrockMode === 'zmenu-delegated' ? 'zmenu-delegated' : 'explicit';
      }
    } else if (hasDualClickSplit) {
      issues.push({
        id: `${file.path}:auto-convert-split`,
        severity: 'warning',
        platform: 'bedrock',
        filePath: file.path,
        subject: 'Bedrock Auto-Convert',
        message: 'No dedicated bedrock_menu is linked, and items have different left/right click commands. Bedrock will insert an extra ModalForm chooser.',
        fixHint: 'Click "Generate Bedrock Menu" in the Java <-> Bedrock tab for cleaner 1-tap Bedrock buttons.'
      });
    }

    const fileIssues = issues.slice(beforeErrs);
    const javaErrors = fileIssues.filter((i) => i.severity === 'error' && (i.platform === 'java' || i.platform === 'both')).length;
    const bedrockErrors = fileIssues.filter((i) => i.severity === 'error' && (i.platform === 'bedrock' || i.platform === 'both')).length;
    const fileWarnings = fileIssues.filter((i) => i.severity === 'warning').length;

    parity.push({
      javaFile: file.path,
      javaReady: javaErrors === 0,
      bedrockFile,
      bedrockMode,
      bedrockReady: bedrockReady && bedrockErrors === 0 && bedrockFormsEnabled,
      errors: javaErrors + bedrockErrors,
      warnings: fileWarnings
    });
  }

  // Validate Bedrock menus directly
  for (const file of files) {
    if (file.kind !== 'bedrock-main' && file.kind !== 'bedrock-custom') continue;
    let parsed: BedrockMenuConfig;
    try {
      parsed = parseBedrockMenu(yaml.load(file.rawYaml));
    } catch (err) {
      issues.push({
        id: `${file.path}:yaml`,
        severity: 'error',
        platform: 'bedrock',
        filePath: file.path,
        subject: 'YAML syntax',
        message: err instanceof Error ? err.message : 'Invalid YAML syntax',
        fixHint: 'Fix YAML indentation in this Bedrock menu file.'
      });
      continue;
    }

    if (parsed.formType === 'SIMPLE') {
      if (parsed.buttons.length === 0) {
        issues.push({
          id: `${file.path}:empty-buttons`,
          severity: 'warning',
          platform: 'bedrock',
          filePath: file.path,
          subject: 'buttons',
          message: 'SIMPLE form defines zero buttons.',
          fixHint: 'Add at least one action button so Bedrock players have an interactive choice.'
        });
      }
      for (const btn of parsed.buttons) {
        if ((btn.iconType === 'PATH' || btn.iconType === 'URL') && !btn.icon.trim()) {
          issues.push({
            id: `${file.path}:${btn.id}:icon`,
            severity: 'warning',
            platform: 'bedrock',
            filePath: file.path,
            subject: btn.id,
            message: `Button "${btn.id}" sets iconType ${btn.iconType} with an empty icon string.`,
            fixHint: 'Provide a Bedrock texture path/URL or switch iconType to NONE.'
          });
        }
        if (btn.usePermission && (!btn.permission.trim() || btn.permission === 'custom.permission')) {
          issues.push({
            id: `${file.path}:${btn.id}:perm`,
            severity: 'warning',
            platform: 'bedrock',
            filePath: file.path,
            subject: btn.id,
            message: `Button "${btn.id}" uses placeholder permission "${btn.permission}".`,
            fixHint: 'Set the actual staff/player permission node.'
          });
        }
        for (const cmd of [
          ...btn.actions,
          ...(btn.condition?.successActions ?? []),
          ...(btn.condition?.denyActions ?? [])
        ]) {
          validateActionCommand(cmd, file.path, btn.id, 'bedrock', customGuiNames, bedrockMenuFiles, parsedWebhooks, issues);
        }
      }
    } else if (parsed.formType === 'MODAL') {
      if (!parsed.modal) {
        issues.push({
          id: `${file.path}:missing-modal`,
          severity: 'error',
          platform: 'bedrock',
          filePath: file.path,
          subject: 'modal',
          message: 'formType is MODAL, but no modal section is configured.',
          fixHint: 'Add modal.button1, modal.button2, button1Actions, and button2Actions.'
        });
      } else {
        for (const cmd of [...parsed.modal.button1Actions, ...parsed.modal.button2Actions]) {
          validateActionCommand(cmd, file.path, 'modal', 'bedrock', customGuiNames, bedrockMenuFiles, parsedWebhooks, issues);
        }
      }
    } else if (parsed.formType === 'CUSTOM') {
      const elementIds = new Set(parsed.elements.map((e) => e.id));
      const nonLabelCount = parsed.elements.filter((e) => e.type !== 'LABEL').length;
      if (parsed.elements.length === 0) {
        issues.push({
          id: `${file.path}:no-elements`,
          severity: 'error',
          platform: 'bedrock',
          filePath: file.path,
          subject: 'elements',
          message: 'CUSTOM form requires at least one element.',
          fixHint: 'Add an input, dropdown, toggle, slider, or label under elements.'
        });
      }
      for (const cmd of parsed.submitActions) {
        const matches = cmd.matchAll(/\{input_([a-zA-Z0-9_-]+)\}/g);
        for (const m of matches) {
          const ref = m[1];
          const asIndex = Number(ref);
          const validById = elementIds.has(ref);
          const validByIdx = Number.isInteger(asIndex) && asIndex >= 0 && asIndex < nonLabelCount;
          if (!validById && !validByIdx) {
            issues.push({
              id: `${file.path}:input-ref:${ref}`,
              severity: 'error',
              platform: 'bedrock',
              filePath: file.path,
              subject: 'submitActions',
              message: `Token {input_${ref}} does not match any element id or non-label index in this CustomForm.`,
              fixHint: 'Rename the token to match an element id in elements.'
            });
          }
        }
        validateActionCommand(cmd, file.path, 'submitActions', 'bedrock', customGuiNames, bedrockMenuFiles, parsedWebhooks, issues);
      }
    }
  }

  // Validate webhooks
  for (const file of files) {
    if (file.kind !== 'webhook') continue;
    const base = normalizeName(file.path.split('/').pop() ?? file.path);
    const parsed = parsedWebhooks.get(base);
    if (!parsed) continue;
    if (parsed.enabled && !parsed.url.trim()) {
      const hasFallback = base === 'reports' && Boolean(fallbackReportWebhookUrl);
      if (!hasFallback) {
        issues.push({
          id: `${file.path}:empty-url`,
          severity: 'warning',
          platform: 'webhook',
          filePath: file.path,
          subject: 'url',
          message: `Webhook "${base}.yml" is enabled but url is empty.`,
          fixHint: base === 'reports'
            ? 'Paste a Discord webhook URL here or set reports.webhookUrl in config.yml.'
            : 'Paste your Discord webhook URL or disable enabled until configured.'
        });
      }
    }
    if (parsed.embeds.length > 10) {
      issues.push({
        id: `${file.path}:embed-limit`,
        severity: 'error',
        platform: 'webhook',
        filePath: file.path,
        subject: 'embeds',
        message: 'Discord allows at most 10 embeds per webhook message.',
        fixHint: 'Reduce embeds to 10 or fewer.'
      });
    }
    for (const [idx, embed] of parsed.embeds.entries()) {
      if (embed.fields.length > 25) {
        issues.push({
          id: `${file.path}:embed-${idx}:fields`,
          severity: 'error',
          platform: 'webhook',
          filePath: file.path,
          subject: `embeds[${idx}].fields`,
          message: 'Discord allows at most 25 fields per embed.',
          fixHint: 'Remove extra fields.'
        });
      }
      if (!/^#?[0-9a-fA-F]{6}$/.test(embed.color.trim())) {
        issues.push({
          id: `${file.path}:embed-${idx}:color`,
          severity: 'warning',
          platform: 'webhook',
          filePath: file.path,
          subject: `embeds[${idx}].color`,
          message: `Embed color "${embed.color}" should be a 6-digit #RRGGBB hex string.`,
          fixHint: 'Use standard #RRGGBB format, e.g. #FF1744.'
        });
      }
    }
  }

  return {
    issues,
    parity,
    errorCount: issues.filter((i) => i.severity === 'error').length,
    warningCount: issues.filter((i) => i.severity === 'warning').length,
    javaReadyCount: parity.filter((p) => p.javaReady).length,
    bedrockReadyCount: parity.filter((p) => p.bedrockReady).length
  };
}

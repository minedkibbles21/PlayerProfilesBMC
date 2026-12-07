import yaml from 'js-yaml';
import type {
  BedrockButtonSpec,
  BedrockConditionSpec,
  BedrockElementSpec,
  BedrockFormType,
  BedrockIconType,
  BedrockMenuConfig,
  JavaMenuConfig,
  JavaMenuItem,
  WebhookConfigSpec,
  WebhookEmbedSpec
} from '../types/studio';

function asRecord(value: unknown): Record<string, unknown> {
  return value && typeof value === 'object' && !Array.isArray(value)
    ? (value as Record<string, unknown>)
    : {};
}

function asStringArray(value: unknown): string[] {
  if (!Array.isArray(value)) return [];
  return value.map((v) => String(v ?? ''));
}

function asNumberArray(value: unknown): number[] {
  if (typeof value === 'number') return [value];
  if (!Array.isArray(value)) return [];
  return value.map((v) => Number(v)).filter((n) => !Number.isNaN(n));
}

export function parseJavaMenu(raw: unknown): JavaMenuConfig {
  const root = asRecord(raw);
  const fill = asRecord(root.fillItems);
  const itemsObj = asRecord(root.items);

  const items: JavaMenuItem[] = Object.entries(itemsObj).map(([id, entry]) => {
    const rec = asRecord(entry);
    return {
      id,
      type: String(rec.type ?? 'DUMMY'),
      material: String(rec.material ?? 'STONE'),
      amount: Number(rec.amount ?? 1),
      name: String(rec.name ?? `&f${id}`),
      slots: asNumberArray(rec.slots ?? rec.slot),
      glowing: Boolean(rec.glowing ?? false),
      hideAttributes: Boolean(rec.hideAttributes ?? false),
      customModelData: Number(rec.customModelData ?? 0),
      itemModel: typeof rec.itemModel === 'string' && rec.itemModel.trim() ? rec.itemModel : undefined,
      onlyOwner: Boolean(rec.onlyOwner ?? false),
      onlyVisitor: Boolean(rec.onlyVisitor ?? false),
      usePermission: Boolean(rec.usePermission ?? false),
      permission: String(rec.permission ?? 'custom.permission'),
      priority: typeof rec.priority === 'number' ? rec.priority : undefined,
      lore: asStringArray(rec.lore),
      leftClickCommands: asStringArray(rec.leftClickCommands),
      rightClickCommands: asStringArray(rec.rightClickCommands)
    };
  });

  return {
    title: String(root.title ?? 'Profile'),
    size: Number(root.size ?? 54),
    bedrockMenu: typeof root.bedrock_menu === 'string' && root.bedrock_menu.trim() ? root.bedrock_menu : undefined,
    fillItems: {
      enabled: fill.enabled !== false,
      material: String(fill.material ?? 'BLACK_STAINED_GLASS_PANE'),
      name: String(fill.name ?? '&f'),
      lore: asStringArray(fill.lore),
      customModelData: Number(fill.customModelData ?? 0),
      itemModel: typeof fill.itemModel === 'string' && fill.itemModel.trim() ? fill.itemModel : undefined
    },
    items
  };
}

export function serializeJavaMenu(menu: JavaMenuConfig): string {
  const itemsRecord: Record<string, unknown> = {};
  for (const item of menu.items) {
    itemsRecord[item.id] = {
      ...(item.type && item.type !== 'DUMMY' ? { type: item.type } : {}),
      material: item.material,
      ...(item.amount !== 1 ? { amount: item.amount } : {}),
      name: item.name,
      slots: item.slots,
      glowing: item.glowing,
      hideAttributes: item.hideAttributes,
      customModelData: item.customModelData,
      ...(item.itemModel ? { itemModel: item.itemModel } : {}),
      onlyOwner: item.onlyOwner,
      onlyVisitor: item.onlyVisitor,
      usePermission: item.usePermission,
      permission: item.permission,
      ...(item.priority !== undefined ? { priority: item.priority } : {}),
      lore: item.lore,
      ...(item.leftClickCommands.length > 0 ? { leftClickCommands: item.leftClickCommands } : {}),
      ...(item.rightClickCommands.length > 0 ? { rightClickCommands: item.rightClickCommands } : {})
    };
  }

  return yaml.dump(
    {
      title: menu.title,
      size: menu.size,
      ...(menu.bedrockMenu ? { bedrock_menu: menu.bedrockMenu } : {}),
      fillItems: {
        enabled: menu.fillItems.enabled,
        material: menu.fillItems.material,
        name: menu.fillItems.name,
        lore: menu.fillItems.lore,
        ...(menu.fillItems.customModelData ? { customModelData: menu.fillItems.customModelData } : {}),
        ...(menu.fillItems.itemModel ? { itemModel: menu.fillItems.itemModel } : {})
      },
      items: itemsRecord
    },
    { lineWidth: 110, noRefs: true }
  );
}

export function parseBedrockMenu(raw: unknown): BedrockMenuConfig {
  const root = asRecord(raw);
  const rawType = String(root.formType ?? 'SIMPLE').trim().toUpperCase();
  const formType: BedrockFormType = rawType === 'MODAL' || rawType === 'CUSTOM' ? rawType : 'SIMPLE';

  const contentVal = root.content;
  const content = Array.isArray(contentVal) ? contentVal.map((v) => String(v ?? '')).join('\n') : String(contentVal ?? '');

  const buttonsObj = asRecord(root.buttons);
  const buttons: BedrockButtonSpec[] = Object.entries(buttonsObj)
    .map(([id, entry]) => {
      const rec = asRecord(entry);
      const iconTypeRaw = String(rec.iconType ?? 'NONE').trim().toUpperCase();
      const iconType: BedrockIconType = iconTypeRaw === 'URL' || iconTypeRaw === 'PATH' ? iconTypeRaw : 'NONE';
      const condRaw = asRecord(rec.condition);
      const condition: BedrockConditionSpec | undefined = rec.condition
        ? {
            permission: typeof condRaw.permission === 'string' ? condRaw.permission : undefined,
            zmenuRequired: typeof condRaw.zmenuRequired === 'boolean' ? condRaw.zmenuRequired : undefined,
            targetLockedRequired: typeof condRaw.targetLockedRequired === 'boolean' ? condRaw.targetLockedRequired : undefined,
            successActions: asStringArray(condRaw.successActions),
            denyActions: asStringArray(condRaw.denyActions)
          }
        : undefined;
      return {
        id,
        text: String(rec.text ?? id),
        iconType,
        icon: String(rec.icon ?? ''),
        onlyOwner: Boolean(rec.onlyOwner ?? false),
        onlyVisitor: Boolean(rec.onlyVisitor ?? false),
        usePermission: Boolean(rec.usePermission ?? false),
        permission: String(rec.permission ?? 'custom.permission'),
        priority: Number(rec.priority ?? 100),
        actions: asStringArray(rec.actions),
        condition
      };
    })
    .sort((a, b) => a.priority - b.priority);

  const modalRec = asRecord(root.modal);
  const modal = root.modal
    ? {
        button1: String(modalRec.button1 ?? 'Confirm'),
        button2: String(modalRec.button2 ?? 'Cancel'),
        button1Actions: asStringArray(modalRec.button1Actions),
        button2Actions: asStringArray(modalRec.button2Actions)
      }
    : undefined;

  const elementsRaw = Array.isArray(root.elements) ? root.elements : [];
  const elements: BedrockElementSpec[] = elementsRaw.map((item, idx) => {
    const rec = asRecord(item);
    const t = String(rec.type ?? 'INPUT').trim().toUpperCase();
    const type = (['DROPDOWN', 'INPUT', 'TOGGLE', 'SLIDER', 'LABEL'].includes(t) ? t : 'INPUT') as BedrockElementSpec['type'];
    return {
      id: String(rec.id ?? `field_${idx}`),
      type,
      label: String(rec.label ?? ''),
      placeholder: String(rec.placeholder ?? ''),
      defaultValue: String(rec.default ?? rec.defaultValue ?? ''),
      options: asStringArray(rec.options),
      min: Number(rec.min ?? 0),
      max: Number(rec.max ?? 100),
      step: Number(rec.step ?? 1)
    };
  });

  return {
    formType,
    title: String(root.title ?? 'Profile'),
    content,
    showAvatarHeader: Boolean(root.showAvatarHeader ?? false),
    buttons,
    modal,
    elements,
    submitActions: asStringArray(root.submitActions)
  };
}

export function parseWebhookConfig(raw: unknown): WebhookConfigSpec {
  const root = asRecord(raw);
  const embedsList = Array.isArray(root.embeds) ? root.embeds : [];
  const embeds: WebhookEmbedSpec[] = embedsList.map((entry) => {
    const rec = asRecord(entry);
    const fieldsList = Array.isArray(rec.fields) ? rec.fields : [];
    return {
      title: String(rec.title ?? ''),
      description: String(rec.description ?? ''),
      color: String(rec.color ?? '#00E5FF'),
      thumbnailUrl: String(rec.thumbnailUrl ?? ''),
      imageUrl: String(rec.imageUrl ?? ''),
      footer: String(rec.footer ?? ''),
      timestamp: rec.timestamp !== false,
      fields: fieldsList.map((f) => {
        const fRec = asRecord(f);
        return {
          name: String(fRec.name ?? ''),
          value: String(fRec.value ?? ''),
          inline: Boolean(fRec.inline ?? false)
        };
      })
    };
  });

  return {
    enabled: Boolean(root.enabled ?? false),
    url: String(root.url ?? ''),
    username: String(root.username ?? 'BMCProfile'),
    avatarUrl: String(root.avatarUrl ?? ''),
    content: String(root.content ?? ''),
    embeds
  };
}

export function serializeWebhookConfig(hook: WebhookConfigSpec): string {
  return yaml.dump(
    {
      enabled: hook.enabled,
      url: hook.url,
      username: hook.username,
      avatarUrl: hook.avatarUrl,
      content: hook.content,
      embeds: hook.embeds.map((e) => ({
        title: e.title,
        description: e.description,
        color: e.color,
        thumbnailUrl: e.thumbnailUrl,
        imageUrl: e.imageUrl,
        footer: e.footer,
        timestamp: e.timestamp,
        fields: e.fields
      }))
    },
    { lineWidth: 110, noRefs: true }
  );
}

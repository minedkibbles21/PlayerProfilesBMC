import yaml from 'js-yaml';
import type { BedrockButtonSpec, BedrockMenuConfig, JavaMenuConfig, JavaMenuItem } from '../types/studio';

const EQUIPMENT_TYPES = new Set([
  'HELMET',
  'CHESTPLATE',
  'LEGGINGS',
  'BOOTS',
  'MAIN_HAND',
  'OFF_HAND'
]);

function isEquipmentItem(typeRaw: string): boolean {
  const norm = typeRaw.trim().toUpperCase().replaceAll(' ', '_').replaceAll('-', '_');
  return EQUIPMENT_TYPES.has(norm) || norm.startsWith('SLOT;') || norm.startsWith('SLOT_');
}

function mapMaterialToBedrockIcon(material: string): { iconType: 'PATH' | 'URL' | 'NONE'; icon: string } {
  const clean = material.trim().toUpperCase();
  if (clean.startsWith('HEAD;')) {
    return { iconType: 'URL', icon: 'https://mc-heads.net/avatar/{target}/64.png' };
  }
  if (clean === 'REDSTONE') return { iconType: 'PATH', icon: 'textures/items/redstone_dust' };
  if (clean === 'EMERALD') return { iconType: 'PATH', icon: 'textures/items/emerald' };
  if (clean === 'SUNFLOWER' || clean === 'GOLD_INGOT') return { iconType: 'PATH', icon: 'textures/items/gold_ingot' };
  if (clean === 'RED_DYE') return { iconType: 'PATH', icon: 'textures/items/dye_powder_red' };
  if (clean === 'NETHER_STAR') return { iconType: 'PATH', icon: 'textures/items/nether_star' };
  if (clean === 'DIAMOND_AXE') return { iconType: 'PATH', icon: 'textures/items/diamond_axe' };
  if (clean === 'DIAMOND_SWORD') return { iconType: 'PATH', icon: 'textures/items/diamond_sword' };
  if (clean === 'GOLDEN_BOOTS') return { iconType: 'PATH', icon: 'textures/items/gold_boots' };
  if (clean === 'PAPER') return { iconType: 'PATH', icon: 'textures/items/paper' };
  if (clean === 'CHEST') return { iconType: 'PATH', icon: 'textures/blocks/chest_front' };
  return { iconType: 'NONE', icon: '' };
}

function resolveAutoButtonActions(item: JavaMenuItem): string[] {
  const left = item.leftClickCommands;
  const right = item.rightClickCommands;
  if (left.length > 0 && right.length > 0 && JSON.stringify(left) !== JSON.stringify(right)) {
    return [
      `# Note: distinct left/right clicks split at runtime via ModalForm on auto-conversion`,
      ...left
    ];
  }
  return left.length > 0 ? [...left] : [...right];
}

/**
 * Mirrors BedrockFormRenderer.openConvertedForm(...) so developers can preview
 * or materialize an editable Bedrock Form directly from a Java GUI config.
 */
export function autoConvertJavaToBedrock(javaMenu: JavaMenuConfig): BedrockMenuConfig {
  const headerLines: string[] = [];
  let hasEquipment = false;
  const buttons: BedrockButtonSpec[] = [];
  let priority = 1;

  for (const item of javaMenu.items) {
    if (isEquipmentItem(item.type)) {
      hasEquipment = true;
      continue;
    }
    if (item.material.toUpperCase().startsWith('HEAD;') && item.lore.length > 0) {
      for (const line of item.lore) {
        if (line.trim()) headerLines.push(line);
      }
    }
    const hasClicks = item.leftClickCommands.length > 0 || item.rightClickCommands.length > 0;
    if (!hasClicks) continue;

    const icon = mapMaterialToBedrockIcon(item.material);
    buttons.push({
      id: item.id,
      text: `${item.name}\n&7${item.lore[0]?.trim() || 'Tap to run action'}`,
      iconType: icon.iconType,
      icon: icon.icon,
      onlyOwner: item.onlyOwner,
      onlyVisitor: item.onlyVisitor,
      usePermission: item.usePermission,
      permission: item.permission,
      priority: priority++,
      actions: resolveAutoButtonActions(item)
    });
  }

  if (hasEquipment) {
    buttons.unshift({
      id: 'equipment',
      text: '&e&lArmor & Held Items\n&7View gear details & custom textures',
      iconType: 'PATH',
      icon: 'textures/items/diamond_chestplate',
      onlyOwner: false,
      onlyVisitor: false,
      usePermission: false,
      permission: 'custom.permission',
      priority: 0,
      actions: ['[BEDROCKFORM] equipment']
    });
  }

  return {
    formType: 'SIMPLE',
    title: javaMenu.title,
    content: headerLines.join('\n'),
    showAvatarHeader: false,
    buttons,
    elements: [],
    submitActions: []
  };
}

export function serializeBedrockMenuYaml(menu: BedrockMenuConfig): string {
  const obj: Record<string, unknown> = {
    formType: menu.formType,
    title: menu.title,
    showAvatarHeader: menu.showAvatarHeader,
    content: menu.content ? menu.content.split('\n') : []
  };

  if (menu.formType === 'SIMPLE') {
    const buttonMap: Record<string, unknown> = {};
    for (const btn of menu.buttons) {
      buttonMap[btn.id] = {
        text: btn.text,
        iconType: btn.iconType,
        ...(btn.icon ? { icon: btn.icon } : {}),
        ...(btn.onlyOwner ? { onlyOwner: true } : {}),
        ...(btn.onlyVisitor ? { onlyVisitor: true } : {}),
        ...(btn.usePermission ? { usePermission: true, permission: btn.permission } : {}),
        priority: btn.priority,
        actions: btn.actions
      };
    }
    obj.buttons = buttonMap;
  } else if (menu.formType === 'MODAL' && menu.modal) {
    obj.modal = {
      button1: menu.modal.button1,
      button2: menu.modal.button2,
      button1Actions: menu.modal.button1Actions,
      button2Actions: menu.modal.button2Actions
    };
  } else if (menu.formType === 'CUSTOM') {
    obj.elements = menu.elements.map((el) => ({
      id: el.id,
      type: el.type,
      label: el.label,
      ...(el.placeholder ? { placeholder: el.placeholder } : {}),
      ...(el.defaultValue ? { default: el.defaultValue } : {}),
      ...(el.type === 'DROPDOWN' ? { options: el.options } : {}),
      ...(el.type === 'SLIDER' ? { min: el.min, max: el.max, step: el.step } : {})
    }));
    obj.submitActions = menu.submitActions;
  }

  return yaml.dump(obj, { lineWidth: 110, noRefs: true });
}

import { useMemo, useState } from 'react';
import yaml from 'js-yaml';
import type {
  JavaMenuConfig,
  JavaMenuItem,
  MockContext,
  ValidationIssue,
  ViewerRole,
  WorkspaceFile
} from '../types/studio';
import { parseJavaMenu, serializeJavaMenu } from '../utils/yamlParsers';
import { stripMinecraftColors, replacePlaceholders } from '../utils/mcText';
import { McFormattedLine } from './McFormattedLine';
import { McItemSprite } from './McItemSprite';

interface ChestGridStudioProps {
  file: WorkspaceFile;
  bedrockMenuPaths: string[];
  customGuiNames: string[];
  webhookNames: string[];
  context: MockContext;
  issues: ValidationIssue[];
  onUpdateYaml: (path: string, newYaml: string, announcement?: string) => void;
  onJumpToFile: (path: string) => void;
}

const ACTION_TEMPLATES: Array<{ label: string; snippet: string }> = [
  { label: 'Open Custom GUI', snippet: '[OPENGUIMENU] punish-gui' },
  { label: 'Open Bedrock Menu', snippet: '[BEDROCKMENU] punish-bedrock.yml' },
  { label: 'Built-in Bedrock Form', snippet: '[BEDROCKFORM] report' },
  { label: 'Open zMenu', snippet: '[ZMENU] profile {player}' },
  { label: 'Dispatch Webhook', snippet: '[WEBHOOK] punishments Moderated {target}' },
  { label: 'Console Command', snippet: '[CONSOLE] kick {target}' },
  { label: 'Player Command', snippet: '[PLAYER] tpa {target}' },
  { label: 'Close Inventory', snippet: '[CLOSE]' }
];

const EQUIP_SLOT_LABELS = new Set([
  'HELMET',
  'CHESTPLATE',
  'LEGGINGS',
  'BOOTS',
  'MAIN_HAND',
  'OFF_HAND'
]);

export function ChestGridStudio({
  file,
  bedrockMenuPaths,
  customGuiNames,
  webhookNames,
  context,
  issues,
  onUpdateYaml,
  onJumpToFile
}: ChestGridStudioProps) {
  const [viewerRole, setViewerRole] = useState<ViewerRole>('visitor');
  const [showFillItems, setShowFillItems] = useState(true);
  const [simulateGeared, setSimulateGeared] = useState(false);
  const [selectedSlot, setSelectedSlot] = useState<number>(4);
  const [hoveredSlot, setHoveredSlot] = useState<number | null>(null);
  const [rawMode, setRawMode] = useState(false);

  const { menu, parseError } = useMemo(() => {
    try {
      const loaded = yaml.load(file.rawYaml);
      return { menu: parseJavaMenu(loaded), parseError: null };
    } catch (err) {
      return {
        menu: null,
        parseError: err instanceof Error ? err.message : 'Invalid YAML syntax'
      };
    }
  }, [file.rawYaml]);

  const slotItemMap = useMemo(() => {
    const map = new Map<number, JavaMenuItem>();
    if (!menu) return map;

    const visible = menu.items.filter((item) => {
      if (item.onlyOwner && viewerRole !== 'owner') return false;
      if (item.onlyVisitor && viewerRole === 'owner') return false;
      if (item.usePermission && viewerRole !== 'staff') return false;
      return true;
    });

    for (const item of visible) {
      for (const s of item.slots) {
        if (s >= 0 && s < menu.size) {
          map.set(s, item);
        }
      }
    }
    return map;
  }, [menu, viewerRole]);

  const selectedItem = slotItemMap.get(selectedSlot) ?? null;
  const tooltipSlot = hoveredSlot ?? selectedSlot;
  const tooltipItem = slotItemMap.get(tooltipSlot) ?? null;

  const updateMenu = (nextMenu: JavaMenuConfig, note?: string) => {
    onUpdateYaml(file.path, serializeJavaMenu(nextMenu), note);
  };

  const updateSelectedItem = (patch: Partial<JavaMenuItem>, note?: string) => {
    if (!menu || !selectedItem) return;
    const nextItems = menu.items.map((it) => (it.id === selectedItem.id ? { ...it, ...patch } : it));
    updateMenu({ ...menu, items: nextItems }, note);
  };

  const addItemAtSelectedSlot = () => {
    if (!menu) return;
    const baseName = `slot${selectedSlot}Item`;
    let candidate = baseName;
    let suffix = 1;
    while (menu.items.some((i) => i.id === candidate)) {
      candidate = `${baseName}_${suffix++}`;
    }
    const created: JavaMenuItem = {
      id: candidate,
      type: 'DUMMY',
      material: 'EMERALD',
      amount: 1,
      name: `&aNew Item (${selectedSlot})`,
      slots: [selectedSlot],
      glowing: false,
      hideAttributes: true,
      customModelData: 0,
      onlyOwner: false,
      onlyVisitor: false,
      usePermission: false,
      permission: 'custom.permission',
      lore: ['&7Edit this item in the inspector.'],
      leftClickCommands: [],
      rightClickCommands: []
    };
    updateMenu({ ...menu, items: [...menu.items, created] }, `Added ${candidate} at slot ${selectedSlot}.`);
  };

  const removeSelectedItem = () => {
    if (!menu || !selectedItem) return;
    const removedId = selectedItem.id;
    updateMenu(
      { ...menu, items: menu.items.filter((i) => i.id !== removedId) },
      `Removed item ${removedId}.`
    );
  };

  const fileIssues = issues.filter((i) => i.filePath === file.path);

  if (parseError || !menu) {
    return (
      <section className="workbench-panel" aria-label="YAML parse error state">
        <div className="panel-head">
          <h2>Unable to parse {file.path}</h2>
          <button
            type="button"
            className="btn"
            aria-pressed={rawMode}
            onClick={() => setRawMode((v) => !v)}
          >
            {rawMode ? 'Hide raw YAML' : 'Edit raw YAML'}
          </button>
        </div>
        <p className="state-banner state-banner--bad" role="alert">
          YAML parse error: {parseError}
        </p>
        <label htmlFor="broken-yaml-editor" className="field-label">
          Raw YAML source
        </label>
        <textarea
          id="broken-yaml-editor"
          className="code-editor"
          value={file.rawYaml}
          onChange={(e) => onUpdateYaml(file.path, e.target.value)}
          spellCheck={false}
        />
      </section>
    );
  }

  const slotCount = [9, 18, 27, 36, 45, 54].includes(menu.size) ? menu.size : 54;
  const rows = Math.ceil(slotCount / 9);
  const bedrockChoices = bedrockMenuPaths.map((p) => p.replace(/^bedrock_menus\//i, ''));

  return (
    <div className="workbench-split">
      <section className="workbench-panel" aria-label="Chest grid editor">
        <div className="panel-head">
          <div>
            <h2>{file.path}</h2>
            <p className="panel-meta">
              <span className="mono">{slotItemMap.size}</span> active slots across{' '}
              <span className="mono">{rows}x9</span> grid
              {fileIssues.length > 0 ? ` | ${fileIssues.length} validation checks` : ' | Parity checks clean'}
            </p>
          </div>
          <div className="panel-actions">
            <button
              type="button"
              className="btn"
              aria-pressed={simulateGeared}
              onClick={() => setSimulateGeared((v) => !v)}
            >
              {simulateGeared ? 'Empty gear slots' : 'Simulate equipped gear'}
            </button>
            <button
              type="button"
              className="btn"
              aria-pressed={showFillItems}
              onClick={() => setShowFillItems((v) => !v)}
            >
              {showFillItems ? 'Hide fill panes' : 'Show fill panes'}
            </button>
            <button
              type="button"
              className="btn"
              aria-pressed={rawMode}
              onClick={() => setRawMode((v) => !v)}
            >
              {rawMode ? 'Visual grid' : 'Raw YAML'}
            </button>
          </div>
        </div>

        <div className="meta-strip">
          <div className="field-inline">
            <label htmlFor="java-menu-title" className="field-label">
              Menu title
            </label>
            <input
              id="java-menu-title"
              type="text"
              className="input mono"
              value={menu.title}
              onChange={(e) => updateMenu({ ...menu, title: e.target.value })}
            />
          </div>

          <div className="field-inline field-inline--narrow">
            <label htmlFor="java-menu-size" className="field-label">
              Size
            </label>
            <select
              id="java-menu-size"
              className="select mono"
              value={menu.size}
              onChange={(e) => updateMenu({ ...menu, size: Number(e.target.value) })}
            >
              {[9, 18, 27, 36, 45, 54].map((s) => (
                <option key={s} value={s}>
                  {s} ({s / 9} rows)
                </option>
              ))}
            </select>
          </div>

          <div className="field-inline">
            <label htmlFor="java-bedrock-link" className="field-label">
              Bedrock counterpart
            </label>
            <div className="inline-row">
              <select
                id="java-bedrock-link"
                className="select mono"
                value={menu.bedrockMenu ?? ''}
                onChange={(e) =>
                  updateMenu(
                    { ...menu, bedrockMenu: e.target.value || undefined },
                    e.target.value ? `Linked bedrock_menu to ${e.target.value}.` : 'Switched to Bedrock auto-convert.'
                  )
                }
              >
                <option value="">(Auto-convert from Java menu)</option>
                {bedrockChoices.map((choice) => (
                  <option key={choice} value={choice}>
                    {choice}
                  </option>
                ))}
              </select>
              {menu.bedrockMenu && (
                <button
                  type="button"
                  className="btn"
                  onClick={() => {
                    const match = bedrockMenuPaths.find(
                      (p) => p === menu.bedrockMenu || p === `bedrock_menus/${menu.bedrockMenu}`
                    );
                    if (match) onJumpToFile(match);
                  }}
                >
                  Open Bedrock
                </button>
              )}
            </div>
          </div>
        </div>

        <div className="perspective-bar">
          <span className="field-label">Viewer perspective:</span>
          <div className="seg-group" role="group" aria-label="Viewer perspective filter">
            {(
              [
                ['visitor', 'Visitor'],
                ['owner', 'Profile owner'],
                ['staff', 'Staff permissions']
              ] as Array<[ViewerRole, string]>
            ).map(([roleKey, roleLabel]) => (
              <button
                key={roleKey}
                type="button"
                className="seg-btn"
                aria-pressed={viewerRole === roleKey}
                onClick={() => setViewerRole(roleKey)}
              >
                {roleLabel}
              </button>
            ))}
          </div>
        </div>

        {rawMode ? (
          <div className="raw-yaml-wrap">
            <label htmlFor="java-raw-yaml" className="field-label">
              Direct YAML editor ({file.path})
            </label>
            <textarea
              id="java-raw-yaml"
              className="code-editor code-editor--tall"
              value={file.rawYaml}
              onChange={(e) => onUpdateYaml(file.path, e.target.value)}
              spellCheck={false}
            />
          </div>
        ) : (
          <div className="chest-stage">
            <div className="mc-chest-panel" aria-label="Minecraft chest inventory preview">
              <div className="mc-gui-head">
                <div className="mc-gui-head__plate">
                  <McFormattedLine text={menu.title} context={context} defaultColor="#e2e2e5" />
                </div>
                <span className="mc-gui-head__kind mono">{rows}x9 Java GUI</span>
              </div>
              <div className="mc-chest-grid" role="grid" aria-label="Inventory slots">
                {Array.from({ length: slotCount }, (_, slotIdx) => {
                  const item = slotItemMap.get(slotIdx);
                  const isFill = !item && menu.fillItems.enabled && showFillItems;
                  const isSelected = selectedSlot === slotIdx;
                  const isEquip = item ? EQUIP_SLOT_LABELS.has(item.type.toUpperCase()) : false;
                  const spriteMaterial =
                    item
                      ? simulateGeared && isEquip
                        ? item.type
                        : item.material
                      : isFill
                        ? menu.fillItems.material
                        : '';
                  const ariaTitle = item
                    ? stripMinecraftColors(replacePlaceholders(item.name, context))
                    : isFill
                      ? 'Filler pane'
                      : 'Empty slot';

                  return (
                    <button
                      key={slotIdx}
                      type="button"
                      className={[
                        'mc-slot',
                        item ? 'mc-slot--occupied' : '',
                        isFill ? 'mc-slot--fill' : '',
                        item?.glowing ? 'mc-slot--glow' : '',
                        isEquip ? 'mc-slot--equip' : '',
                        isSelected ? 'mc-slot--selected' : ''
                      ]
                        .filter(Boolean)
                        .join(' ')}
                      aria-label={`Slot ${slotIdx}: ${ariaTitle}`}
                      aria-pressed={isSelected}
                      onClick={() => setSelectedSlot(slotIdx)}
                      onMouseEnter={() => setHoveredSlot(slotIdx)}
                      onMouseLeave={() => setHoveredSlot(null)}
                      onFocus={() => setHoveredSlot(slotIdx)}
                      onBlur={() => setHoveredSlot(null)}
                    >
                      <span className="mc-slot__idx mono">{slotIdx}</span>
                      {spriteMaterial && (
                        <McItemSprite
                          material={spriteMaterial}
                          itemType={simulateGeared && isEquip && item ? item.type : 'DUMMY'}
                          size={30}
                        />
                      )}
                    </button>
                  );
                })}
              </div>
            </div>

            <div className="tooltip-card" aria-label="Live Minecraft tooltip preview">
              <div className="tooltip-head">
                <span>Slot {tooltipSlot} preview</span>
                {tooltipItem?.itemModel && (
                  <span className="chip chip--cool mono">{tooltipItem.itemModel}</span>
                )}
              </div>
              {tooltipItem ? (
                <div className="mc-tooltip">
                  <div className="mc-tooltip__header">
                    <McItemSprite
                      material={
                        simulateGeared && EQUIP_SLOT_LABELS.has(tooltipItem.type.toUpperCase())
                          ? tooltipItem.type
                          : tooltipItem.material
                      }
                      itemType={tooltipItem.type}
                      size={22}
                    />
                    <div className="mc-tooltip__name">
                      <McFormattedLine text={tooltipItem.name} context={context} />
                    </div>
                  </div>
                  {tooltipItem.lore.map((line, i) => (
                    <div key={i} className="mc-tooltip__lore">
                      <McFormattedLine text={line} context={context} defaultColor="#aaaaaa" />
                    </div>
                  ))}
                  {(tooltipItem.leftClickCommands.length > 0 || tooltipItem.rightClickCommands.length > 0) && (
                    <div className="mc-tooltip__actions mono">
                      {tooltipItem.leftClickCommands.length > 0 && (
                        <div>L: {tooltipItem.leftClickCommands[0]}</div>
                      )}
                      {tooltipItem.rightClickCommands.length > 0 && (
                        <div>R: {tooltipItem.rightClickCommands[0]}</div>
                      )}
                    </div>
                  )}
                </div>
              ) : (
                <p className="empty-note">
                  {menu.fillItems.enabled && showFillItems
                    ? `Filler pane (${menu.fillItems.material}). Select any empty slot and click Add Item to place a control here.`
                    : 'Empty slot. Click Add Item below to bind a button or gear slot.'}
                </p>
              )}
            </div>
          </div>
        )}
      </section>

      <aside className="workbench-panel workbench-inspector" aria-label="Item inspector">
        <div className="panel-head">
          <h2>Slot {selectedSlot} inspector</h2>
          {selectedItem ? (
            <button type="button" className="btn" onClick={removeSelectedItem}>
              Delete item
            </button>
          ) : (
            <button type="button" className="btn btn--primary" onClick={addItemAtSelectedSlot}>
              Add item here
            </button>
          )}
        </div>

        {!selectedItem ? (
          <div className="empty-state">
            <p className="empty-state__title">No item assigned to slot {selectedSlot}</p>
            <p className="panel-meta">
              Slots without a defined item render {menu.fillItems.enabled ? menu.fillItems.material : 'air'} at
              runtime.
            </p>
            <button type="button" className="btn btn--primary" onClick={addItemAtSelectedSlot}>
              Create item at slot {selectedSlot}
            </button>
          </div>
        ) : (
          <div className="inspector-form">
            <div className="form-grid-2">
              <div>
                <label htmlFor="item-id" className="field-label">
                  Config key
                </label>
                <input
                  id="item-id"
                  type="text"
                  className="input mono"
                  value={selectedItem.id}
                  readOnly
                />
              </div>
              <div>
                <label htmlFor="item-type" className="field-label">
                  Type
                </label>
                <select
                  id="item-type"
                  className="select mono"
                  value={selectedItem.type}
                  onChange={(e) => updateSelectedItem({ type: e.target.value })}
                >
                  {['DUMMY', 'HELMET', 'CHESTPLATE', 'LEGGINGS', 'BOOTS', 'MAIN_HAND', 'OFF_HAND'].map(
                    (t) => (
                      <option key={t} value={t}>
                        {t}
                      </option>
                    )
                  )}
                </select>
              </div>
            </div>

            <div>
              <label htmlFor="item-name" className="field-label">
                Display name
              </label>
              <input
                id="item-name"
                type="text"
                className="input mono"
                value={selectedItem.name}
                onChange={(e) => updateSelectedItem({ name: e.target.value })}
              />
            </div>

            <div className="form-grid-2">
              <div>
                <label htmlFor="item-material" className="field-label">
                  Material
                </label>
                <input
                  id="item-material"
                  type="text"
                  className="input mono"
                  value={selectedItem.material}
                  onChange={(e) => updateSelectedItem({ material: e.target.value })}
                />
              </div>
              <div>
                <label htmlFor="item-slots" className="field-label">
                  Slots (comma list)
                </label>
                <input
                  id="item-slots"
                  type="text"
                  className="input mono"
                  value={selectedItem.slots.join(', ')}
                  onChange={(e) => {
                    const parsed = e.target.value
                      .split(',')
                      .map((s) => Number.parseInt(s.trim(), 10))
                      .filter((n) => !Number.isNaN(n));
                    updateSelectedItem({ slots: parsed });
                  }}
                />
              </div>
            </div>

            <div className="form-grid-2">
              <div>
                <label htmlFor="item-cmd" className="field-label">
                  customModelData
                </label>
                <input
                  id="item-cmd"
                  type="number"
                  className="input mono"
                  value={selectedItem.customModelData}
                  onChange={(e) =>
                    updateSelectedItem({ customModelData: Number.parseInt(e.target.value || '0', 10) || 0 })
                  }
                />
              </div>
              <div>
                <label htmlFor="item-model" className="field-label">
                  26.3 itemModel
                </label>
                <input
                  id="item-model"
                  type="text"
                  className="input mono"
                  placeholder="bendersmc:icons/profile"
                  value={selectedItem.itemModel ?? ''}
                  onChange={(e) =>
                    updateSelectedItem({ itemModel: e.target.value.trim() || undefined })
                  }
                />
              </div>
            </div>

            <div className="checkbox-row">
              <label className="check-label">
                <input
                  type="checkbox"
                  checked={selectedItem.glowing}
                  onChange={(e) => updateSelectedItem({ glowing: e.target.checked })}
                />
                Glowing
              </label>
              <label className="check-label">
                <input
                  type="checkbox"
                  checked={selectedItem.onlyOwner}
                  onChange={(e) => updateSelectedItem({ onlyOwner: e.target.checked })}
                />
                onlyOwner
              </label>
              <label className="check-label">
                <input
                  type="checkbox"
                  checked={selectedItem.onlyVisitor}
                  onChange={(e) => updateSelectedItem({ onlyVisitor: e.target.checked })}
                />
                onlyVisitor
              </label>
              <label className="check-label">
                <input
                  type="checkbox"
                  checked={selectedItem.usePermission}
                  onChange={(e) => updateSelectedItem({ usePermission: e.target.checked })}
                />
                usePermission
              </label>
            </div>

            {selectedItem.usePermission && (
              <div>
                <label htmlFor="item-perm" className="field-label">
                  Permission node
                </label>
                <input
                  id="item-perm"
                  type="text"
                  className="input mono"
                  value={selectedItem.permission}
                  onChange={(e) => updateSelectedItem({ permission: e.target.value })}
                />
              </div>
            )}

            <div>
              <label htmlFor="item-lore" className="field-label">
                Lore (one line per entry)
              </label>
              <textarea
                id="item-lore"
                className="textarea mono"
                rows={4}
                value={selectedItem.lore.join('\n')}
                onChange={(e) => updateSelectedItem({ lore: e.target.value.split('\n') })}
              />
            </div>

            <div>
              <label htmlFor="item-left-cmds" className="field-label">
                Left click commands
              </label>
              <textarea
                id="item-left-cmds"
                className="textarea mono"
                rows={3}
                value={selectedItem.leftClickCommands.join('\n')}
                onChange={(e) =>
                  updateSelectedItem({
                    leftClickCommands: e.target.value
                      .split('\n')
                      .map((l) => l.trim())
                      .filter(Boolean)
                  })
                }
              />
            </div>

            <div>
              <label htmlFor="item-right-cmds" className="field-label">
                Right click commands
              </label>
              <textarea
                id="item-right-cmds"
                className="textarea mono"
                rows={2}
                value={selectedItem.rightClickCommands.join('\n')}
                onChange={(e) =>
                  updateSelectedItem({
                    rightClickCommands: e.target.value
                      .split('\n')
                      .map((l) => l.trim())
                      .filter(Boolean)
                  })
                }
              />
            </div>

            <div>
              <span className="field-label">Append left-click action tag</span>
              <div className="tag-row">
                {ACTION_TEMPLATES.map((tpl) => {
                  const snippet =
                    tpl.label === 'Open Custom GUI' && customGuiNames.length > 0
                      ? `[OPENGUIMENU] ${customGuiNames[0]}`
                      : tpl.label === 'Dispatch Webhook' && webhookNames.length > 0
                        ? `[WEBHOOK] ${webhookNames[0]} Triggered for {target}`
                        : tpl.snippet;
                  return (
                    <button
                      key={tpl.label}
                      type="button"
                      className="chip-btn"
                      onClick={() =>
                        updateSelectedItem(
                          { leftClickCommands: [...selectedItem.leftClickCommands, snippet] },
                          `Inserted ${tpl.label} action on ${selectedItem.id}.`
                        )
                      }
                    >
                      + {tpl.label}
                    </button>
                  );
                })}
              </div>
            </div>
          </div>
        )}
      </aside>
    </div>
  );
}

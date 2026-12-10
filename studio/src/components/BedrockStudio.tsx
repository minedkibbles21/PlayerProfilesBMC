import { useMemo, useState } from 'react';
import yaml from 'js-yaml';
import type { BedrockMenuConfig, MockContext, WorkspaceFile } from '../types/studio';
import { parseBedrockMenu, parseJavaMenu, serializeJavaMenu } from '../utils/yamlParsers';
import { autoConvertJavaToBedrock, serializeBedrockMenuYaml } from '../utils/bedrockConverter';
import { replacePlaceholders, toBedrockText } from '../utils/mcText';
import { McFormattedLine } from './McFormattedLine';
import { McItemSprite } from './McItemSprite';

interface BedrockStudioProps {
  activeFile: WorkspaceFile;
  allFiles: WorkspaceFile[];
  context: MockContext;
  onUpdateYaml: (path: string, newYaml: string, announcement?: string) => void;
  onCreateOrUpdateFile: (path: string, kind: WorkspaceFile['kind'], rawYaml: string, announcement?: string) => void;
}

type EquipmentSimMode = 'HYBRID' | 'FORM_ONLY' | 'VISUAL_CHEST';

const SAMPLE_GEAR = [
  { slot: 'Helmet', type: 'HELMET', label: 'Netherite Helmet', detail: 'Protection IV | bendersmc:air_crown' },
  { slot: 'Chestplate', type: 'CHESTPLATE', label: 'Netherite Chestplate', detail: 'Protection IV, Mending' },
  { slot: 'Leggings', type: 'LEGGINGS', label: 'Netherite Leggings', detail: 'Protection IV, Swift Sneak III' },
  { slot: 'Boots', type: 'BOOTS', label: 'Netherite Boots', detail: 'Feather Falling IV' },
  { slot: 'Main Hand', type: 'MAIN_HAND', label: 'Water Scroll', detail: 'customModelData: 1042' },
  { slot: 'Off Hand', type: 'OFF_HAND', label: 'Totem of Undying', detail: 'Vanilla texture' }
];

function iconToMaterial(icon: string, iconType: string): { material: string; type: string } {
  const clean = icon.trim().toLowerCase();
  if (iconType === 'URL' || clean.includes('mc-heads') || clean.includes('avatar')) {
    return { material: 'head;{target}', type: 'DUMMY' };
  }
  if (clean.includes('diamond_chestplate')) return { material: 'DIAMOND_CHESTPLATE', type: 'CHESTPLATE' };
  if (clean.includes('redstone')) return { material: 'REDSTONE', type: 'DUMMY' };
  if (clean.includes('ender_pearl') || clean.includes('emerald')) return { material: 'EMERALD', type: 'DUMMY' };
  if (clean.includes('gold_ingot') || clean.includes('sunflower')) return { material: 'SUNFLOWER', type: 'DUMMY' };
  if (clean.includes('dye_powder_red') || clean.includes('red_dye')) return { material: 'RED_DYE', type: 'DUMMY' };
  if (clean.includes('nether_star')) return { material: 'NETHER_STAR', type: 'DUMMY' };
  if (clean.includes('gold_boots')) return { material: 'GOLDEN_BOOTS', type: 'BOOTS' };
  if (clean.includes('diamond_axe')) return { material: 'DIAMOND_AXE', type: 'DUMMY' };
  if (clean.includes('paper')) return { material: 'PAPER', type: 'DUMMY' };
  if (clean.includes('arrow')) return { material: 'ARROW', type: 'DUMMY' };
  return { material: 'NETHER_STAR', type: 'DUMMY' };
}

export function BedrockStudio({
  activeFile,
  allFiles,
  context,
  onUpdateYaml,
  onCreateOrUpdateFile
}: BedrockStudioProps) {
  const [sourceJavaPath, setSourceJavaPath] = useState<string>(() => {
    const javaFiles = allFiles.filter((f) => f.kind === 'java-main' || f.kind === 'java-custom');
    const paired = javaFiles.find((f) => {
      try {
        const parsed = parseJavaMenu(yaml.load(f.rawYaml));
        return activeFile.path.endsWith(parsed.bedrockMenu ?? '___');
      } catch {
        return false;
      }
    });
    return paired?.path ?? javaFiles[0]?.path ?? 'gui.yml';
  });

  const [equipSimMode, setEquipSimMode] = useState<EquipmentSimMode>('HYBRID');
  const [equipScreen, setEquipScreen] = useState<'form' | 'chest' | 'detail'>('form');
  const [selectedGearIdx, setSelectedGearIdx] = useState(0);
  const [simLog, setSimLog] = useState<string[]>([]);
  const [customValues, setCustomValues] = useState<Record<string, string>>({});

  const bedrockTargetFile = useMemo(() => {
    if (activeFile.kind === 'bedrock-main' || activeFile.kind === 'bedrock-custom') {
      return activeFile;
    }
    try {
      const parsed = parseJavaMenu(yaml.load(activeFile.rawYaml));
      if (parsed.bedrockMenu) {
        const found = allFiles.find(
          (f) => f.path === parsed.bedrockMenu || f.path === `bedrock_menus/${parsed.bedrockMenu}`
        );
        if (found) return found;
      }
    } catch {
      // Fall through
    }
    return allFiles.find((f) => f.kind === 'bedrock-main') ?? null;
  }, [activeFile, allFiles]);

  const parsedBedrock: { menu: BedrockMenuConfig | null; error: string | null } = useMemo(() => {
    if (!bedrockTargetFile) return { menu: null, error: 'No Bedrock YAML file selected.' };
    try {
      return { menu: parseBedrockMenu(yaml.load(bedrockTargetFile.rawYaml)), error: null };
    } catch (err) {
      return {
        menu: null,
        error: err instanceof Error ? err.message : 'Invalid Bedrock YAML syntax'
      };
    }
  }, [bedrockTargetFile]);

  const javaSourceFile = allFiles.find((f) => f.path === sourceJavaPath) ?? null;

  const handleAutoConvert = () => {
    if (!javaSourceFile) return;
    try {
      const parsedJava = parseJavaMenu(yaml.load(javaSourceFile.rawYaml));
      const converted = autoConvertJavaToBedrock(parsedJava);
      const outYaml = serializeBedrockMenuYaml(converted);
      const targetPath =
        javaSourceFile.kind === 'java-main'
          ? 'gui_bedrock.yml'
          : `bedrock_menus/${(javaSourceFile.path.split('/').pop() ?? 'menu.yml').replace(/-?gui\.yml$/i, '-bedrock.yml')}`;
      const targetKind: WorkspaceFile['kind'] = targetPath === 'gui_bedrock.yml' ? 'bedrock-main' : 'bedrock-custom';

      onCreateOrUpdateFile(
        targetPath,
        targetKind,
        outYaml,
        `Auto-converted ${javaSourceFile.path} into ${targetPath}.`
      );

      // Link bedrock_menu back in Java menu if not yet pointing there
      const shortLink = targetPath.replace(/^bedrock_menus\//, '');
      if (parsedJava.bedrockMenu !== shortLink) {
        onUpdateYaml(
          javaSourceFile.path,
          serializeJavaMenu({ ...parsedJava, bedrockMenu: shortLink }),
          `Auto-converted ${javaSourceFile.path} and linked bedrock_menu: ${shortLink}.`
        );
      }
    } catch {
      setSimLog((prev) => ['Cannot auto-convert: source Java YAML has a syntax error.', ...prev].slice(0, 6));
    }
  };

  const simulateActions = (label: string, actions: string[]) => {
    const resolved = actions.map((cmd) => {
      let line = replacePlaceholders(cmd, context);
      for (const [k, v] of Object.entries(customValues)) {
        line = line.replaceAll(`{input_${k}}`, v);
      }
      return line;
    });
    setSimLog((prev) => [`Clicked "${label}" -> ${resolved.join(' | ') || '(no actions)'}`, ...prev].slice(0, 6));
    if (actions.some((a) => a.toLowerCase().includes('[bedrockform] equipment'))) {
      setEquipScreen(equipSimMode === 'VISUAL_CHEST' ? 'chest' : 'form');
    }
  };

  const bedrockFiles = allFiles.filter((f) => f.kind === 'bedrock-main' || f.kind === 'bedrock-custom');
  const javaFiles = allFiles.filter((f) => f.kind === 'java-main' || f.kind === 'java-custom');

  return (
    <div className="workbench-split">
      <section className="workbench-panel" aria-label="Bedrock Cumulus form simulator">
        <div className="panel-head">
          <div>
            <h2>{bedrockTargetFile ? bedrockTargetFile.path : 'Bedrock Cumulus Form Studio'}</h2>
            <p className="panel-meta">
              Preview Bedrock palette <span className="mono">toBedrockText()</span>, actions, and{' '}
              <span className="mono">{'{input_id}'}</span> form outputs
            </p>
          </div>
          <div className="panel-actions">
            <label htmlFor="bedrock-file-pick" className="visually-hidden">
              Select Bedrock menu
            </label>
            <select
              id="bedrock-file-pick"
              className="select mono"
              value={bedrockTargetFile?.path ?? ''}
              onChange={(e) => {
                const chosen = bedrockFiles.find((b) => b.path === e.target.value);
                if (chosen) {
                  setSimLog([]);
                  onCreateOrUpdateFile(chosen.path, chosen.kind, chosen.rawYaml);
                }
              }}
            >
              {bedrockFiles.map((bf) => (
                <option key={bf.path} value={bf.path}>
                  {bf.path}
                </option>
              ))}
            </select>
          </div>
        </div>

        <div className="convert-bar">
          <div className="field-inline">
            <label htmlFor="convert-java-src" className="field-label">
              Convert from Java menu
            </label>
            <select
              id="convert-java-src"
              className="select mono"
              value={sourceJavaPath}
              onChange={(e) => setSourceJavaPath(e.target.value)}
            >
              {javaFiles.map((jf) => (
                <option key={jf.path} value={jf.path}>
                  {jf.path}
                </option>
              ))}
            </select>
          </div>
          <button type="button" className="btn btn--primary" onClick={handleAutoConvert}>
            Auto-convert to Bedrock
          </button>
        </div>

        {parsedBedrock.error || !parsedBedrock.menu ? (
          <p className="state-banner state-banner--bad" role="alert">
            {parsedBedrock.error}
          </p>
        ) : (
          <div className="bedrock-sim-grid">
            <div className="cumulus-frame" aria-label="Simulated Bedrock Cumulus form">
              <div className="cumulus-header">
                <McFormattedLine text={toBedrockText(parsedBedrock.menu.title)} context={context} />
              </div>

              {parsedBedrock.menu.content && (
                <div className="cumulus-content">
                  {parsedBedrock.menu.showAvatarHeader && (
                    <div className="cumulus-avatar" aria-label="Target player avatar slot">
                      <McItemSprite material="head;{target}" size={32} />
                    </div>
                  )}
                  <div className="cumulus-lines">
                    {parsedBedrock.menu.content.split('\n').map((line, i) => (
                      <div key={i}>
                        <McFormattedLine text={toBedrockText(line)} context={context} defaultColor="#d0d4db" />
                      </div>
                    ))}
                  </div>
                </div>
              )}

              {parsedBedrock.menu.formType === 'SIMPLE' && (
                <div className="cumulus-buttons">
                  {parsedBedrock.menu.buttons.map((btn) => {
                    const [line1, line2] = toBedrockText(btn.text).split('\n');
                    const sprite = iconToMaterial(btn.icon, btn.iconType);
                    return (
                      <button
                        key={btn.id}
                        type="button"
                        className="cumulus-btn"
                        onClick={() => simulateActions(btn.id, btn.actions)}
                      >
                        <span className="cumulus-btn__icon" aria-hidden="true">
                          <McItemSprite material={sprite.material} itemType={sprite.type} size={26} />
                        </span>
                        <span className="cumulus-btn__text">
                          <span>
                            <McFormattedLine text={line1 ?? ''} context={context} />
                          </span>
                          {line2 && (
                            <span className="cumulus-btn__sub">
                              <McFormattedLine text={line2} context={context} defaultColor="#b5bac4" />
                            </span>
                          )}
                        </span>
                      </button>
                    );
                  })}
                </div>
              )}

              {parsedBedrock.menu.formType === 'MODAL' && parsedBedrock.menu.modal && (
                <div className="cumulus-modal-row">
                  <button
                    type="button"
                    className="cumulus-btn"
                    onClick={() =>
                      simulateActions('button1', parsedBedrock.menu?.modal?.button1Actions ?? [])
                    }
                  >
                    <McFormattedLine text={toBedrockText(parsedBedrock.menu.modal.button1)} context={context} />
                  </button>
                  <button
                    type="button"
                    className="cumulus-btn"
                    onClick={() =>
                      simulateActions('button2', parsedBedrock.menu?.modal?.button2Actions ?? [])
                    }
                  >
                    <McFormattedLine text={toBedrockText(parsedBedrock.menu.modal.button2)} context={context} />
                  </button>
                </div>
              )}

              {parsedBedrock.menu.formType === 'CUSTOM' && (
                <form
                  className="cumulus-custom-form"
                  onSubmit={(e) => {
                    e.preventDefault();
                    simulateActions('CustomForm submit', parsedBedrock.menu?.submitActions ?? []);
                  }}
                >
                  {parsedBedrock.menu.elements.map((el) => (
                    <div key={el.id} className="cumulus-element">
                      <label htmlFor={`cf-${el.id}`} className="field-label">
                        {replacePlaceholders(el.label || el.id, context)}
                      </label>
                      {el.type === 'DROPDOWN' ? (
                        <select
                          id={`cf-${el.id}`}
                          className="select"
                          value={customValues[el.id] ?? el.options[0] ?? ''}
                          onChange={(e) =>
                            setCustomValues((prev) => ({ ...prev, [el.id]: e.target.value }))
                          }
                        >
                          {el.options.map((opt) => (
                            <option key={opt} value={opt}>
                              {opt}
                            </option>
                          ))}
                        </select>
                      ) : el.type === 'LABEL' ? (
                        <p className="panel-meta">{replacePlaceholders(el.label, context)}</p>
                      ) : (
                        <input
                          id={`cf-${el.id}`}
                          type={el.type === 'SLIDER' ? 'range' : 'text'}
                          min={el.min}
                          max={el.max}
                          step={el.step}
                          className="input"
                          placeholder={el.placeholder}
                          value={customValues[el.id] ?? el.defaultValue}
                          onChange={(e) =>
                            setCustomValues((prev) => ({ ...prev, [el.id]: e.target.value }))
                          }
                        />
                      )}
                    </div>
                  ))}
                  <button type="submit" className="btn btn--primary">
                    Submit CustomForm
                  </button>
                </form>
              )}
            </div>

            <div className="hybrid-preview" aria-label="Hybrid Equipment Viewer simulator">
              <div className="panel-head">
                <h3>Hybrid Equipment Simulator</h3>
                <div className="seg-group" role="group" aria-label="Bedrock equipment mode">
                  {(['HYBRID', 'FORM_ONLY', 'VISUAL_CHEST'] as EquipmentSimMode[]).map((m) => (
                    <button
                      key={m}
                      type="button"
                      className="seg-btn mono"
                      aria-pressed={equipSimMode === m}
                      onClick={() => {
                        setEquipSimMode(m);
                        setEquipScreen(m === 'VISUAL_CHEST' ? 'chest' : 'form');
                      }}
                    >
                      {m}
                    </button>
                  ))}
                </div>
              </div>

              {equipScreen === 'form' && (
                <div className="cumulus-buttons">
                  {equipSimMode === 'HYBRID' && (
                    <button
                      type="button"
                      className="cumulus-btn cumulus-btn--highlight"
                      onClick={() => setEquipScreen('chest')}
                    >
                      <span className="cumulus-btn__icon">
                        <McItemSprite material="CHEST" size={24} />
                      </span>
                      <span className="cumulus-btn__text">
                        <span>Chest 9x2</span>
                      </span>
                    </button>
                  )}
                  {SAMPLE_GEAR.map((g, idx) => (
                    <button
                      key={g.slot}
                      type="button"
                      className="cumulus-btn"
                      onClick={() => {
                        setSelectedGearIdx(idx);
                        setEquipScreen('detail');
                      }}
                    >
                      <span className="cumulus-btn__icon">
                        <McItemSprite material={g.type} itemType={g.type} size={24} />
                      </span>
                      <span className="cumulus-btn__text">
                        <span>{g.slot}: {g.label}</span>
                        <span className="cumulus-btn__sub">{g.detail}</span>
                      </span>
                    </button>
                  ))}
                </div>
              )}

              {equipScreen === 'chest' && (
                <div className="compact-chest mc-chest-panel">
                  <div className="mc-gui-head">
                    <div className="mc-gui-head__plate">
                      <span>{context.target}'s Equipment</span>
                    </div>
                    <span className="mc-gui-head__kind mono">9x2 Strip</span>
                  </div>
                  <div className="mc-chest-grid">
                    {Array.from({ length: 18 }, (_, i) => {
                      const isTopRow = i < 9;
                      const col = i % 9;
                      const isBackCol = col === 8;
                      const isBack = isBackCol && !isTopRow;
                      const gearItem = !isBackCol ? SAMPLE_GEAR[col] : undefined;
                      const label = isBackCol
                        ? 'Back to Equipment Form'
                        : gearItem
                          ? `${gearItem.slot} ${isTopRow ? 'label' : 'item: ' + gearItem.label}`
                          : `Empty slot ${i}`;
                      return (
                        <button
                          key={i}
                          type="button"
                          className={`mc-slot ${
                            isBack
                              ? 'mc-slot--selected'
                              : isTopRow && (gearItem || isBackCol)
                                ? 'mc-slot--glow'
                                : gearItem
                                  ? 'mc-slot--equip'
                                  : 'mc-slot--fill'
                          }`}
                          aria-label={label}
                          title={label}
                          onClick={() => {
                            if (isBack) setEquipScreen('form');
                          }}
                        >
                          <span className="mc-slot__idx mono">{i}</span>
                          {isTopRow ? (
                            <McItemSprite
                              material={gearItem || isBackCol ? 'RED_STAINED_GLASS_PANE' : 'BLACK_STAINED_GLASS_PANE'}
                              size={28}
                            />
                          ) : isBackCol ? (
                            <McItemSprite material="ARROW" size={28} />
                          ) : gearItem ? (
                            <McItemSprite material={gearItem.type} itemType={gearItem.type} size={28} />
                          ) : null}
                        </button>
                      );
                    })}
                  </div>
                </div>
              )}

              {equipScreen === 'detail' && (
                <div className="cumulus-detail">
                  <p className="field-label">{SAMPLE_GEAR[selectedGearIdx]?.slot} inspection</p>
                  <p>{SAMPLE_GEAR[selectedGearIdx]?.label}</p>
                  <p className="panel-meta mono">{SAMPLE_GEAR[selectedGearIdx]?.detail}</p>
                  <button type="button" className="btn" onClick={() => setEquipScreen('form')}>
                    Back to Equipment Form
                  </button>
                </div>
              )}

              {simLog.length > 0 && (
                <div className="sim-log">
                  <p className="field-label">Simulated tap trace</p>
                  <ul className="plain-list mono">
                    {simLog.map((entry, idx) => (
                      <li key={idx}>{entry}</li>
                    ))}
                  </ul>
                </div>
              )}
            </div>
          </div>
        )}
      </section>

      <aside className="workbench-panel workbench-inspector" aria-label="Bedrock YAML editor">
        <div className="panel-head">
          <h2>Bedrock YAML source</h2>
          {bedrockTargetFile && (
            <span className="chip mono">{bedrockTargetFile.path}</span>
          )}
        </div>
        {bedrockTargetFile ? (
          <textarea
            aria-label="Bedrock menu YAML editor"
            className="code-editor code-editor--tall"
            value={bedrockTargetFile.rawYaml}
            onChange={(e) => onUpdateYaml(bedrockTargetFile.path, e.target.value)}
            spellCheck={false}
          />
        ) : (
          <div className="empty-state">
            <p className="empty-state__title">No Bedrock menu loaded</p>
            <button type="button" className="btn btn--primary" onClick={handleAutoConvert}>
              Auto-convert menu
            </button>
          </div>
        )}
      </aside>
    </div>
  );
}

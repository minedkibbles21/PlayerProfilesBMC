import { useMemo, useState } from 'react';
import yaml from 'js-yaml';
import type { MockContext, WebhookConfigSpec, WorkspaceFile } from '../types/studio';
import { parseWebhookConfig, serializeWebhookConfig } from '../utils/yamlParsers';
import { replacePlaceholders, stripMinecraftColors, toBedrockText } from '../utils/mcText';
import { McFormattedLine } from './McFormattedLine';

interface WebhookAndToolboxProps {
  activeWebhook: WorkspaceFile | null;
  webhookFiles: WorkspaceFile[];
  context: MockContext;
  onUpdateYaml: (path: string, newYaml: string, announcement?: string) => void;
  onCreateWebhook: (name: string) => void;
  onSelectFile: (path: string) => void;
}

const SOUND_PRESETS: Array<{ id: string; freq: number; durationMs: number }> = [
  { id: 'UI_BUTTON_CLICK', freq: 620, durationMs: 65 },
  { id: 'ENTITY_EXPERIENCE_ORB_PICKUP', freq: 940, durationMs: 110 },
  { id: 'BLOCK_NOTE_BLOCK_PLING', freq: 784, durationMs: 160 },
  { id: 'BLOCK_CHEST_OPEN', freq: 320, durationMs: 140 },
  { id: 'ENTITY_VILLAGER_NO', freq: 210, durationMs: 190 }
];

const PLACEHOLDER_ROWS: Array<{ token: string; source: string; example: string }> = [
  { token: '{target}', source: 'Built-in', example: 'Target username' },
  { token: '{player}', source: 'Built-in', example: 'Viewer username' },
  { token: '{target_health}', source: 'Built-in', example: '20.0 (cross-region safe)' },
  { token: '{target_status}', source: 'Built-in', example: 'Unlocked / Locked' },
  { token: '{target_in_combat}', source: 'Built-in', example: 'In Combat (24s) / Safe' },
  { token: '%bmcplayerprofiles_locked%', source: 'PlaceholderAPI', example: 'true / false' },
  { token: '%bmcplayerprofiles_status%', source: 'PlaceholderAPI', example: 'Profile lock label' },
  { token: '%essentials_nickname%', source: 'PlaceholderAPI', example: 'Target nickname' },
  { token: '%luckperms_prefix%', source: 'PlaceholderAPI', example: 'Target primary rank' },
  { token: '{input_<id>}', source: 'Bedrock CustomForm', example: 'Submitted field value' }
];

export function WebhookAndToolbox({
  activeWebhook,
  webhookFiles,
  context,
  onUpdateYaml,
  onCreateWebhook,
  onSelectFile
}: WebhookAndToolboxProps) {
  const [newHookName, setNewHookName] = useState('');
  const [colorInput, setColorInput] = useState('&#FF1744<bold>Report</bold> &7for &f{target}');
  const [placeholderQuery, setPlaceholderQuery] = useState('');
  const [soundNote, setSoundNote] = useState('');

  const { hook, parseError } = useMemo(() => {
    if (!activeWebhook) return { hook: null, parseError: null };
    try {
      return { hook: parseWebhookConfig(yaml.load(activeWebhook.rawYaml)), parseError: null };
    } catch (err) {
      return {
        hook: null,
        parseError: err instanceof Error ? err.message : 'Invalid YAML syntax'
      };
    }
  }, [activeWebhook]);

  const updateHook = (next: WebhookConfigSpec, msg?: string) => {
    if (!activeWebhook) return;
    onUpdateYaml(activeWebhook.path, serializeWebhookConfig(next), msg);
  };

  const playSoundPreview = (soundId: string, freq: number, durationMs: number) => {
    try {
      const AudioCtx = window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
      const ctx = new AudioCtx();
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      osc.type = 'triangle';
      osc.frequency.value = freq;
      gain.gain.setValueAtTime(0.08, ctx.currentTime);
      gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + durationMs / 1000);
      osc.connect(gain);
      gain.connect(ctx.destination);
      osc.start();
      osc.stop(ctx.currentTime + durationMs / 1000);
      setSoundNote(`Played tone preview for ${soundId}.`);
    } catch {
      setSoundNote(`Audio preview unavailable in this browser for ${soundId}.`);
    }
  };

  const filteredPlaceholders = PLACEHOLDER_ROWS.filter(
    (p) =>
      p.token.toLowerCase().includes(placeholderQuery.toLowerCase()) ||
      p.source.toLowerCase().includes(placeholderQuery.toLowerCase())
  );

  const firstEmbed = hook?.embeds[0] ?? null;
  const bedrockTranslated = toBedrockText(colorInput);

  return (
    <div className="workbench-split">
      <section className="workbench-panel" aria-label="Discord webhook builder">
        <div className="panel-head">
          <div>
            <h2>{activeWebhook ? activeWebhook.path : 'Discord Webhooks'}</h2>
            <p className="panel-meta">Standalone configs inside <span className="mono">webhooks/*.yml</span></p>
          </div>
          <div className="panel-actions">
            <label htmlFor="webhook-select" className="visually-hidden">
              Active webhook preset
            </label>
            <select
              id="webhook-select"
              className="select mono"
              value={activeWebhook?.path ?? ''}
              onChange={(e) => onSelectFile(e.target.value)}
            >
              {webhookFiles.map((wf) => (
                <option key={wf.path} value={wf.path}>
                  {wf.path}
                </option>
              ))}
            </select>
          </div>
        </div>

        <form
          className="inline-create"
          onSubmit={(e) => {
            e.preventDefault();
            const clean = newHookName.trim().toLowerCase().replace(/[^a-z0-9_-]/g, '');
            if (!clean) return;
            onCreateWebhook(clean);
            setNewHookName('');
          }}
        >
          <label htmlFor="new-webhook-name" className="visually-hidden">
            New webhook filename
          </label>
          <input
            id="new-webhook-name"
            type="text"
            className="input mono"
            placeholder="staff-alerts"
            value={newHookName}
            onChange={(e) => setNewHookName(e.target.value)}
          />
          <button type="submit" className="btn">
            Add webhook YAML
          </button>
        </form>

        {parseError || !hook || !activeWebhook ? (
          <p className="state-banner state-banner--bad" role="alert">
            {parseError ?? 'Select or create a webhook file.'}
          </p>
        ) : (
          <div className="webhook-grid">
            <div className="inspector-form">
              <label className="check-label">
                <input
                  type="checkbox"
                  checked={hook.enabled}
                  onChange={(e) =>
                    updateHook(
                      { ...hook, enabled: e.target.checked },
                      `Webhook ${activeWebhook.path} ${e.target.checked ? 'enabled' : 'disabled'}.`
                    )
                  }
                />
                Webhook enabled
              </label>

              <div>
                <label htmlFor="hook-url" className="field-label">
                  Discord webhook URL
                </label>
                <input
                  id="hook-url"
                  type="url"
                  className="input mono"
                  placeholder="https://discord.com/api/webhooks/..."
                  value={hook.url}
                  onChange={(e) => updateHook({ ...hook, url: e.target.value })}
                />
              </div>

              <div className="form-grid-2">
                <div>
                  <label htmlFor="hook-user" className="field-label">
                    Bot username
                  </label>
                  <input
                    id="hook-user"
                    type="text"
                    className="input"
                    value={hook.username}
                    onChange={(e) => updateHook({ ...hook, username: e.target.value })}
                  />
                </div>
                <div>
                  <label htmlFor="hook-color" className="field-label">
                    Embed accent color
                  </label>
                  <input
                    id="hook-color"
                    type="text"
                    className="input mono"
                    value={firstEmbed?.color ?? ''}
                    onChange={(e) => {
                      if (!firstEmbed) return;
                      updateHook({
                        ...hook,
                        embeds: [{ ...firstEmbed, color: e.target.value }, ...hook.embeds.slice(1)]
                      });
                    }}
                  />
                </div>
              </div>

              {firstEmbed && (
                <>
                  <div>
                    <label htmlFor="embed-title" className="field-label">
                      Embed title
                    </label>
                    <input
                      id="embed-title"
                      type="text"
                      className="input"
                      value={firstEmbed.title}
                      onChange={(e) =>
                        updateHook({
                          ...hook,
                          embeds: [{ ...firstEmbed, title: e.target.value }, ...hook.embeds.slice(1)]
                        })
                      }
                    />
                  </div>
                  <div>
                    <label htmlFor="embed-footer" className="field-label">
                      Footer
                    </label>
                    <input
                      id="embed-footer"
                      type="text"
                      className="input"
                      value={firstEmbed.footer}
                      onChange={(e) =>
                        updateHook({
                          ...hook,
                          embeds: [{ ...firstEmbed, footer: e.target.value }, ...hook.embeds.slice(1)]
                        })
                      }
                    />
                  </div>
                </>
              )}
            </div>

            <div className="discord-preview" aria-label="Discord embed preview">
              <div className="discord-preview__author">
                <span className="mono">{hook.username || 'Webhook Bot'}</span>
                <span className="chip mono">[WEBHOOK] {activeWebhook.path.replace(/^webhooks\/|\.yml$/g, '')}</span>
              </div>
              {firstEmbed && (
                <div
                  className="discord-embed"
                  style={{ borderLeftColor: /^#[0-9a-fA-F]{6}$/.test(firstEmbed.color) ? firstEmbed.color : 'var(--color-bad)' }}
                >
                  <div className="discord-embed__title">
                    {replacePlaceholders(firstEmbed.title, context)}
                  </div>
                  {firstEmbed.description && (
                    <p className="discord-embed__desc">
                      {replacePlaceholders(firstEmbed.description, context)}
                    </p>
                  )}
                  <div className="discord-embed__fields">
                    {firstEmbed.fields.map((f, idx) => (
                      <div key={idx} className={f.inline ? 'discord-field--inline' : 'discord-field'}>
                        <div className="discord-field__name">{replacePlaceholders(f.name, context)}</div>
                        <div className="discord-field__val mono">
                          {replacePlaceholders(f.value, context)}
                        </div>
                      </div>
                    ))}
                  </div>
                  <div className="discord-embed__footer">
                    {replacePlaceholders(firstEmbed.footer, context)}
                  </div>
                </div>
              )}
            </div>
          </div>
        )}
      </section>

      <aside className="workbench-panel workbench-inspector" aria-label="Text converter and sound toolbox">
        <div className="panel-head">
          <h2>MiniMessage &amp; Sound Toolbox</h2>
        </div>

        <div className="inspector-form">
          <div>
            <label htmlFor="color-conv-input" className="field-label">
              Test Java Hex / MiniMessage input
            </label>
            <input
              id="color-conv-input"
              type="text"
              className="input mono"
              value={colorInput}
              onChange={(e) => setColorInput(e.target.value)}
            />
          </div>

          <div className="mc-tooltip">
            <div className="mc-tooltip__name">
              <McFormattedLine text={colorInput} context={context} />
            </div>
            <div className="mc-tooltip__lore mono">Bedrock § output: {replacePlaceholders(bedrockTranslated, context)}</div>
            <div className="mc-tooltip__lore mono">Plain stripped: {stripMinecraftColors(replacePlaceholders(colorInput, context))}</div>
          </div>

          <div>
            <label htmlFor="placeholder-search" className="field-label">
              Filter placeholders
            </label>
            <input
              id="placeholder-search"
              type="search"
              className="input"
              placeholder="Search token or source"
              value={placeholderQuery}
              onChange={(e) => setPlaceholderQuery(e.target.value)}
            />
          </div>

          <div className="table-scroll">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Token</th>
                  <th>Source</th>
                  <th>Preview</th>
                </tr>
              </thead>
              <tbody>
                {filteredPlaceholders.map((row) => (
                  <tr key={row.token}>
                    <td className="mono">{row.token}</td>
                    <td>{row.source}</td>
                    <td>{row.example}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <div>
            <span className="field-label">Sound registry preview (Web Audio)</span>
            <div className="tag-row">
              {SOUND_PRESETS.map((s) => (
                <button
                  key={s.id}
                  type="button"
                  className="chip-btn mono"
                  onClick={() => playSoundPreview(s.id, s.freq, s.durationMs)}
                >
                  {s.id}
                </button>
              ))}
            </div>
            {soundNote && <p className="panel-meta">{soundNote}</p>}
          </div>
        </div>
      </aside>
    </div>
  );
}

import { useEffect, useMemo, useRef, useState } from 'react';
import yaml from 'js-yaml';
import { DEFAULT_WORKSPACE_FILES } from './data/defaultWorkspace';
import type { MockContext, StudioMode, WorkspaceFile } from './types/studio';
import { DEFAULT_MOCK_CONTEXT } from './utils/mcText';
import { validateWorkspace } from './utils/validator';
import { exportWorkspaceZip, importWorkspaceFiles, inferKindFromPath, triggerDownload } from './utils/zipWorkspace';
import { ChestGridStudio } from './components/ChestGridStudio';
import { BedrockStudio } from './components/BedrockStudio';
import { WebhookAndToolbox } from './components/WebhookAndToolbox';
import { TextureAndPixelStudio } from './components/TextureAndPixelStudio';
import { ParityMatrixView } from './components/ParityMatrixView';

const STORAGE_KEY = 'bmc_playerprofiles_studio_workspace_v1';

const MODE_TABS: Array<{ id: StudioMode; label: string }> = [
  { id: 'grid', label: 'Chest grid' },
  { id: 'bedrock', label: 'Bedrock studio' },
  { id: 'webhooks', label: 'Webhooks and tools' },
  { id: 'texture', label: 'Pixel and textures' },
  { id: 'parity', label: 'Java and Bedrock parity' }
];

const FILE_GROUP_LABELS: Record<WorkspaceFile['kind'], string> = {
  'java-main': 'Java main profile',
  'java-custom': 'Java submenus',
  'bedrock-main': 'Bedrock main form',
  'bedrock-custom': 'Bedrock forms',
  webhook: 'Discord webhooks',
  config: 'Plugin routing'
};

export function App() {
  const [files, setFiles] = useState<WorkspaceFile[]>(() => {
    try {
      const saved = window.localStorage.getItem(STORAGE_KEY);
      if (saved) {
        const parsed = JSON.parse(saved) as WorkspaceFile[];
        if (Array.isArray(parsed) && parsed.length > 0) {
          return parsed;
        }
      }
    } catch {
      // Fallback to default bundled workspace
    }
    return DEFAULT_WORKSPACE_FILES;
  });

  const [activePath, setActivePath] = useState<string>('gui.yml');
  const [mode, setMode] = useState<StudioMode>('grid');
  const [mockContext, setMockContext] = useState<MockContext>(DEFAULT_MOCK_CONTEXT);
  const [statusMessage, setStatusMessage] = useState<string>('Loaded bundled BMCPlayerProfiles workspace.');
  const [busyAction, setBusyAction] = useState<string | null>(null);
  const [newMenuSlug, setNewMenuSlug] = useState('');
  const [newMenuFormError, setNewMenuFormError] = useState('');
  const [newMenuKind, setNewMenuKind] = useState<'java-custom' | 'bedrock-custom'>('java-custom');

  const importInputRef = useRef<HTMLInputElement | null>(null);
  const newMenuDialogRef = useRef<HTMLDialogElement | null>(null);
  const resetDialogRef = useRef<HTMLDialogElement | null>(null);
  const toolbarRef = useRef<HTMLDivElement | null>(null);
  const tablistRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    try {
      window.localStorage.setItem(STORAGE_KEY, JSON.stringify(files));
    } catch {
      // Storage quota ignored safely
    }
  }, [files]);

  // Fallback roving tabindex on toolbar when native focusGroup is unavailable
  useEffect(() => {
    const bar = toolbarRef.current;
    if (!bar || 'focusGroup' in HTMLElement.prototype) return;

    const getItems = () =>
      Array.from(bar.querySelectorAll<HTMLButtonElement>('button')).filter(
        (b) => b.getAttribute('aria-disabled') !== 'true'
      );
    const items = getItems();
    items.forEach((b, idx) => {
      b.tabIndex = idx === 0 ? 0 : -1;
    });

    const onFocusIn = (e: FocusEvent) => {
      const currentItems = getItems();
      const target = e.target as HTMLButtonElement;
      if (currentItems.includes(target)) {
        currentItems.forEach((b) => {
          b.tabIndex = b === target ? 0 : -1;
        });
      }
    };

    const onKeyDown = (e: KeyboardEvent) => {
      const currentItems = getItems();
      const idx = currentItems.indexOf(document.activeElement as HTMLButtonElement);
      if (idx === -1) return;
      let nextIdx = idx;
      if (e.key === 'ArrowRight') nextIdx = (idx + 1) % currentItems.length;
      else if (e.key === 'ArrowLeft') nextIdx = (idx - 1 + currentItems.length) % currentItems.length;
      else if (e.key === 'Home') nextIdx = 0;
      else if (e.key === 'End') nextIdx = currentItems.length - 1;
      else return;
      e.preventDefault();
      currentItems[nextIdx]?.focus();
    };

    bar.addEventListener('focusin', onFocusIn);
    bar.addEventListener('keydown', onKeyDown);
    return () => {
      bar.removeEventListener('focusin', onFocusIn);
      bar.removeEventListener('keydown', onKeyDown);
    };
  }, []);

  // Backdrop click-outside fallback for browsers lacking closedby="any"
  useEffect(() => {
    if ('closedBy' in HTMLDialogElement.prototype) return;
    const dialogs = [newMenuDialogRef.current, resetDialogRef.current].filter(
      (d): d is HTMLDialogElement => d !== null
    );
    const cleanup = dialogs.map((dlg) => {
      let pressedOutside = false;
      const outside = (e: PointerEvent) => {
        const r = dlg.getBoundingClientRect();
        return e.clientX < r.left || e.clientX > r.right || e.clientY < r.top || e.clientY > r.bottom;
      };
      const onDown = (e: PointerEvent) => {
        pressedOutside = outside(e);
      };
      const onUp = (e: PointerEvent) => {
        if (pressedOutside && outside(e)) dlg.close();
      };
      dlg.addEventListener('pointerdown', onDown);
      dlg.addEventListener('pointerup', onUp);
      return () => {
        dlg.removeEventListener('pointerdown', onDown);
        dlg.removeEventListener('pointerup', onUp);
      };
    });
    return () => cleanup.forEach((fn) => fn());
  }, []);

  const report = useMemo(() => validateWorkspace(files), [files]);

  const activeFile = useMemo(
    () => files.find((f) => f.path === activePath) ?? files[0] ?? null,
    [files, activePath]
  );

  const bedrockMenuPaths = useMemo(
    () => files.filter((f) => f.kind === 'bedrock-main' || f.kind === 'bedrock-custom').map((f) => f.path),
    [files]
  );

  const customGuiNames = useMemo(
    () =>
      files
        .filter((f) => f.kind === 'java-custom')
        .map((f) => (f.path.split('/').pop() ?? f.path).replace(/\.yml$/i, '')),
    [files]
  );

  const webhookFiles = useMemo(() => files.filter((f) => f.kind === 'webhook'), [files]);
  const webhookNames = useMemo(
    () => webhookFiles.map((f) => (f.path.split('/').pop() ?? f.path).replace(/\.yml$/i, '')),
    [webhookFiles]
  );

  const updateYaml = (path: string, newYaml: string, announcement?: string) => {
    setFiles((prev) => prev.map((f) => (f.path === path ? { ...f, rawYaml: newYaml } : f)));
    if (announcement) setStatusMessage(announcement);
  };

  const createOrUpdateFile = (
    path: string,
    kind: WorkspaceFile['kind'],
    rawYaml: string,
    announcement?: string
  ) => {
    setFiles((prev) => {
      const exists = prev.some((f) => f.path === path);
      if (exists) return prev.map((f) => (f.path === path ? { ...f, rawYaml } : f));
      return [...prev, { path, kind, rawYaml }];
    });
    setActivePath(path);
    if (announcement) setStatusMessage(announcement);
  };

  const handleSelectFile = (path: string, explicitMode?: StudioMode) => {
    setActivePath(path);
    const kind = inferKindFromPath(path);
    if (explicitMode) {
      setMode(explicitMode);
      return;
    }
    if (kind === 'java-main' || kind === 'java-custom') setMode('grid');
    else if (kind === 'bedrock-main' || kind === 'bedrock-custom') setMode('bedrock');
    else if (kind === 'webhook') setMode('webhooks');
    else setMode('parity');
  };

  const handleImportFiles = async (fileList: FileList | null) => {
    if (!fileList || fileList.length === 0) return;
    setBusyAction('import');
    try {
      const imported = await importWorkspaceFiles(fileList);
      if (imported.length === 0) {
        setStatusMessage('No .yml or .zip configuration files were found in the selection.');
        return;
      }
      setFiles((prev) => {
        const merged = new Map(prev.map((f) => [f.path, f]));
        for (const item of imported) {
          merged.set(item.path, item);
        }
        return Array.from(merged.values());
      });
      setActivePath(imported[0].path);
      setStatusMessage(`Imported ${imported.length} configuration file(s).`);
    } catch (err) {
      setStatusMessage(err instanceof Error ? err.message : 'Failed to import files.');
    } finally {
      setBusyAction(null);
      if (importInputRef.current) importInputRef.current.value = '';
    }
  };

  const handleExportZip = async () => {
    setBusyAction('export');
    try {
      const blob = await exportWorkspaceZip(files);
      triggerDownload('BMCPlayerProfiles-workspace.zip', blob);
      setStatusMessage(`Exported ${files.length} files as BMCPlayerProfiles-workspace.zip.`);
    } finally {
      setBusyAction(null);
    }
  };

  const handleExportActiveYaml = () => {
    if (!activeFile) return;
    const baseName = activeFile.path.split('/').pop() ?? 'menu.yml';
    triggerDownload(baseName, activeFile.rawYaml);
    setStatusMessage(`Downloaded ${baseName}.`);
  };

  const handleCreateMenuSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const slug = newMenuSlug.trim().toLowerCase().replace(/[^a-z0-9_-]/g, '');
    if (!slug) {
      setNewMenuFormError('Enter a valid lowercase slug using letters, numbers, or hyphens.');
      return;
    }
    const targetPath =
      newMenuKind === 'java-custom' ? `custom-gui/${slug}.yml` : `bedrock_menus/${slug}.yml`;
    if (files.some((f) => f.path === targetPath)) {
      setNewMenuFormError(`A file named ${targetPath} already exists in this workspace.`);
      return;
    }
    const templateYaml =
      newMenuKind === 'java-custom'
        ? yaml.dump(
            {
              title: `&8${slug} (&a{target}&8)`,
              size: 27,
              fillItems: {
                enabled: true,
                material: 'BLACK_STAINED_GLASS_PANE',
                name: '&f',
                lore: []
              },
              items: {
                backButton: {
                  material: 'ARROW',
                  name: '&cBack',
                  slots: [22],
                  leftClickCommands: ['[CONSOLE] bmcplayerprofile openprofile {target} {player}']
                }
              }
            },
            { lineWidth: 110, noRefs: true }
          )
        : yaml.dump(
            {
              formType: 'SIMPLE',
              title: `&8${slug} (&a{target}&8)`,
              content: ['&7Target: &f{target}'],
              buttons: {
                backButton: {
                  text: '&cBack\n&7Return to main profile',
                  iconType: 'PATH',
                  icon: 'textures/items/arrow',
                  priority: 1,
                  actions: ['[BEDROCKMENU] gui_bedrock.yml']
                }
              }
            },
            { lineWidth: 110, noRefs: true }
          );

    createOrUpdateFile(targetPath, newMenuKind, templateYaml, `Created ${targetPath}.`);
    setMode(newMenuKind === 'java-custom' ? 'grid' : 'bedrock');
    setNewMenuSlug('');
    setNewMenuFormError('');
    newMenuDialogRef.current?.close();
  };

  const handleResetConfirm = (dlg: HTMLDialogElement) => {
    if (dlg.returnValue === 'confirm-reset') {
      setFiles(DEFAULT_WORKSPACE_FILES);
      setActivePath('gui.yml');
      setMode('grid');
      setStatusMessage('Restored bundled BMCPlayerProfiles default workspace.');
    }
    dlg.returnValue = '';
  };

  const handleTabKeyDown = (e: React.KeyboardEvent<HTMLDivElement>) => {
    const tabs = MODE_TABS;
    const currentIndex = tabs.findIndex((t) => t.id === mode);
    let nextIndex = currentIndex;
    if (e.key === 'ArrowRight') nextIndex = (currentIndex + 1) % tabs.length;
    else if (e.key === 'ArrowLeft') nextIndex = (currentIndex - 1 + tabs.length) % tabs.length;
    else if (e.key === 'Home') nextIndex = 0;
    else if (e.key === 'End') nextIndex = tabs.length - 1;
    else return;
    e.preventDefault();
    const nextTab = tabs[nextIndex];
    setMode(nextTab.id);
    const btn = tablistRef.current?.querySelectorAll<HTMLButtonElement>('[role="tab"]')[nextIndex];
    btn?.focus();
  };

  const javaGridFile = useMemo(() => {
    if (activeFile && (activeFile.kind === 'java-main' || activeFile.kind === 'java-custom')) {
      return activeFile;
    }
    return files.find((f) => f.kind === 'java-main') ?? files[0] ?? null;
  }, [activeFile, files]);

  const activeWebhookFile = useMemo(() => {
    if (activeFile && activeFile.kind === 'webhook') return activeFile;
    return webhookFiles[0] ?? null;
  }, [activeFile, webhookFiles]);

  const groupedFiles = useMemo(() => {
    const order: WorkspaceFile['kind'][] = [
      'java-main',
      'java-custom',
      'bedrock-main',
      'bedrock-custom',
      'webhook',
      'config'
    ];
    return order
      .map((kind) => ({
        kind,
        label: FILE_GROUP_LABELS[kind],
        items: files.filter((f) => f.kind === kind)
      }))
      .filter((g) => g.items.length > 0);
  }, [files]);

  return (
    <div className="app-shell">
      <header className="studio-bar">
        <div className="studio-bar__inner container">
          <div className="studio-brand">
            <img
              src="/logo.png"
              width={32}
              height={32}
              alt=""
              className="brand-mark"
              fetchPriority="high"
            />
            <div>
              <h1 className="brand-title">BMC PlayerProfiles Studio</h1>
              <p className="brand-sub">Java and Bedrock menu validator</p>
            </div>
          </div>

          <div className="studio-bar__right">
            <div className="parity-counters" aria-label="Live cross-platform readiness">
              <span className={`chip ${report.errorCount === 0 ? 'chip--ok' : 'chip--bad'}`}>
                <span className="num mono">{report.errorCount}</span> err
              </span>
              <span className="chip chip--cool">
                Java <span className="num mono">{report.javaReadyCount}/{report.parity.length}</span>
              </span>
              <span className="chip chip--accent">
                Bedrock <span className="num mono">{report.bedrockReadyCount}/{report.parity.length}</span>
              </span>
            </div>

            <div
              ref={toolbarRef}
              role="toolbar"
              aria-label="Workspace actions"
              className="studio-toolbar"
              {...({ focusgroup: 'toolbar wrap' } as Record<string, string>)}
            >
              <div role="group" aria-label="Create and import" className="toolbar-group">
                <button
                  type="button"
                  className="btn"
                  onClick={() => {
                    setNewMenuFormError('');
                    newMenuDialogRef.current?.showModal();
                  }}
                >
                  New
                </button>
                <button
                  type="button"
                  className="btn"
                  aria-busy={busyAction === 'import'}
                  onClick={() => importInputRef.current?.click()}
                >
                  {busyAction === 'import' ? 'Importing...' : 'Import'}
                </button>
                <input
                  ref={importInputRef}
                  type="file"
                  accept=".yml,.yaml,.zip"
                  multiple
                  className="visually-hidden"
                  onChange={(e) => handleImportFiles(e.target.files)}
                />
              </div>

              <span role="separator" aria-orientation="vertical" className="toolbar-sep" />

              <div role="group" aria-label="Export and reset" className="toolbar-group">
                <button type="button" className="btn" onClick={handleExportActiveYaml} disabled={!activeFile}>
                  YAML
                </button>
                <button
                  type="button"
                  className="btn btn--primary"
                  aria-busy={busyAction === 'export'}
                  onClick={handleExportZip}
                >
                  {busyAction === 'export' ? 'Exporting...' : 'Export .zip'}
                </button>
                <button
                  type="button"
                  className="btn"
                  onClick={() => resetDialogRef.current?.showModal()}
                >
                  Reset
                </button>
              </div>
            </div>
          </div>
        </div>

        <div className="container tab-bar-wrap">
          <div
            ref={tablistRef}
            role="tablist"
            aria-label="Studio modes"
            className="studio-tablist"
            onKeyDown={handleTabKeyDown}
          >
            {MODE_TABS.map((t) => {
              const selected = mode === t.id;
              return (
                <button
                  key={t.id}
                  type="button"
                  role="tab"
                  id={`tab-${t.id}`}
                  aria-selected={selected}
                  tabIndex={selected ? 0 : -1}
                  className="studio-tab"
                  onClick={() => setMode(t.id)}
                >
                  {t.label}
                </button>
              );
            })}
          </div>
          <p role="status" aria-live="polite" className="status-line">
            {statusMessage}
          </p>
        </div>
      </header>

      <div className="studio-body container">
        <aside className="project-sidebar" aria-label="Workspace files and mock player">
          <div className="sidebar-section">
            <label htmlFor="mobile-file-select" className="field-label mobile-only">
              Active configuration file
            </label>
            <select
              id="mobile-file-select"
              className="select mono mobile-only"
              value={activePath}
              onChange={(e) => handleSelectFile(e.target.value)}
            >
              {files.map((f) => (
                <option key={f.path} value={f.path}>
                  {f.path}
                </option>
              ))}
            </select>

            <div className="desktop-tree">
              {groupedFiles.map((group) => (
                <div key={group.kind} className="tree-group">
                  <div className="tree-group__label">{group.label}</div>
                  <ul className="tree-list">
                    {group.items.map((f) => {
                      const isCurrent = f.path === activePath;
                      const fileIssues = report.issues.filter((i) => i.filePath === f.path);
                      const hasErr = fileIssues.some((i) => i.severity === 'error');
                      return (
                        <li key={f.path}>
                          <button
                            type="button"
                            className={`tree-item mono ${isCurrent ? 'tree-item--active' : ''}`}
                            aria-label={f.path}
                            title={f.path}
                            aria-current={isCurrent ? 'page' : undefined}
                            onClick={() => handleSelectFile(f.path)}
                          >
                            <span className="tree-item__name">{f.path.split('/').pop() ?? f.path}</span>
                            {fileIssues.length > 0 && (
                              <span className={`tree-count ${hasErr ? 'tree-count--bad' : 'tree-count--warn'}`}>
                                {fileIssues.length}
                              </span>
                            )}
                          </button>
                        </li>
                      );
                    })}
                  </ul>
                </div>
              ))}
            </div>
          </div>

          <div className="sidebar-section sidebar-section--mock">
            <h2 className="sidebar-heading">Live mock player</h2>
            <div className="inspector-form sidebar-mock-grid">
              <div>
                <label htmlFor="mock-target" className="field-label">
                  {'{target}'}
                </label>
                <input
                  id="mock-target"
                  type="text"
                  className="input mono"
                  value={mockContext.target}
                  onChange={(e) => setMockContext((c) => ({ ...c, target: e.target.value }))}
                />
              </div>
              <div>
                <label htmlFor="mock-player" className="field-label">
                  {'{player}'}
                </label>
                <input
                  id="mock-player"
                  type="text"
                  className="input mono"
                  value={mockContext.player}
                  onChange={(e) => setMockContext((c) => ({ ...c, player: e.target.value }))}
                />
              </div>
            </div>
          </div>
        </aside>

        <main className="studio-main">
          {activeFile?.kind === 'config' && mode === 'grid' && (
            <section className="workbench-panel" aria-label="Plugin routing config editor">
              <div className="panel-head">
                <h2>config.yml (Routing &amp; Bedrock hybrid config)</h2>
                <span className="chip mono">config.yml</span>
              </div>
              <textarea
                aria-label="config.yml YAML editor"
                className="code-editor code-editor--tall"
                value={activeFile.rawYaml}
                onChange={(e) => updateYaml(activeFile.path, e.target.value)}
                spellCheck={false}
              />
            </section>
          )}

          {mode === 'grid' && activeFile?.kind !== 'config' && (
            <div role="tabpanel" aria-labelledby="tab-grid" tabIndex={0}>
              {javaGridFile ? (
                <ChestGridStudio
                  file={javaGridFile}
                  bedrockMenuPaths={bedrockMenuPaths}
                  customGuiNames={customGuiNames}
                  webhookNames={webhookNames}
                  context={mockContext}
                  issues={report.issues}
                  onUpdateYaml={updateYaml}
                  onJumpToFile={(targetPath) => handleSelectFile(targetPath, 'bedrock')}
                />
              ) : (
                <div className="empty-state">
                  <p className="empty-state__title">No Java GUI file in workspace</p>
                  <button
                    type="button"
                    className="btn btn--primary"
                    onClick={() => newMenuDialogRef.current?.showModal()}
                  >
                    Create first Java menu
                  </button>
                </div>
              )}
            </div>
          )}

          {mode === 'bedrock' && (
            <div role="tabpanel" aria-labelledby="tab-bedrock" tabIndex={0}>
              {activeFile ? (
                <BedrockStudio
                  activeFile={activeFile}
                  allFiles={files}
                  context={mockContext}
                  onUpdateYaml={updateYaml}
                  onCreateOrUpdateFile={createOrUpdateFile}
                />
              ) : (
                <div className="empty-state">
                  <p className="empty-state__title">Workspace has no files</p>
                </div>
              )}
            </div>
          )}

          {mode === 'webhooks' && (
            <div role="tabpanel" aria-labelledby="tab-webhooks" tabIndex={0}>
              <WebhookAndToolbox
                activeWebhook={activeWebhookFile}
                webhookFiles={webhookFiles}
                context={mockContext}
                onUpdateYaml={updateYaml}
                onCreateWebhook={(cleanName) => {
                  const path = `webhooks/${cleanName}.yml`;
                  const starter = yaml.dump(
                    {
                      enabled: true,
                      url: '',
                      username: 'BMC Alerts',
                      embeds: [
                        {
                          title: `${cleanName} alert`,
                          color: '#00E5FF',
                          footer: 'BendersMC',
                          timestamp: true,
                          fields: [
                            { name: 'Actor', value: '`{player}`', inline: true },
                            { name: 'Target', value: '`{target}`', inline: true }
                          ]
                        }
                      ]
                    },
                    { lineWidth: 110, noRefs: true }
                  );
                  createOrUpdateFile(path, 'webhook', starter, `Created ${path}.`);
                }}
                onSelectFile={(path) => setActivePath(path)}
              />
            </div>
          )}

          {mode === 'texture' && (
            <div role="tabpanel" aria-labelledby="tab-texture" tabIndex={0}>
              <TextureAndPixelStudio />
            </div>
          )}

          {mode === 'parity' && (
            <div role="tabpanel" aria-labelledby="tab-parity" tabIndex={0}>
              <ParityMatrixView
                report={report}
                onJumpToFile={(path, m) => handleSelectFile(path, m)}
              />
            </div>
          )}
        </main>
      </div>

      <dialog
        ref={newMenuDialogRef}
        aria-labelledby="new-menu-dialog-title"
        className="studio-dialog"
        {...({ closedby: 'any' } as Record<string, string>)}
        onClose={(e) => {
          e.currentTarget.returnValue = '';
        }}
      >
        <h1 id="new-menu-dialog-title" className="dialog-title">
          Create new menu YAML
        </h1>
        <form className="inspector-form" onSubmit={handleCreateMenuSubmit} noValidate>
          <div>
            <label htmlFor="new-menu-kind" className="field-label">
              Menu target platform
            </label>
            <select
              id="new-menu-kind"
              className="select"
              value={newMenuKind}
              onChange={(e) => setNewMenuKind(e.target.value as 'java-custom' | 'bedrock-custom')}
            >
              <option value="java-custom">Java submenu (custom-gui/*.yml)</option>
              <option value="bedrock-custom">Bedrock Cumulus form (bedrock_menus/*.yml)</option>
            </select>
          </div>
          <div>
            <label htmlFor="new-menu-slug" className="field-label">
              Filename slug (without .yml)
            </label>
            <input
              id="new-menu-slug"
              type="text"
              className="input mono"
              placeholder="duel-actions"
              value={newMenuSlug}
              aria-invalid={Boolean(newMenuFormError)}
              aria-describedby="new-menu-help"
              onChange={(e) => {
                setNewMenuSlug(e.target.value);
                if (newMenuFormError) setNewMenuFormError('');
              }}
              autoFocus
            />
            <p id="new-menu-help" className={newMenuFormError ? 'field-help field-help--bad' : 'field-help'}>
              {newMenuFormError || 'Saved locally and included in exported plugin ZIP.'}
            </p>
          </div>
          <div className="dialog-actions">
            <button
              type="button"
              className="btn"
              onClick={() => newMenuDialogRef.current?.close()}
            >
              Cancel
            </button>
            <button type="submit" className="btn btn--primary">
              Create file
            </button>
          </div>
        </form>
      </dialog>

      <dialog
        ref={resetDialogRef}
        aria-labelledby="reset-dialog-title"
        className="studio-dialog"
        {...({ closedby: 'any' } as Record<string, string>)}
        onClose={(e) => handleResetConfirm(e.currentTarget)}
      >
        <h1 id="reset-dialog-title" className="dialog-title">
          Reset workspace to bundled defaults?
        </h1>
        <p className="panel-meta">
          Unsaved edits in browser storage will be replaced with the default plugin configs from CanvasMC.
        </p>
        <form method="dialog" className="dialog-actions">
          <button type="submit" value="cancel" className="btn" autoFocus>
            Keep edits
          </button>
          <button type="submit" value="confirm-reset" className="btn btn--primary">
            Reset workspace
          </button>
        </form>
      </dialog>
    </div>
  );
}
export default App;

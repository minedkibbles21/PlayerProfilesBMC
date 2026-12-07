import JSZip from 'jszip';
import type { FileKind, WorkspaceFile } from '../types/studio';

export function inferKindFromPath(path: string): FileKind {
  const norm = path.replaceAll('\\', '/').replace(/^plugins\/BMCPlayerProfiles\//i, '').replace(/^\//, '');
  if (norm === 'gui.yml') return 'java-main';
  if (norm === 'gui_bedrock.yml') return 'bedrock-main';
  if (norm.startsWith('custom-gui/')) return 'java-custom';
  if (norm.startsWith('bedrock_menus/')) return 'bedrock-custom';
  if (norm.startsWith('webhooks/')) return 'webhook';
  return 'config';
}

export function normalizeImportPath(rawName: string): string {
  return rawName
    .replaceAll('\\', '/')
    .replace(/^.*plugins\/BMCPlayerProfiles\//i, '')
    .replace(/^\/+/, '');
}

export async function exportWorkspaceZip(files: WorkspaceFile[]): Promise<Blob> {
  const zip = new JSZip();
  const root = zip.folder('BMCPlayerProfiles');
  if (!root) {
    throw new Error('Could not create zip folder');
  }
  for (const f of files) {
    root.file(f.path, f.rawYaml);
  }
  return zip.generateAsync({ type: 'blob' });
}

export async function importWorkspaceFiles(fileList: FileList): Promise<WorkspaceFile[]> {
  const imported: WorkspaceFile[] = [];

  for (const file of Array.from(fileList)) {
    if (file.name.toLowerCase().endsWith('.zip')) {
      const zip = await JSZip.loadAsync(file);
      const entries = Object.values(zip.files);
      for (const entry of entries) {
        if (entry.dir || !entry.name.toLowerCase().endsWith('.yml')) continue;
        const cleanPath = normalizeImportPath(entry.name.replace(/^BMCPlayerProfiles\//i, ''));
        if (!cleanPath) continue;
        const rawYaml = await entry.async('string');
        imported.push({
          path: cleanPath,
          kind: inferKindFromPath(cleanPath),
          rawYaml
        });
      }
    } else if (file.name.toLowerCase().endsWith('.yml')) {
      const cleanPath = normalizeImportPath(file.name);
      const rawYaml = await file.text();
      imported.push({
        path: cleanPath,
        kind: inferKindFromPath(cleanPath),
        rawYaml
      });
    }
  }

  return imported;
}

export function triggerDownload(filename: string, content: Blob | string): void {
  const blob = typeof content === 'string' ? new Blob([content], { type: 'text/yaml;charset=utf-8' }) : content;
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = filename;
  document.body.append(anchor);
  anchor.click();
  anchor.remove();
  window.setTimeout(() => URL.revokeObjectURL(url), 1000);
}

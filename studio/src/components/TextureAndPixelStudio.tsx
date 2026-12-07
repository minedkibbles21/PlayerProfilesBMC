import { useEffect, useRef, useState } from 'react';
import { triggerDownload } from '../utils/zipWorkspace';

const SWATCH_PALETTE = [
  '#1b1f27',
  '#2c3340',
  '#455064',
  '#c6ccd6',
  '#ffffff',
  '#ffaa00',
  '#55b8ff',
  '#55ff55',
  '#ff5555'
];

export function TextureAndPixelStudio() {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const [tool, setTool] = useState<'pencil' | 'eraser'>('pencil');
  const [brushColor, setBrushColor] = useState('#ffaa00');
  const [showSlotGrid, setShowSlotGrid] = useState(true);
  const [drawing, setDrawing] = useState(false);

  // GUI Texture Offset Aligner state (mirrors Mode D/E of website-plan.md)
  const [overlayPreviewUrl, setOverlayPreviewUrl] = useState<string | null>(null);
  const [offsetX, setOffsetX] = useState(-8);
  const [offsetY, setOffsetY] = useState(-16);
  const [heightPx, setHeightPx] = useState(256);
  const [ascentPx, setAscentPx] = useState(14);
  const [scalePct, setScalePct] = useState(100);
  const [bedrockScaffold, setBedrockScaffold] = useState('Window');
  const [statusNote, setStatusNote] = useState('');

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;
    ctx.fillStyle = '#252a34';
    ctx.fillRect(0, 0, canvas.width, canvas.height);
    // Draw default 9x3 inner chest outline as starting guide
    ctx.strokeStyle = '#4f5a6e';
    ctx.lineWidth = 2;
    ctx.strokeRect(7, 17, 162, 54);
  }, []);

  const paintCell = (clientX: number, clientY: number) => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;
    const rect = canvas.getBoundingClientRect();
    const x = Math.floor(((clientX - rect.left) / rect.width) * canvas.width);
    const y = Math.floor(((clientY - rect.top) / rect.height) * canvas.height);
    const cell = 2;
    const gx = Math.floor(x / cell) * cell;
    const gy = Math.floor(y / cell) * cell;
    if (tool === 'eraser') {
      ctx.clearRect(gx, gy, cell, cell);
    } else {
      ctx.fillStyle = brushColor;
      ctx.fillRect(gx, gy, cell, cell);
    }
  };

  const syncToAligner = () => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    setOverlayPreviewUrl(canvas.toDataURL('image/png'));
    setStatusNote('Synced pixel canvas into the GUI Offset Aligner.');
  };

  const handlePngUpload = (file: File | undefined) => {
    if (!file) return;
    const url = URL.createObjectURL(file);
    setOverlayPreviewUrl(url);
    setStatusNote(`Loaded custom GUI overlay: ${file.name}`);
  };

  const fontJsonSnippet = JSON.stringify(
    {
      providers: [
        {
          type: 'bitmap',
          file: 'bendersmc:gui/profile_overlay.png',
          ascent: ascentPx,
          height: heightPx,
          chars: ['\\uE101']
        }
      ]
    },
    null,
    2
  );

  return (
    <div className="workbench-split">
      <section className="workbench-panel" aria-label="Pixel menu painter">
        <div className="panel-head">
          <div>
            <h2>Pixel Menu Painter (176x166 container sheet)</h2>
            <p className="panel-meta">Draw overlays snapped to Minecraft 18x18 slot geometry</p>
          </div>
          <div className="panel-actions">
            <button
              type="button"
              className="btn"
              aria-pressed={showSlotGrid}
              onClick={() => setShowSlotGrid((v) => !v)}
            >
              {showSlotGrid ? 'Hide 18px grid' : 'Show 18px grid'}
            </button>
            <button type="button" className="btn btn--primary" onClick={syncToAligner}>
              Send to Aligner
            </button>
          </div>
        </div>

        <div className="perspective-bar">
          <div className="seg-group" role="group" aria-label="Drawing tool">
            <button
              type="button"
              className="seg-btn"
              aria-pressed={tool === 'pencil'}
              onClick={() => setTool('pencil')}
            >
              Pencil
            </button>
            <button
              type="button"
              className="seg-btn"
              aria-pressed={tool === 'eraser'}
              onClick={() => setTool('eraser')}
            >
              Eraser
            </button>
          </div>
          <div className="swatch-row" role="group" aria-label="Brush color">
            {SWATCH_PALETTE.map((hex) => (
              <button
                key={hex}
                type="button"
                className={`swatch-btn ${brushColor === hex ? 'swatch-btn--active' : ''}`}
                style={{ backgroundColor: hex }}
                aria-label={`Select color ${hex}`}
                aria-pressed={brushColor === hex}
                onClick={() => {
                  setTool('pencil');
                  setBrushColor(hex);
                }}
              />
            ))}
          </div>
        </div>

        <div className="pixel-stage">
          <canvas
            ref={canvasRef}
            width={176}
            height={166}
            className={`pixel-canvas ${showSlotGrid ? 'pixel-canvas--grid' : ''}`}
            aria-label="176 by 166 Minecraft container texture canvas"
            onPointerDown={(e) => {
              setDrawing(true);
              paintCell(e.clientX, e.clientY);
            }}
            onPointerMove={(e) => {
              if (drawing) paintCell(e.clientX, e.clientY);
            }}
            onPointerUp={() => setDrawing(false)}
            onPointerLeave={() => setDrawing(false)}
          />
        </div>

        <div className="panel-actions">
          <button
            type="button"
            className="btn"
            onClick={() => {
              const canvas = canvasRef.current;
              if (!canvas) return;
              canvas.toBlob((blob) => {
                if (blob) triggerDownload('profile_overlay.png', blob);
              });
            }}
          >
            Download PNG
          </button>
          <button
            type="button"
            className="btn"
            onClick={() => {
              const canvas = canvasRef.current;
              if (!canvas) return;
              const ctx = canvas.getContext('2d');
              if (!ctx) return;
              ctx.clearRect(0, 0, canvas.width, canvas.height);
              setStatusNote('Cleared pixel canvas.');
            }}
          >
            Clear canvas
          </button>
        </div>
        {statusNote && <p className="panel-meta">{statusNote}</p>}
      </section>

      <aside className="workbench-panel workbench-inspector" aria-label="Custom GUI art aligner">
        <div className="panel-head">
          <h2>GUI Art Aligner &amp; Glyph Export</h2>
          <label className="btn" htmlFor="upload-gui-png">
            Upload PNG
            <input
              id="upload-gui-png"
              type="file"
              accept="image/png"
              className="visually-hidden"
              onChange={(e) => handlePngUpload(e.target.files?.[0])}
            />
          </label>
        </div>

        <div className="aligner-stage">
          <div className="aligner-box">
            {overlayPreviewUrl && (
              <img
                src={overlayPreviewUrl}
                alt="Custom GUI texture alignment preview"
                width={176}
                height={166}
                className="aligner-overlay"
                style={{
                  transform: `translate(${offsetX}px, ${offsetY}px) scale(${scalePct / 100})`
                }}
              />
            )}
            <div className="aligner-slots" aria-hidden="true">
              {Array.from({ length: 27 }, (_, idx) => (
                <div key={idx} className="aligner-slot" />
              ))}
            </div>
          </div>
        </div>

        <div className="inspector-form">
          <div className="form-grid-2">
            <div>
              <label htmlFor="align-x" className="field-label">
                X shift (<span className="mono">{offsetX}px</span>)
              </label>
              <input
                id="align-x"
                type="range"
                min={-64}
                max={64}
                value={offsetX}
                onChange={(e) => setOffsetX(Number(e.target.value))}
              />
            </div>
            <div>
              <label htmlFor="align-y" className="field-label">
                Y shift (<span className="mono">{offsetY}px</span>)
              </label>
              <input
                id="align-y"
                type="range"
                min={-64}
                max={64}
                value={offsetY}
                onChange={(e) => setOffsetY(Number(e.target.value))}
              />
            </div>
          </div>

          <div className="form-grid-2">
            <div>
              <label htmlFor="align-height" className="field-label">
                Glyph height
              </label>
              <input
                id="align-height"
                type="number"
                className="input mono"
                value={heightPx}
                onChange={(e) => setHeightPx(Number(e.target.value) || 256)}
              />
            </div>
            <div>
              <label htmlFor="align-ascent" className="field-label">
                Glyph ascent
              </label>
              <input
                id="align-ascent"
                type="number"
                className="input mono"
                value={ascentPx}
                onChange={(e) => setAscentPx(Number(e.target.value) || 14)}
              />
            </div>
          </div>

          <div className="form-grid-2">
            <div>
              <label htmlFor="align-scale" className="field-label">
                Preview scale ({scalePct}%)
              </label>
              <input
                id="align-scale"
                type="range"
                min={50}
                max={150}
                value={scalePct}
                onChange={(e) => setScalePct(Number(e.target.value))}
              />
            </div>
            <div>
              <label htmlFor="bedrock-mask" className="field-label">
                Bedrock scaffolding mask
              </label>
              <select
                id="bedrock-mask"
                className="select"
                value={bedrockScaffold}
                onChange={(e) => setBedrockScaffold(e.target.value)}
              >
                <option value="Window">Window (full frame)</option>
                <option value="Storage">Storage half only</option>
                <option value="Inventory">Inventory rows only</option>
                <option value="None">None (transparent)</option>
              </select>
            </div>
          </div>

          <div>
            <label htmlFor="glyph-json-out" className="field-label">
              Resource pack font/default.json + title-shift snippet
            </label>
            <textarea
              id="glyph-json-out"
              className="code-editor"
              rows={7}
              readOnly
              value={`${fontJsonSnippet}\n// Bedrock mask: ${bedrockScaffold} | Shift: x=${offsetX}, y=${offsetY}`}
            />
          </div>
        </div>
      </aside>
    </div>
  );
}

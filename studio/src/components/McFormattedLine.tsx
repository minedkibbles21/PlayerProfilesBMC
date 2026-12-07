import type { MockContext } from '../types/studio';
import { parseMinecraftSegments, replacePlaceholders } from '../utils/mcText';

interface McFormattedLineProps {
  text: string;
  context: MockContext;
  defaultColor?: string;
}

export function McFormattedLine({ text, context, defaultColor = '#ffffff' }: McFormattedLineProps) {
  const evaluated = replacePlaceholders(text, context);
  const segments = parseMinecraftSegments(evaluated, defaultColor);

  if (segments.length === 0) {
    return <span>&nbsp;</span>;
  }

  return (
    <>
      {segments.map((seg, idx) => (
        <span
          key={`${idx}-${seg.text}`}
          style={{
            color: seg.color,
            fontWeight: seg.bold ? 700 : 400,
            fontStyle: seg.italic ? 'italic' : 'normal',
            textDecoration: [
              seg.underlined ? 'underline' : '',
              seg.strikethrough ? 'line-through' : ''
            ]
              .filter(Boolean)
              .join(' ') || 'none'
          }}
        >
          {seg.text}
        </span>
      ))}
    </>
  );
}

interface McItemIconProps {
  material: string;
  itemType?: string;
  size?: number;
}

/**
 * Crisp 16x16 grid SVG icons inspired by Minecraft inventory silhouettes.
 */
export function McItemIcon({ material, itemType = 'DUMMY', size = 22 }: McItemIconProps) {
  const upperMat = material.trim().toUpperCase();
  const upperType = itemType.trim().toUpperCase();

  if (upperMat.startsWith('HEAD;')) {
    return (
      <svg width={size} height={size} viewBox="0 0 16 16" shapeRendering="crispEdges" aria-hidden="true">
        <rect x="3" y="3" width="10" height="10" fill="var(--color-accent)" />
        <rect x="4" y="4" width="8" height="2" fill="var(--color-accent-ink)" />
        <rect x="5" y="7" width="2" height="2" fill="var(--color-accent-ink)" />
        <rect x="9" y="7" width="2" height="2" fill="var(--color-accent-ink)" />
        <rect x="6" y="10" width="4" height="2" fill="var(--color-paper-3)" />
      </svg>
    );
  }

  if (upperType === 'HELMET') {
    return (
      <svg width={size} height={size} viewBox="0 0 16 16" shapeRendering="crispEdges" aria-hidden="true">
        <rect x="4" y="3" width="8" height="2" fill="var(--color-cool)" />
        <rect x="3" y="5" width="10" height="5" fill="var(--color-cool)" />
        <rect x="6" y="8" width="4" height="3" fill="var(--color-slot-well)" />
      </svg>
    );
  }

  if (upperType === 'CHESTPLATE') {
    return (
      <svg width={size} height={size} viewBox="0 0 16 16" shapeRendering="crispEdges" aria-hidden="true">
        <rect x="2" y="3" width="4" height="4" fill="var(--color-cool)" />
        <rect x="10" y="3" width="4" height="4" fill="var(--color-cool)" />
        <rect x="4" y="5" width="8" height="8" fill="var(--color-cool)" />
        <rect x="6" y="4" width="4" height="2" fill="var(--color-slot-well)" />
      </svg>
    );
  }

  if (upperType === 'LEGGINGS') {
    return (
      <svg width={size} height={size} viewBox="0 0 16 16" shapeRendering="crispEdges" aria-hidden="true">
        <rect x="4" y="3" width="8" height="3" fill="var(--color-cool)" />
        <rect x="4" y="6" width="3" height="7" fill="var(--color-cool)" />
        <rect x="9" y="6" width="3" height="7" fill="var(--color-cool)" />
      </svg>
    );
  }

  if (upperType === 'BOOTS' || upperMat.includes('BOOTS')) {
    const fillColor = upperMat.includes('GOLD') ? 'var(--color-accent)' : 'var(--color-cool)';
    return (
      <svg width={size} height={size} viewBox="0 0 16 16" shapeRendering="crispEdges" aria-hidden="true">
        <rect x="3" y="5" width="4" height="7" fill={fillColor} />
        <rect x="2" y="10" width="5" height="3" fill={fillColor} />
        <rect x="9" y="5" width="4" height="7" fill={fillColor} />
        <rect x="9" y="10" width="5" height="3" fill={fillColor} />
      </svg>
    );
  }

  if (upperType === 'MAIN_HAND' || upperType === 'OFF_HAND' || upperMat.includes('SWORD') || upperMat.includes('AXE')) {
    const blade = upperType === 'MAIN_HAND' || upperType === 'OFF_HAND' ? 'var(--color-cool)' : 'var(--color-bad)';
    return (
      <svg width={size} height={size} viewBox="0 0 16 16" shapeRendering="crispEdges" aria-hidden="true">
        <rect x="10" y="2" width="4" height="4" fill={blade} />
        <rect x="8" y="4" width="4" height="4" fill={blade} />
        <rect x="6" y="6" width="4" height="4" fill={blade} />
        <rect x="3" y="9" width="4" height="4" fill="var(--color-accent)" />
        <rect x="2" y="12" width="2" height="2" fill="var(--color-muted)" />
      </svg>
    );
  }

  if (upperMat === 'REDSTONE' || upperMat === 'RED_DYE' || upperMat === 'RED_CARPET') {
    return (
      <svg width={size} height={size} viewBox="0 0 16 16" shapeRendering="crispEdges" aria-hidden="true">
        <rect x="6" y="4" width="4" height="2" fill="var(--color-bad)" />
        <rect x="4" y="6" width="8" height="4" fill="var(--color-bad)" />
        <rect x="5" y="10" width="6" height="2" fill="var(--color-bad)" />
        <rect x="7" y="7" width="2" height="2" fill="var(--color-ink)" />
      </svg>
    );
  }

  if (upperMat === 'EMERALD') {
    return (
      <svg width={size} height={size} viewBox="0 0 16 16" shapeRendering="crispEdges" aria-hidden="true">
        <rect x="5" y="3" width="6" height="10" fill="var(--color-ok)" />
        <rect x="4" y="5" width="8" height="6" fill="var(--color-ok)" />
        <rect x="6" y="5" width="2" height="4" fill="var(--color-ink)" />
      </svg>
    );
  }

  if (upperMat === 'SUNFLOWER' || upperMat === 'GOLD_INGOT') {
    return (
      <svg width={size} height={size} viewBox="0 0 16 16" shapeRendering="crispEdges" aria-hidden="true">
        <rect x="5" y="3" width="6" height="10" fill="var(--color-accent)" />
        <rect x="3" y="5" width="10" height="6" fill="var(--color-accent)" />
        <rect x="6" y="6" width="4" height="4" fill="var(--color-accent-ink)" />
      </svg>
    );
  }

  if (upperMat === 'NETHER_STAR') {
    return (
      <svg width={size} height={size} viewBox="0 0 16 16" shapeRendering="crispEdges" aria-hidden="true">
        <rect x="7" y="2" width="2" height="12" fill="var(--color-cool)" />
        <rect x="2" y="7" width="12" height="2" fill="var(--color-cool)" />
        <rect x="5" y="5" width="6" height="6" fill="var(--color-ink)" />
      </svg>
    );
  }

  if (upperMat === 'CHEST') {
    return (
      <svg width={size} height={size} viewBox="0 0 16 16" shapeRendering="crispEdges" aria-hidden="true">
        <rect x="3" y="4" width="10" height="8" fill="var(--color-accent)" />
        <rect x="3" y="7" width="10" height="1" fill="var(--color-accent-ink)" />
        <rect x="7" y="6" width="2" height="3" fill="var(--color-ink)" />
      </svg>
    );
  }

  return (
    <svg width={size} height={size} viewBox="0 0 16 16" shapeRendering="crispEdges" aria-hidden="true">
      <rect x="4" y="4" width="8" height="8" fill="none" stroke="var(--color-ink-2)" strokeWidth="1.5" />
      <rect x="7" y="7" width="2" height="2" fill="var(--color-ink-2)" />
    </svg>
  );
}

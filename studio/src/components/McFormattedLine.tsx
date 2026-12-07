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

const MATERIAL_SHORT_LABEL: Record<string, string> = {
  BLACK_STAINED_GLASS_PANE: 'BGP',
  RED_STAINED_GLASS_PANE: 'RGP',
  NETHER_STAR: 'STAR',
  REDSTONE: 'RST',
  EMERALD: 'EMR',
  SUNFLOWER: 'PAY',
  RED_DYE: 'IGN',
  GOLDEN_BOOTS: 'KICK',
  DIAMOND_AXE: 'BAN',
  DIAMOND_SWORD: 'KILL',
  RED_CARPET: 'MUTE',
  CHEST: 'INV',
  PAPER: 'DOC'
};

export function shortMaterialTag(material: string): string {
  const upper = material.trim().toUpperCase();
  if (upper.startsWith('HEAD;')) return 'HEAD';
  if (upper in MATERIAL_SHORT_LABEL) return MATERIAL_SHORT_LABEL[upper];
  const parts = upper.split('_');
  if (parts.length === 1) return upper.slice(0, 4);
  return parts.map((p) => p[0] ?? '').join('').slice(0, 4);
}

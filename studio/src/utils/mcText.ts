import type { MockContext } from '../types/studio';

export const DEFAULT_MOCK_CONTEXT: MockContext = {
  player: 'Steve',
  target: '9RHC',
  nickname: '~9RHC',
  rank: '&b[Avatar]',
  journeyLevel: '42',
  health: '20.0',
  level: '38',
  world: 'world',
  status: '&aUnlocked',
  combat: '&aSafe',
  category: 'Claim_Griefing',
  reason: 'Breaking claimed builds near spawn',
  args: 'Kicked for griefing',
  ping: '24'
};

export interface FormattedSegment {
  text: string;
  color: string;
  bold: boolean;
  italic: boolean;
  underlined: boolean;
  strikethrough: boolean;
}

const LEGACY_COLORS: Record<string, string> = {
  '0': '#000000',
  '1': '#0000aa',
  '2': '#00aa00',
  '3': '#00aaaa',
  '4': '#aa0000',
  '5': '#aa00aa',
  '6': '#ffaa00',
  '7': '#aaaaaa',
  '8': '#555555',
  '9': '#5555ff',
  a: '#55ff55',
  b: '#55ffff',
  c: '#ff5555',
  d: '#ff55ff',
  e: '#ffff55',
  f: '#ffffff'
};

const BEDROCK_PALETTE: Array<[string, [number, number, number]]> = [
  ['0', [0x00, 0x00, 0x00]],
  ['1', [0x00, 0x00, 0xaa]],
  ['2', [0x00, 0xaa, 0x00]],
  ['3', [0x00, 0xaa, 0xaa]],
  ['4', [0xaa, 0x00, 0x00]],
  ['5', [0xaa, 0x00, 0xaa]],
  ['6', [0xff, 0xaa, 0x00]],
  ['7', [0xaa, 0xaa, 0xaa]],
  ['8', [0x55, 0x55, 0x55]],
  ['9', [0x55, 0x55, 0xff]],
  ['a', [0x55, 0xff, 0x55]],
  ['b', [0x55, 0xff, 0xff]],
  ['c', [0xff, 0x55, 0x55]],
  ['d', [0xff, 0x55, 0xff]],
  ['e', [0xff, 0xff, 0x55]],
  ['f', [0xff, 0xff, 0xff]]
];

const MINI_TO_LEGACY: Record<string, string> = {
  black: '§0',
  dark_blue: '§1',
  dark_green: '§2',
  dark_aqua: '§3',
  dark_red: '§4',
  dark_purple: '§5',
  gold: '§6',
  gray: '§7',
  grey: '§7',
  dark_gray: '§8',
  dark_grey: '§8',
  blue: '§9',
  green: '§a',
  aqua: '§b',
  red: '§c',
  light_purple: '§d',
  yellow: '§e',
  white: '§f',
  bold: '§l',
  b: '§l',
  italic: '§o',
  em: '§o',
  i: '§o',
  reset: '§r'
};

export function replacePlaceholders(raw: string, ctx: MockContext): string {
  if (!raw) return '';
  return raw
    .replaceAll('{player}', ctx.player)
    .replaceAll('{target}', ctx.target)
    .replaceAll('%essentials_nickname%', ctx.nickname)
    .replaceAll('%luckperms_prefix%', ctx.rank)
    .replaceAll('%levelrewards_level%', ctx.journeyLevel)
    .replaceAll('{target_health}', ctx.health)
    .replaceAll('{target_level}', ctx.level)
    .replaceAll('{target_world}', ctx.world)
    .replaceAll('{target_status}', ctx.status)
    .replaceAll('{target_in_combat}', ctx.combat)
    .replaceAll('{category}', ctx.category)
    .replaceAll('{reason}', ctx.reason)
    .replaceAll('{args}', ctx.args)
    .replaceAll('%player_ping%', ctx.ping)
    .replaceAll('%player_is_flying%', 'false')
    .replaceAll('%player_is_sneaking%', 'false')
    .replaceAll('%player_is_sprinting%', 'false')
    .replaceAll('%player_is_op%', 'true');
}

export function nearestBedrockCode(hex: string): string {
  const clean = hex.replace('#', '');
  const r = Number.parseInt(clean.slice(0, 2), 16);
  const g = Number.parseInt(clean.slice(2, 4), 16);
  const b = Number.parseInt(clean.slice(4, 6), 16);
  let best = 'f';
  let minDistance = Number.MAX_SAFE_INTEGER;
  for (const [code, [pr, pg, pb]] of BEDROCK_PALETTE) {
    const dist = (r - pr) ** 2 + (g - pg) ** 2 + (b - pb) ** 2;
    if (dist < minDistance) {
      minDistance = dist;
      best = code;
    }
  }
  return `§${best}`;
}

/**
 * Mirrors BedrockMenu.toBedrockText(...) on the CanvasMC plugin side.
 */
export function toBedrockText(input: string): string {
  if (!input) return '';
  let text = input
    .replace(/(?:&#|\{#|<#)([0-9a-fA-F]{6})[}>]?/g, (_, hex: string) => nearestBedrockCode(hex))
    .replace(/&([0-9a-fA-Fk-oK-OrR])/g, '§$1');

  text = text.replace(/<\/?([a-zA-Z0-9_]+)(?::[^>]*)?>/g, (_, tagName: string) => {
    const key = tagName.toLowerCase();
    return MINI_TO_LEGACY[key] ?? '';
  });
  return text.replace(/<\/?[a-zA-Z0-9_#/:!-]+>/g, '');
}

export function stripMinecraftColors(input: string): string {
  if (!input) return '';
  return input
    .replace(/(?:&#|\{#|<#)([0-9a-fA-F]{6})[}>]?/g, '')
    .replace(/[&§][0-9a-fA-Fk-oK-OrRxX]/g, '')
    .replace(/<\/?[a-zA-Z0-9_#/:!-]+>/g, '');
}

export function parseMinecraftSegments(input: string, defaultColor = '#ffffff'): FormattedSegment[] {
  if (!input) return [];
  const normalized = input
    .replace(/(?:&#|\{#|<#)([0-9a-fA-F]{6})[}>]?/g, '\u0001$1;')
    .replace(/<\/([a-zA-Z0-9_]+)>/g, '§r')
    .replace(/<([a-zA-Z0-9_]+)(?::[^>]*)?>/g, (_, tag: string) => MINI_TO_LEGACY[tag.toLowerCase()] ?? '');

  const segments: FormattedSegment[] = [];
  let color = defaultColor;
  let bold = false;
  let italic = false;
  let underlined = false;
  let strikethrough = false;
  let buf = '';

  const flush = () => {
    if (buf.length > 0) {
      segments.push({ text: buf, color, bold, italic, underlined, strikethrough });
      buf = '';
    }
  };

  for (let i = 0; i < normalized.length; i += 1) {
    const ch = normalized[i];
    if (ch === '\u0001' && i + 7 < normalized.length && normalized[i + 7] === ';') {
      flush();
      color = `#${normalized.slice(i + 1, i + 7)}`;
      bold = false;
      italic = false;
      underlined = false;
      strikethrough = false;
      i += 7;
      continue;
    }
    if ((ch === '&' || ch === '§') && i + 1 < normalized.length) {
      const code = normalized[i + 1].toLowerCase();
      if (code in LEGACY_COLORS) {
        flush();
        color = LEGACY_COLORS[code];
        bold = false;
        italic = false;
        underlined = false;
        strikethrough = false;
        i += 1;
        continue;
      }
      if (code === 'l') {
        flush();
        bold = true;
        i += 1;
        continue;
      }
      if (code === 'o') {
        flush();
        italic = true;
        i += 1;
        continue;
      }
      if (code === 'n') {
        flush();
        underlined = true;
        i += 1;
        continue;
      }
      if (code === 'm') {
        flush();
        strikethrough = true;
        i += 1;
        continue;
      }
      if (code === 'r') {
        flush();
        color = defaultColor;
        bold = false;
        italic = false;
        underlined = false;
        strikethrough = false;
        i += 1;
        continue;
      }
    }
    buf += ch;
  }
  flush();
  return segments;
}

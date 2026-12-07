import { useMemo } from 'react';

type SpriteDef = {
  palette: Record<string, string>;
  rows: string[];
};

const SPRITES: Record<string, SpriteDef> = {
  PLAYER_HEAD: {
    palette: {
      '.': 'transparent',
      o: '#1a1412',
      h: '#4e342e',
      s: '#d7a98c',
      d: '#b88367',
      w: '#f4f4f4',
      e: '#3b4cca',
      m: '#8d5544'
    },
    rows: [
      '................',
      '..oooooooooooo..',
      '.ohhhhhhhhhhhho.',
      '.ohhhhhhhhhhhho.',
      '.ohhhsssssshhho.',
      '.ohssssssssssho.',
      '.osssssssssssso.',
      '.osssweeeewssso.',
      '.osssssssssssso.',
      '.osssssddssssso.',
      '.ossssmmmmsssso.',
      '.osdddmmmmdddso.',
      '..oddddddddddo..',
      '..oooooooooooo..',
      '................',
      '................'
    ]
  },
  RED_GLASS_PANE: {
    palette: {
      '.': 'transparent',
      b: '#7a1f1f',
      r: '#b83232',
      l: '#e05c5c',
      w: '#f4b5b5'
    },
    rows: [
      '................',
      '..bbbbbbbbbbbb..',
      '.bllllllllllllb.',
      '.blwrrrrrrrrrlb.',
      '.blwrrrrrrrrrlb.',
      '.brrrwrrrrrrrlb.',
      '.brrrwrrrrrrrlb.',
      '.brrrrrrrrrrrrb.',
      '.brrrrrrrrrrrrb.',
      '.brrrrrrwrrrrrb.',
      '.brrrrrrrwrrrrb.',
      '.brrrrrrrrrrrrb.',
      '.bllllllllllllb.',
      '..bbbbbbbbbbbb..',
      '................',
      '................'
    ]
  },
  BLACK_GLASS_PANE: {
    palette: {
      '.': 'transparent',
      b: '#18181b',
      k: '#27272e',
      g: '#3f3f4a',
      s: '#5b5b6b'
    },
    rows: [
      '................',
      '..bbbbbbbbbbbb..',
      '.bggggggggggggb.',
      '.bgskkkkkkkkkkb.',
      '.bgskkkkkkkkkkb.',
      '.bkkkskkkkkkkkb.',
      '.bkkkkkkkkkkkkb.',
      '.bkkkkkkkkkkkkb.',
      '.bkkkkkkkkkkkkb.',
      '.bkkkkkkkskkkkb.',
      '.bkkkkkkkkkkkkb.',
      '.bkkkkkkkkkkkkb.',
      '.bggggggggggggb.',
      '..bbbbbbbbbbbb..',
      '................',
      '................'
    ]
  },
  REDSTONE: {
    palette: {
      '.': 'transparent',
      d: '#7f0000',
      r: '#dc1414',
      h: '#ff5252',
      w: '#ffcdd2'
    },
    rows: [
      '................',
      '................',
      '......dddd......',
      '....ddrrrrdd....',
      '...drhhwhhrrd...',
      '..drhhwhhhrrrd..',
      '..drrhrrrrrrdd..',
      '.ddrrrrrrrrrddd.',
      '.drrrrhhrrrrrrd.',
      '..drrhhwhhrrdd..',
      '..ddrrrrrrrrdd..',
      '...dddrrrrddd...',
      '.....dddddd.....',
      '................',
      '................',
      '................'
    ]
  },
  EMERALD: {
    palette: {
      '.': 'transparent',
      o: '#0c3b1e',
      d: '#138a3f',
      g: '#2ecc71',
      l: '#a3f7b5',
      w: '#e8fff0'
    },
    rows: [
      '................',
      '.....oooooo.....',
      '....ollllllo....',
      '...olwgggggdo...',
      '..olwgggggggdo..',
      '..olggddddggdo..',
      '..ogggddddggdo..',
      '..ogggddddggdo..',
      '..odggggggggdo..',
      '..oddddddddddo..',
      '...oddddddddo...',
      '....oddddddo....',
      '.....oooooo.....',
      '................',
      '................',
      '................'
    ]
  },
  SUNFLOWER: {
    palette: {
      '.': 'transparent',
      y: '#ffca28',
      o: '#f57c00',
      b: '#5d4037',
      d: '#3e2723',
      g: '#43a047',
      k: '#2e7d32'
    },
    rows: [
      '................',
      '....yy..yy......',
      '..yyyyooyyyy....',
      '..yyoobbooyy....',
      '.yyoobddbooyy...',
      '.yyobddddboyy...',
      '.yyoobddbooyy...',
      '..yyoobbooyy....',
      '..yyyyooyyyy....',
      '....yy..yy......',
      '......gg........',
      '.....gkgg.......',
      '......ggk.......',
      '......gg........',
      '................',
      '................'
    ]
  },
  RED_DYE: {
    palette: {
      '.': 'transparent',
      o: '#5c1010',
      r: '#c62828',
      l: '#ef5350',
      w: '#ffebee'
    },
    rows: [
      '................',
      '................',
      '.....ooooo......',
      '....olllllo.....',
      '...olwrrrrro....',
      '..olrrrrrrrrro..',
      '..orrrrrrrrrro..',
      '..orrrrrrrrrro..',
      '..orrrrrrllro...',
      '...orrrrrrro....',
      '....orrrrro.....',
      '.....ooooo......',
      '................',
      '................',
      '................',
      '................'
    ]
  },
  NETHER_STAR: {
    palette: {
      '.': 'transparent',
      o: '#5e6b85',
      b: '#c7d8ff',
      w: '#f4f8ff',
      c: '#fff7cc',
      y: '#ffea85'
    },
    rows: [
      '.......oo.......',
      '......owwo......',
      '......owwo......',
      '.....obbbbo.....',
      '...oobbccbbbo...',
      '..oobbcyyccbbo..',
      '.owwbbcyyccbww..',
      'owwbbccyyccbbwwo',
      '.owwbbccccbbwwo.',
      '..oobbccccbbo...',
      '...oobbccbbbo...',
      '.....obbbbo.....',
      '......owwo......',
      '......owwo......',
      '.......oo.......',
      '................'
    ]
  },
  HELMET: {
    palette: { '.': 'transparent', o: '#263238', m: '#90a4ae', l: '#cfd8dc', d: '#546e7a' },
    rows: [
      '................',
      '....oooooooo....',
      '...olllllllmo...',
      '..olmmmmmmmmmo..',
      '..ommmmmmmmmmo..',
      '..ommmddddmmmo..',
      '..ommmooooommo..',
      '..ommo....ommo..',
      '..ommo....ommo..',
      '..oooo....oooo..',
      '................',
      '................',
      '................',
      '................',
      '................',
      '................'
    ]
  },
  CHESTPLATE: {
    palette: { '.': 'transparent', o: '#263238', m: '#90a4ae', l: '#cfd8dc', d: '#546e7a' },
    rows: [
      '................',
      '.oooo......oooo.',
      'olllmo....omllmo',
      'ommmmooooooommmo',
      'ommmmmmmmmmmmmmo',
      'ooddmmmmmmmmddoo',
      '..ommmddddmmmo..',
      '..ommmddddmmmo..',
      '..ommmmmmmmmmo..',
      '..ommmmmmmmmmo..',
      '..omddddddddmo..',
      '..oooooooooooo..',
      '................',
      '................',
      '................',
      '................'
    ]
  },
  LEGGINGS: {
    palette: { '.': 'transparent', o: '#263238', m: '#90a4ae', l: '#cfd8dc', d: '#546e7a' },
    rows: [
      '................',
      '..oooooooooooo..',
      '..olllllllllmo..',
      '..ommmddddmmmo..',
      '..ommooooooomo..',
      '..ommo....ommo..',
      '..ommo....ommo..',
      '..ommo....ommo..',
      '..omdo....omdo..',
      '..omdo....omdo..',
      '..omdo....omdo..',
      '..oooo....oooo..',
      '................',
      '................',
      '................',
      '................'
    ]
  },
  BOOTS: {
    palette: { '.': 'transparent', o: '#263238', m: '#90a4ae', l: '#cfd8dc', d: '#546e7a' },
    rows: [
      '................',
      '................',
      '..ooooo..ooooo..',
      '..ollmo..ollmo..',
      '..ommmo..ommmo..',
      '..ommmo..ommmo..',
      '.oommdo..ommmdoo',
      'olllmdo..ollmmdo',
      'odddddo..odddddo',
      'ooooooo..ooooooo',
      '................',
      '................',
      '................',
      '................',
      '................',
      '................'
    ]
  },
  GOLD_BOOTS: {
    palette: { '.': 'transparent', o: '#5d4037', m: '#fbc02d', l: '#fff176', d: '#f57f17' },
    rows: [
      '................',
      '................',
      '..ooooo..ooooo..',
      '..ollmo..ollmo..',
      '..ommmo..ommmo..',
      '..ommmo..ommmo..',
      '.oommdo..ommmdoo',
      'olllmdo..ollmmdo',
      'odddddo..odddddo',
      'ooooooo..ooooooo',
      '................',
      '................',
      '................',
      '................',
      '................',
      '................'
    ]
  },
  SWORD: {
    palette: { '.': 'transparent', o: '#102a30', d: '#16879c', c: '#4dd0e1', w: '#e0f7fa', g: '#6d4c41', y: '#ffd54f' },
    rows: [
      '............ooo.',
      '...........ocwo.',
      '..........ocwco.',
      '.........ocwco..',
      '........ocwco...',
      '.......ocwco....',
      '......ocwco.....',
      '..oo.ocwco......',
      '.oyyocwco.......',
      '..ooyyco........',
      '...oyyyo........',
      '..oggoyyo.......',
      '.oggo..oo.......',
      '.ooo............',
      '................',
      '................'
    ]
  },
  AXE: {
    palette: { '.': 'transparent', o: '#102a30', d: '#16879c', c: '#4dd0e1', w: '#e0f7fa', g: '#6d4c41' },
    rows: [
      '........ooooo...',
      '.......ocwwcco..',
      '......occccddo..',
      '......occcoggo..',
      '.......oooggo...',
      '........oggo....',
      '.......oggo.....',
      '......oggo......',
      '.....oggo.......',
      '....oggo........',
      '...oggo.........',
      '..oggo..........',
      '..ooo...........',
      '................',
      '................',
      '................'
    ]
  },
  CARPET: {
    palette: { '.': 'transparent', o: '#5c1010', r: '#d32f2f', l: '#ef5350', d: '#9a1c1c' },
    rows: [
      '................',
      '................',
      '................',
      '....oooooooo....',
      '..oolllllllloo..',
      '.olrrrrrrrrrrlo.',
      '.orrrrrrrrrrrro.',
      '.oddddddddddddo.',
      '..oooooooooooo..',
      '................',
      '................',
      '................',
      '................',
      '................',
      '................',
      '................'
    ]
  },
  CHEST: {
    palette: { '.': 'transparent', o: '#3e2723', w: '#b07a3b', l: '#d49a54', d: '#825525', s: '#cfd8dc' },
    rows: [
      '................',
      '..oooooooooooo..',
      '.ollllllllllllo.',
      '.owwwwwwwwwwwwo.',
      '.owwwwwsswwwwwo.',
      '.ooooooosoooooo.',
      '.odddddssdddddo.',
      '.owwwwwwwwwwwwo.',
      '.owwwwwwwwwwwwo.',
      '.oddddddddddddo.',
      '.oddddddddddddo.',
      '..oooooooooooo..',
      '................',
      '................',
      '................',
      '................'
    ]
  },
  PAPER: {
    palette: { '.': 'transparent', o: '#5c616a', w: '#f1f3f5', s: '#d0d5dd', l: '#98a2b3' },
    rows: [
      '................',
      '.....ooooooo....',
      '....owwwwwwwo...',
      '....owllllwwo...',
      '...owwwwwwwwo...',
      '...owlllllwo....',
      '..owwwwwwwwo....',
      '..owlllllwwo....',
      '..owwwwwwwo.....',
      '..ossssssso.....',
      '...ooooooo......',
      '................',
      '................',
      '................',
      '................',
      '................'
    ]
  },
  ARROW: {
    palette: { '.': 'transparent', o: '#2f2f35', s: '#cfd8dc', w: '#8d6e63', f: '#f1f3f5' },
    rows: [
      '..........oooo..',
      '.........osssso.',
      '........ossssso.',
      '........owosso..',
      '.......owwooo...',
      '......owwo......',
      '.....owwo.......',
      '....owwo........',
      '...owwo.........',
      '..offo..........',
      '.offfo..........',
      '.offo...........',
      '..oo............',
      '................',
      '................',
      '................'
    ]
  },
  DEFAULT_BLOCK: {
    palette: { '.': 'transparent', o: '#3a3f4a', l: '#a6b0c3', m: '#737d91', d: '#505868' },
    rows: [
      '................',
      '....oooooooo....',
      '..oolllllllloo..',
      '.ollllllllllllo.',
      '.olmmmmmmmmmmmo.',
      '.ommmmmmmmmmmmo.',
      '.ommmmddddmmmmo.',
      '.ommmddddddmmmo.',
      '.oddddddddddddo.',
      '..ooddddddddoo..',
      '....oooooooo....',
      '................',
      '................',
      '................',
      '................',
      '................'
    ]
  }
};

const SPRITE_URL_CACHE = new Map<string, string>();

function pickSpriteKey(material: string, itemType: string): keyof typeof SPRITES {
  const m = material.trim().toUpperCase();
  const t = itemType.trim().toUpperCase();

  if (m.startsWith('HEAD;')) return 'PLAYER_HEAD';
  if (m.includes('BLACK_STAINED_GLASS')) return 'BLACK_GLASS_PANE';
  if (m.includes('RED_STAINED_GLASS')) return 'RED_GLASS_PANE';
  if (m === 'REDSTONE') return 'REDSTONE';
  if (m === 'EMERALD') return 'EMERALD';
  if (m === 'SUNFLOWER' || m === 'GOLD_INGOT') return 'SUNFLOWER';
  if (m === 'RED_DYE') return 'RED_DYE';
  if (m === 'NETHER_STAR') return 'NETHER_STAR';
  if (m === 'GOLDEN_BOOTS') return 'GOLD_BOOTS';
  if (m.includes('AXE')) return 'AXE';
  if (m.includes('SWORD')) return 'SWORD';
  if (m.includes('CARPET')) return 'CARPET';
  if (m === 'CHEST') return 'CHEST';
  if (m === 'PAPER') return 'PAPER';
  if (m === 'ARROW') return 'ARROW';
  if (t === 'HELMET') return 'HELMET';
  if (t === 'CHESTPLATE') return 'CHESTPLATE';
  if (t === 'LEGGINGS') return 'LEGGINGS';
  if (t === 'BOOTS') return 'BOOTS';
  if (t === 'MAIN_HAND' || t === 'OFF_HAND') return 'SWORD';
  return 'DEFAULT_BLOCK';
}

function renderSpriteDataUrl(key: keyof typeof SPRITES): string {
  const existing = SPRITE_URL_CACHE.get(key);
  if (existing) return existing;

  const def = SPRITES[key];
  const canvas = document.createElement('canvas');
  canvas.width = 16;
  canvas.height = 16;
  const ctx = canvas.getContext('2d');
  if (!ctx) return '';

  for (let y = 0; y < 16; y += 1) {
    const row = def.rows[y] ?? '';
    for (let x = 0; x < 16; x += 1) {
      const ch = row[x] ?? '.';
      const fill = def.palette[ch];
      if (!fill || fill === 'transparent') continue;
      ctx.fillStyle = fill;
      ctx.fillRect(x, y, 1, 1);
    }
  }

  const url = canvas.toDataURL('image/png');
  SPRITE_URL_CACHE.set(key, url);
  return url;
}

interface McItemSpriteProps {
  material: string;
  itemType?: string;
  size?: number;
}

export function McItemSprite({ material, itemType = 'DUMMY', size = 32 }: McItemSpriteProps) {
  const key = pickSpriteKey(material, itemType);
  const src = useMemo(() => renderSpriteDataUrl(key), [key]);
  return (
    <img
      src={src}
      width={size}
      height={size}
      alt=""
      className="mc-sprite"
    />
  );
}

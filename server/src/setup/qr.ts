// A small QR code encoder: byte mode, error correction level L, versions 1 to 10,
// always mask 0. That is enough for a setup link of up to 271 bytes, and every
// reader decodes any mask. See ISO/IEC 18004 for the tables below.

interface Layout {
  ecPerBlock: number;
  // [number of blocks, data codewords per block]
  blocks: [number, number][];
  alignment: number[];
}

const LAYOUTS: Layout[] = [
  { ecPerBlock: 7, blocks: [[1, 19]], alignment: [] },
  { ecPerBlock: 10, blocks: [[1, 34]], alignment: [6, 18] },
  { ecPerBlock: 15, blocks: [[1, 55]], alignment: [6, 22] },
  { ecPerBlock: 20, blocks: [[1, 80]], alignment: [6, 26] },
  { ecPerBlock: 26, blocks: [[1, 108]], alignment: [6, 30] },
  { ecPerBlock: 18, blocks: [[2, 68]], alignment: [6, 34] },
  { ecPerBlock: 20, blocks: [[2, 78]], alignment: [6, 22, 38] },
  { ecPerBlock: 24, blocks: [[2, 97]], alignment: [6, 24, 42] },
  { ecPerBlock: 30, blocks: [[2, 116]], alignment: [6, 26, 46] },
  { ecPerBlock: 18, blocks: [[2, 68], [2, 69]], alignment: [6, 28, 50] },
];

function dataCapacity(layout: Layout): number {
  return layout.blocks.reduce((total, [count, size]) => total + count * size, 0);
}

function toBits(value: number, length: number): number[] {
  const bits: number[] = [];
  for (let i = length - 1; i >= 0; i--) {
    bits.push((value >>> i) & 1);
  }
  return bits;
}

function encodeData(text: string): { version: number; codewords: number[] } {
  const bytes = new TextEncoder().encode(text);
  const version = LAYOUTS.findIndex((layout, index) => {
    const countBits = index < 9 ? 8 : 16;
    return 4 + countBits + bytes.length * 8 <= dataCapacity(layout) * 8;
  });
  if (version === -1) {
    throw new Error("text is too long for the QR encoder");
  }
  const layout = LAYOUTS[version];
  const bits = [...toBits(0b0100, 4), ...toBits(bytes.length, version < 9 ? 8 : 16)];
  for (const byte of bytes) {
    bits.push(...toBits(byte, 8));
  }
  const capacityBits = dataCapacity(layout) * 8;
  bits.push(...toBits(0, Math.min(4, capacityBits - bits.length)));
  while (bits.length % 8 !== 0) {
    bits.push(0);
  }
  const codewords: number[] = [];
  for (let i = 0; i < bits.length; i += 8) {
    codewords.push(parseInt(bits.slice(i, i + 8).join(""), 2));
  }
  for (let pad = 0xec; codewords.length < dataCapacity(layout); pad ^= 0xec ^ 0x11) {
    codewords.push(pad);
  }
  return { version: version + 1, codewords };
}

// Arithmetic in GF(256) with the QR polynomial 0x11d.
const EXP: number[] = [];
const LOG: number[] = [];
for (let i = 0, value = 1; i < 255; i++) {
  EXP[i] = value;
  LOG[value] = i;
  value <<= 1;
  if (value & 0x100) {
    value ^= 0x11d;
  }
}

function multiply(a: number, b: number): number {
  return a === 0 || b === 0 ? 0 : EXP[(LOG[a] + LOG[b]) % 255];
}

function reedSolomon(data: number[], ecCount: number): number[] {
  let generator = [1];
  for (let i = 0; i < ecCount; i++) {
    const next = new Array<number>(generator.length + 1).fill(0);
    generator.forEach((coefficient, j) => {
      next[j] ^= coefficient;
      next[j + 1] ^= multiply(coefficient, EXP[i]);
    });
    generator = next;
  }
  const remainder = new Array<number>(ecCount).fill(0);
  for (const byte of data) {
    const factor = byte ^ remainder[0];
    remainder.shift();
    remainder.push(0);
    for (let j = 0; j < ecCount; j++) {
      remainder[j] ^= multiply(generator[j + 1], factor);
    }
  }
  return remainder;
}

function interleave(codewords: number[], layout: Layout): number[] {
  const dataBlocks: number[][] = [];
  let offset = 0;
  for (const [count, size] of layout.blocks) {
    for (let i = 0; i < count; i++) {
      dataBlocks.push(codewords.slice(offset, offset + size));
      offset += size;
    }
  }
  const ecBlocks = dataBlocks.map((block) => reedSolomon(block, layout.ecPerBlock));
  const result: number[] = [];
  const longest = Math.max(...dataBlocks.map((block) => block.length));
  for (let i = 0; i < longest; i++) {
    for (const block of dataBlocks) {
      if (i < block.length) {
        result.push(block[i]);
      }
    }
  }
  for (let i = 0; i < layout.ecPerBlock; i++) {
    for (const block of ecBlocks) {
      result.push(block[i]);
    }
  }
  return result;
}

// BCH code: appends the error-correcting remainder that format and version bits carry.
function bch(value: number, remainderBits: number, generator: number): number {
  let remainder = value;
  for (let i = 0; i < remainderBits; i++) {
    remainder = (remainder << 1) ^ ((remainder >>> (remainderBits - 1)) * generator);
  }
  return (value << remainderBits) | remainder;
}

function buildMatrix(version: number, codewords: number[]): boolean[][] {
  const size = 17 + 4 * version;
  const dark: boolean[][] = Array.from({ length: size }, () => new Array<boolean>(size).fill(false));
  const reserved: boolean[][] = Array.from({ length: size }, () => new Array<boolean>(size).fill(false));
  const setFunction = (x: number, y: number, value: boolean) => {
    if (x >= 0 && y >= 0 && x < size && y < size) {
      dark[y][x] = value;
      reserved[y][x] = true;
    }
  };

  for (let i = 0; i < size; i++) {
    setFunction(6, i, i % 2 === 0);
    setFunction(i, 6, i % 2 === 0);
  }
  for (const [x, y] of [[3, 3], [size - 4, 3], [3, size - 4]]) {
    for (let dy = -4; dy <= 4; dy++) {
      for (let dx = -4; dx <= 4; dx++) {
        const distance = Math.max(Math.abs(dx), Math.abs(dy));
        setFunction(x + dx, y + dy, distance !== 2 && distance !== 4);
      }
    }
  }
  const centers = LAYOUTS[version - 1].alignment;
  centers.forEach((x, i) => {
    centers.forEach((y, j) => {
      const onFinder = (i === 0 && j === 0) || (i === 0 && j === centers.length - 1) || (i === centers.length - 1 && j === 0);
      if (onFinder) {
        return;
      }
      for (let dy = -2; dy <= 2; dy++) {
        for (let dx = -2; dx <= 2; dx++) {
          setFunction(x + dx, y + dy, Math.max(Math.abs(dx), Math.abs(dy)) !== 1);
        }
      }
    });
  });

  // Level L is 01, mask 0 is 000.
  const format = bch(0b01000, 10, 0x537) ^ 0x5412;
  const formatBit = (i: number) => ((format >>> i) & 1) === 1;
  for (let i = 0; i <= 5; i++) setFunction(8, i, formatBit(i));
  setFunction(8, 7, formatBit(6));
  setFunction(8, 8, formatBit(7));
  setFunction(7, 8, formatBit(8));
  for (let i = 9; i < 15; i++) setFunction(14 - i, 8, formatBit(i));
  for (let i = 0; i < 8; i++) setFunction(size - 1 - i, 8, formatBit(i));
  for (let i = 8; i < 15; i++) setFunction(8, size - 15 + i, formatBit(i));
  setFunction(8, size - 8, true);

  if (version >= 7) {
    const versionBits = bch(version, 12, 0x1f25);
    for (let i = 0; i < 18; i++) {
      const value = ((versionBits >>> i) & 1) === 1;
      const a = size - 11 + (i % 3);
      const b = Math.floor(i / 3);
      setFunction(a, b, value);
      setFunction(b, a, value);
    }
  }

  // Data goes in two-column strips, zig-zagging up and down from the bottom right.
  let bitIndex = 0;
  for (let right = size - 1; right >= 1; right -= 2) {
    if (right === 6) {
      right = 5;
    }
    for (let step = 0; step < size; step++) {
      for (let column = 0; column < 2; column++) {
        const x = right - column;
        const y = ((right + 1) & 2) === 0 ? size - 1 - step : step;
        if (reserved[y][x]) {
          continue;
        }
        const bit = bitIndex < codewords.length * 8 && ((codewords[bitIndex >>> 3] >>> (7 - (bitIndex & 7))) & 1) === 1;
        dark[y][x] = bit !== ((x + y) % 2 === 0);
        bitIndex++;
      }
    }
  }
  return dark;
}

export function qrSvg(text: string): string {
  const { version, codewords } = encodeData(text);
  const matrix = buildMatrix(version, interleave(codewords, LAYOUTS[version - 1]));
  const quietZone = 4;
  const side = matrix.length + 2 * quietZone;
  let path = "";
  matrix.forEach((row, y) => {
    row.forEach((isDark, x) => {
      if (isDark) {
        path += `M${x + quietZone} ${y + quietZone}h1v1h-1z`;
      }
    });
  });
  return (
    `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${side} ${side}" role="img" aria-label="QR code of the setup link" shape-rendering="crispEdges">` +
    `<rect width="${side}" height="${side}" fill="#fff"/><path d="${path}" fill="#000"/></svg>`
  );
}

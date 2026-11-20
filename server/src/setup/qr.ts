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
    const next = Array.from({ length: generator.length + 1 }, () => 0);
    generator.forEach((coefficient, j) => {
      next[j] ^= coefficient;
      next[j + 1] ^= multiply(coefficient, EXP[i]);
    });
    generator = next;
  }
  const remainder = Array.from({ length: ecCount }, () => 0);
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

// "reserved" marks the modules that are not data: patterns, timing and format/version bits.
interface Grid {
  size: number;
  dark: boolean[][];
  reserved: boolean[][];
}

function createGrid(size: number): Grid {
  const blank = () => Array.from({ length: size }, () => Array.from({ length: size }, () => false));
  return { size, dark: blank(), reserved: blank() };
}

function setFunction(grid: Grid, x: number, y: number, value: boolean): void {
  if (x < 0 || y < 0 || x >= grid.size || y >= grid.size) {
    return;
  }
  grid.dark[y][x] = value;
  grid.reserved[y][x] = true;
}

function drawTiming(grid: Grid): void {
  for (let i = 0; i < grid.size; i++) {
    setFunction(grid, 6, i, i % 2 === 0);
    setFunction(grid, i, 6, i % 2 === 0);
  }
}

// Concentric squares around (x, y), out to the given radius.
function drawSquares(grid: Grid, [x, y]: [number, number], radius: number, isDark: (distance: number) => boolean): void {
  for (let dy = -radius; dy <= radius; dy++) {
    for (let dx = -radius; dx <= radius; dx++) {
      setFunction(grid, x + dx, y + dy, isDark(Math.max(Math.abs(dx), Math.abs(dy))));
    }
  }
}

function drawFinders(grid: Grid): void {
  const far = grid.size - 4;
  for (const center of [[3, 3], [far, 3], [3, far]] as [number, number][]) {
    drawSquares(grid, center, 4, (distance) => distance !== 2 && distance !== 4);
  }
}

function overlapsFinder(i: number, j: number, last: number): boolean {
  return (i === 0 && (j === 0 || j === last)) || (i === last && j === 0);
}

function drawAlignment(grid: Grid, version: number): void {
  const centers = LAYOUTS[version - 1].alignment;
  for (const [i, x] of centers.entries()) {
    for (const [j, y] of centers.entries()) {
      if (!overlapsFinder(i, j, centers.length - 1)) {
        drawSquares(grid, [x, y], 2, (distance) => distance !== 1);
      }
    }
  }
}

function drawFormat(grid: Grid): void {
  const { size } = grid;
  // Level L is 01, mask 0 is 000.
  const format = bch(0b01000, 10, 0x537) ^ 0x5412;
  const bit = (i: number) => ((format >>> i) & 1) === 1;
  for (let i = 0; i <= 5; i++) setFunction(grid, 8, i, bit(i));
  setFunction(grid, 8, 7, bit(6));
  setFunction(grid, 8, 8, bit(7));
  setFunction(grid, 7, 8, bit(8));
  for (let i = 9; i < 15; i++) setFunction(grid, 14 - i, 8, bit(i));
  for (let i = 0; i < 8; i++) setFunction(grid, size - 1 - i, 8, bit(i));
  for (let i = 8; i < 15; i++) setFunction(grid, 8, size - 15 + i, bit(i));
  setFunction(grid, 8, size - 8, true);
}

function drawVersion(grid: Grid, version: number): void {
  if (version < 7) {
    return;
  }
  const bits = bch(version, 12, 0x1f25);
  for (let i = 0; i < 18; i++) {
    const value = ((bits >>> i) & 1) === 1;
    const a = grid.size - 11 + (i % 3);
    const b = Math.floor(i / 3);
    setFunction(grid, a, b, value);
    setFunction(grid, b, a, value);
  }
}

// The data columns, two modules wide, are read from the right edge to the left,
// zig-zagging up and down. The column at x = 6 belongs to the timing pattern, so
// the strips left of it shift by one.
function stripPositions(size: number, right: number): [number, number][] {
  const upward = ((right + 1) & 2) === 0;
  const positions: [number, number][] = [];
  for (let step = 0; step < size; step++) {
    const y = upward ? size - 1 - step : step;
    positions.push([right, y], [right - 1, y]);
  }
  return positions;
}

function dataPositions(grid: Grid): [number, number][] {
  const strips = Array.from({ length: (grid.size - 1) / 2 }, (_, i) => grid.size - 1 - 2 * i);
  return strips
    .map((right) => (right <= 6 ? right - 1 : right))
    .flatMap((right) => stripPositions(grid.size, right))
    .filter(([x, y]) => !grid.reserved[y][x]);
}

// Mask 0 flips every module where x + y is even.
function applyMask(x: number, y: number, bit: boolean): boolean {
  return bit !== ((x + y) % 2 === 0);
}

function placeData(grid: Grid, codewords: number[]): void {
  dataPositions(grid).forEach(([x, y], index) => {
    const bit = index < codewords.length * 8 && ((codewords[index >>> 3] >>> (7 - (index & 7))) & 1) === 1;
    grid.dark[y][x] = applyMask(x, y, bit);
  });
}

function buildMatrix(version: number, codewords: number[]): boolean[][] {
  const grid = createGrid(17 + 4 * version);
  drawTiming(grid);
  drawFinders(grid);
  drawAlignment(grid, version);
  drawFormat(grid);
  drawVersion(grid, version);
  placeData(grid, codewords);
  return grid.dark;
}

export function qrMatrix(text: string): boolean[][] {
  const { version, codewords } = encodeData(text);
  return buildMatrix(version, interleave(codewords, LAYOUTS[version - 1]));
}

export function qrSvg(text: string): string {
  const matrix = qrMatrix(text);
  const quietZone = 4;
  const side = matrix.length + 2 * quietZone;
  let path = "";
  for (const [y, row] of matrix.entries()) {
    for (const [x, isDark] of row.entries()) {
      if (isDark) {
        path += `M${x + quietZone} ${y + quietZone}h1v1h-1z`;
      }
    }
  }
  return (
    `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${side} ${side}" role="img" aria-label="QR code of the setup link" shape-rendering="crispEdges">` +
    `<rect width="${side}" height="${side}" fill="#fff"/><path d="${path}" fill="#000"/></svg>`
  );
}

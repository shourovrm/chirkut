import { expect, test } from "vitest";
import { sha256, toBase64Url } from "../src/lib/bytes";
import { qrMatrix, qrSvg } from "../src/setup/qr";

function side(svg: string): number {
  return Number(/viewBox="0 0 (\d+)/.exec(svg)?.[1]);
}

function rowsOf(text: string): string[] {
  return qrMatrix(text).map((row) => row.map((isDark) => (isDark ? "#" : ".")).join(""));
}

async function fingerprint(text: string): Promise<string> {
  return toBase64Url(await sha256(new TextEncoder().encode(rowsOf(text).join("\n"))));
}

test("the QR code is an inline SVG whose size grows with the text", () => {
  const small = qrSvg("hi");
  const large = qrSvg("chirkut://setup?server=https://example.workers.dev&code=" + "a".repeat(43));
  expect(small).toContain("<svg");
  expect(side(small)).toBe(21 + 8);
  expect(side(large)).toBeGreaterThan(side(small));
});

test("text beyond version 10 is refused loudly", () => {
  expect(() => qrSvg("x".repeat(300))).toThrow("too long");
});

const EXPECTED_HI = [
  "#######...#.#.#######",
  "#.....#.....#.#.....#",
  "#.###.#.#.#...#.###.#",
  "#.###.#.....#.#.###.#",
  "#.###.#..#.##.#.###.#",
  "#.....#..###..#.....#",
  "#######.#.#.#.#######",
  "........#.#..........",
  "###.#####.#.###...#..",
  ".##....#..##.#.#.####",
  ".#########.#.###.####",
  "..##.......###.###.#.",
  "#..#.##.#.##.###..#..",
  "........#.#...#...###",
  "#######.###.#...#..##",
  "#.....#.###...#...###",
  "#.###.#.##..#.#.#.#.#",
  "#.###.#..#.#.#.#.#.#.",
  "#.###.#.####.###.##.#",
  "#.....#.##.###.###.#.",
  "#######.#..#.###.####",
];

const EXPECTED_X30 = [
  "#######..#.#.#.#..#######",
  "#.....#..#.#.#.#..#.....#",
  "#.###.#.#.#.#.#.#.#.###.#",
  "#.###.#..#..#.#.#.#.###.#",
  "#.###.#..###.#.#..#.###.#",
  "#.....#...##.#.#..#.....#",
  "#######.#.#.#.#.#.#######",
  "........#..#.#.#.........",
  "###.#####..#.#.#.##...#..",
  ".#.....###..#.#.#.#..##.#",
  "#..#.##...#.#.#.#...#.###",
  "##...#.#####.#.#.#.##..#.",
  ".##.###.#.##.#.#.###.#...",
  "..####..###.#.#.#.#..##.#",
  "#.#.#.##....#.#.#...#.###",
  ".###....#.##.#.#.#.##..#.",
  "#.#.###.#.##.#.#######...",
  "........#...#.#.#...###.#",
  "#######.#.#.#.###.#.#.###",
  "#.....#.#.##.#..#...#..##",
  "#.###.#.#.##.#..######.#.",
  "#.###.#..#..#.##....###..",
  "#.###.#.###.#.#..#.##.#.#",
  "#.....#.####.#..####...#.",
  "#######.##.#.#.##.#..#.##",
];

// The expected matrices were decoded with zbarimg when they were pinned.
test("version 1 matrix is pinned", () => {
  expect(rowsOf("hi")).toEqual(EXPECTED_HI);
});

test("version 2 matrix is pinned", () => {
  expect(rowsOf("x".repeat(30))).toEqual(EXPECTED_X30);
});

test("the matrices of a setup link (version 7) and of 271 bytes (version 10) are pinned", async () => {
  const link = "chirkut://setup?server=https://chirkut-server.example.workers.dev&code=" + "Ab-_".repeat(10) + "xyz";
  expect(await fingerprint(link)).toBe("IscMshMUp0yVDdZ7z5XZRO8PchCftilnb-_qGBGVSYE");
  expect(await fingerprint("y".repeat(271))).toBe("c5kYVpcd_ZJKEQJvyYdobC-ToDcUqTS5e4CFfqJOfys");
});

import { expect, test } from "vitest";
import { qrSvg } from "../src/setup/qr";

test("the QR code is an inline SVG whose size grows with the text", () => {
  const small = qrSvg("hi");
  const large = qrSvg("chirkut://setup?server=https://example.workers.dev&code=" + "a".repeat(43));
  const side = (svg: string) => Number(/viewBox="0 0 (\d+)/.exec(svg)?.[1]);
  expect(small).toContain("<svg");
  expect(side(small)).toBe(21 + 8);
  expect(side(large)).toBeGreaterThan(side(small));
});

test("text beyond version 10 is refused loudly", () => {
  expect(() => qrSvg("x".repeat(300))).toThrow("too long");
});

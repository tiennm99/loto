import { describe, expect, it } from "vitest";
import { confettiPieces } from "./confetti.js";

describe("confettiPieces", () => {
  const pieces = confettiPieces(12);

  it("is the same every time", () => {
    expect(confettiPieces(12)).toEqual(pieces);
  });

  it("puts pieces in every quarter of the width, inside the edges", () => {
    const quarters = new Set(pieces.map(({ x }) => Math.floor(x / 25)));
    expect([...quarters].sort()).toEqual([0, 1, 2, 3]);
    for (const { x } of pieces) {
      expect(x).toBeGreaterThanOrEqual(0);
      expect(x).toBeLessThanOrEqual(90);
    }
  });

  it("varies delay, drift and duration between pieces", () => {
    for (const key of /** @type {const} */ (["delay", "drift", "duration"])) {
      expect(new Set(pieces.map((p) => p[key])).size).toBeGreaterThan(8);
    }
  });

  it("does not line the pieces up on a diagonal", () => {
    const n = pieces.length;
    const mean = (/** @type {number[]} */ v) => v.reduce((a, b) => a + b) / n;
    const mx = mean(pieces.map((p) => p.x));
    const md = mean(pieces.map((p) => p.delay));
    let xd = 0;
    let xx = 0;
    let dd = 0;
    for (const { x, delay } of pieces) {
      xd += (x - mx) * (delay - md);
      xx += (x - mx) ** 2;
      dd += (delay - md) ** 2;
    }
    expect(Math.abs(xd / Math.sqrt(xx * dd))).toBeLessThan(0.5);
  });
});

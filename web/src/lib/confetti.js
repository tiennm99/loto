/**
 * Where, when and how fast each confetti piece of a Kinh falls. A formula of
 * the index instead of `Math.random()`, so every Kinh looks equally full.
 *
 * @module lib/confetti
 */

/**
 * @typedef {Object} ConfettiPiece
 * @property {number} x        - start, in percent of the width
 * @property {number} drift    - sideways travel, in vw
 * @property {number} delay    - ms
 * @property {number} duration - ms
 */

/**
 * Multiples of these four ratios, taken modulo 1, fill a four-dimensional
 * cube evenly. One ratio per property is what keeps them unrelated: with
 * related steps the pieces line up on a diagonal.
 */
const RATIOS = /** @type {const} */ ([0.8567, 0.7339, 0.6287, 0.5386]);

/**
 * @param {number} count
 * @returns {ConfettiPiece[]}
 */
export function confettiPieces(count) {
  return Array.from({ length: count }, (_, i) => {
    const [x, delay, duration, drift] = RATIOS.map(
      (ratio) => (0.5 + (i + 1) * ratio) % 1,
    );
    return {
      x: Math.round(3 + x * 87),
      drift: Math.round(-10 + drift * 20),
      delay: Math.round(delay * 900),
      duration: Math.round(1500 + duration * 1100),
    };
  });
}

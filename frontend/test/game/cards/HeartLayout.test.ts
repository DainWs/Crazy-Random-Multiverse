import { describe, expect, it } from 'vitest';
import HeartLayout from '@/game/cards/HeartLayout';

const ICON_HEIGHT = 32;

// VIEW-73
describe('HeartLayout', () => {
  const layout = new HeartLayout();

  it.each([
    { share: 1, expected: { y: 2, height: 29 } },
    { share: 0.5, expected: { y: 16, height: 15 } },
    { share: 0.2, expected: { y: 25, height: 6 } },
    { share: 0, expected: { y: 31, height: 0 } }
  ])('keeps $expected.height rows red from the bottom with $share of the health', ({ share, expected }) => {
    expect(layout.redBand(share, ICON_HEIGHT)).toEqual(expected);
  });

  it('keeps one row red with any health left', () => {
    expect(layout.redBand(0.001, ICON_HEIGHT).height).toBe(1);
  });
});

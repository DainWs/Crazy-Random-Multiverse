import { describe, expect, it } from 'vitest';
import { underlineBlinkAlpha } from '@/core/visual_effects/UnderlineBlink';

// VIEW-60, VIEW-42
describe('underlineBlinkAlpha', () => {
    it.each([
        { elapsedMs: 0, expected: 1 },
        { elapsedMs: 400, expected: 0.5 },
        { elapsedMs: 800, expected: 0 },
        { elapsedMs: 1200, expected: 0.5 },
        { elapsedMs: 1600, expected: 1 },
        { elapsedMs: 2400, expected: 0 }
    ])('returns $expected at $elapsedMs ms', ({ elapsedMs, expected }) => {
        expect(underlineBlinkAlpha(elapsedMs)).toBeCloseTo(expected);
    });
});

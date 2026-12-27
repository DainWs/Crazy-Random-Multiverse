import 'phaser';
import { describe, expect, it } from 'vitest';
import { shownCount } from '@/core/visual_effects/StatisticCount';

// VIEW-6, CARD-8
describe('shownCount', () => {
  it.each([
    { value: 12.75, from: 12.75, to: 10.5, expected: 12.75 },
    { value: 12.6, from: 12.75, to: 10.5, expected: 12.75 },
    { value: 12.3, from: 12.75, to: 10.5, expected: 12 },
    { value: 11.2, from: 12.75, to: 10.5, expected: 11 },
    { value: 10.5, from: 12.75, to: 10.5, expected: 10.5 },
    { value: 4, from: 4, to: 9, expected: 4 },
    { value: 6.4, from: 4, to: 9, expected: 6 },
    { value: 9, from: 4, to: 9, expected: 9 }
  ])('shows $expected at $value on the way from $from to $to', ({ value, from, to, expected }) => {
    expect(shownCount(value, { from, to })).toBe(expected);
  });

  it.each([
    { value: 0.7, expected: 0.8 },
    { value: 0.2, expected: 0.1 }
  ])('shows the nearer end, $expected, when there is no whole number between them', ({ value, expected }) => {
    expect(shownCount(value, { from: 0.8, to: 0.1 })).toBe(expected);
  });
});

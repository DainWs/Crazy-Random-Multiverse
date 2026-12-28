import { describe, expect, it } from 'vitest';
import { damageIconOutlines } from '@/game/cards/DamageIcons';
import type { DamageIcon } from '@/game/cards/DamageIcons';

// VIEW-6
describe('damageIconOutlines', () => {
  const icons: DamageIcon[] = ['HEART', 'SHIELD', 'MAGIC_SHIELD', 'SWORD', 'CROSSED_SWORDS'];

  it.each(icons)('keeps the %s inside a square as tall as the text', (icon) => {
    const points = damageIconOutlines(icon, 40).flat();

    expect(points.every(({ x, y }) => Math.abs(x) <= 20 && Math.abs(y) <= 20)).toBe(true);
  });

  it('gives the shield of magic armor another shape than the physical one', () => {
    expect(damageIconOutlines('MAGIC_SHIELD', 40)).not.toEqual(damageIconOutlines('SHIELD', 40));
  });

  // VIEW-36
  it('draws two swords for the attacks', () => {
    expect(damageIconOutlines('CROSSED_SWORDS', 40)).toHaveLength(2);
  });

  it('scales with the size', () => {
    expect(damageIconOutlines('SHIELD', 80)[0][1].x).toBe(2 * damageIconOutlines('SHIELD', 40)[0][1].x);
  });
});

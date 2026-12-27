import { describe, expect, it } from 'vitest';
import CombatantCardLayout from '@/game/cards/CombatantCardLayout';

// VIEW-73
describe('CombatantCardLayout', () => {
  const layout = new CombatantCardLayout(200, 300);

  it('places the attacks inside the left edge of the card', () => {
    const area = layout.attacksArea();

    expect(area.x - area.width / 2).toBeGreaterThan(-100);
  });

  it('places the attacks under the middle of the card', () => {
    expect(layout.attacksArea().y).toBe(70.5);
  });

  it('scales the text with the card', () => {
    expect(layout.attacksFontSize()).toBe(24);
  });
});

import 'phaser';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import type { Statistic } from '@/domain/Statistics';
import type CombatantView from '@/game/cards/CombatantView';
import type { GameScene } from '@/scenes/Game';
import { Armor } from '@/domain/Statistics';
import { countStatistic, shownCount } from '@/core/visual_effects/StatisticCount';

const motion = vi.hoisted(() => ({ playMotion: vi.fn() }));
vi.mock('@/core/visual_effects/Motion', () => motion);

type FakeMotion = { targets: { value: number }; to: { value: number }; onUpdate: () => void };

/** An armor of 0 as its card draws it: hidden until something shows it (VIEW-73). */
function createHiddenArmor() {
  return {
    visible: false,
    shown: [] as number[],
    setVisible(visible: boolean) { this.visible = visible; },
    hideWithoutValue() { this.visible = false; },
    update(statistic: Statistic) { this.shown.push(statistic.value); }
  };
}

// VIEW-36, VIEW-73
describe('countStatistic to 0', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  const countArmorToZero = async (armorView: ReturnType<typeof createHiddenArmor>) => {
    const combatant = { getStatistic: () => Armor('PHYSICAL', 0), getEquipmentValue: () => -50 };
    const view = { combatant, getByName: () => armorView } as unknown as CombatantView;
    let visibleWhileCounting = false;
    motion.playMotion.mockImplementation(async (_scene: GameScene, { targets, to, onUpdate }: FakeMotion) => {
      visibleWhileCounting = armorView.visible;
      targets.value = to.value;
      onUpdate();
    });

    await countStatistic({} as GameScene, view, { type: 'Armor', from: 50, to: 0 });

    return visibleWhileCounting;
  };

  it('shows the armor while it counts', async () => {
    expect(await countArmorToZero(createHiddenArmor())).toBe(true);
  });

  it('starts at the old value and ends at 0', async () => {
    const armorView = createHiddenArmor();

    await countArmorToZero(armorView);

    expect(armorView.shown).toEqual([50, 0]);
  });

  it('hides the armor when it ends', async () => {
    const armorView = createHiddenArmor();

    await countArmorToZero(armorView);

    expect(armorView.visible).toBe(false);
  });
});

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

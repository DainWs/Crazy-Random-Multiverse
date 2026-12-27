import 'phaser';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import type { Statistic } from '@/domain/Statistics';
import { Armor, Health } from '@/domain/Statistics';
import HeartLayout from '@/game/cards/HeartLayout';
import { CardStatisticView } from '@/game/cards/components/CardStatisticView';

type FakeText = { text: string; setText: (text: string) => FakeText };

/** Runs the methods of the view over the pieces they use, without building a Phaser container. */
const methods = CardStatisticView.prototype as unknown as Record<string, (...args: unknown[]) => unknown>;

function createFakeText(text: string): FakeText {
  const fake = { text, style: { fontSize: '10px' }, width: 10, height: 10 } as unknown as FakeText;
  for (const name of ['setPosition', 'setSize', 'setOrigin', 'setFontSize', 'setColor']) {
    Object.assign(fake, { [name]: vi.fn() });
  }
  fake.setText = (newText: string) => Object.assign(fake, { text: newText });

  return fake;
}

function createFakeIcon() {
  return { frame: { width: 32, height: 32 }, setDisplaySize: vi.fn(), setPosition: vi.fn(), setOrigin: vi.fn(), setCrop: vi.fn() };
}

describe('CardStatisticView', () => {
  let view: Record<string, unknown> & { statisticText: FakeText; statisticIcon: { setCrop: ReturnType<typeof vi.fn> } };

  const update = (statistic: Statistic) => methods.update.call(view, statistic);

  beforeEach(() => {
    view = {
      width: 40, height: 20, displayWidth: 40, displayHeight: 20,
      iconPosition: 'left',
      statisticText: createFakeText('5'),
      statisticIcon: createFakeIcon(),
      heartLayout: new HeartLayout()
    };
    for (const name of ['updateChildren', 'getTextColor', 'getIconPosition', 'placeIcon', 'cutHeart']) {
      view[name] = (...args: unknown[]) => methods[name].call(view, ...args);
    }
  });

  // VIEW-6, VIEW-36
  it('writes the new value', () => {
    update(Armor('PHYSICAL', 3));

    expect(view.statisticText.text).toBe('3');
  });

  // VIEW-73
  it('cuts the heart to the health left', () => {
    view.emptyHeart = createFakeIcon();

    update(Health(5, 10));

    expect(view.statisticIcon.setCrop).toHaveBeenLastCalledWith(0, 16, 32, 15);
  });

  // VIEW-73
  it.each([
    { statistic: Armor('PHYSICAL', 0), expected: false },
    { statistic: Armor('PHYSICAL', 0.5), expected: true },
    { statistic: Health(0, 10), expected: true }
  ])('has a visibility of $expected for $statistic.type at $statistic.value', ({ statistic, expected }) => {
    const shown = { statistic, setVisible: vi.fn() };

    CardStatisticView.prototype.hideWithoutValue.call(shown as unknown as CardStatisticView);

    expect(shown.setVisible).toHaveBeenLastCalledWith(expected);
  });

  it('does not cut the icon of another value', () => {
    update(Armor('PHYSICAL', 3));

    expect(view.statisticIcon.setCrop).not.toHaveBeenCalled();
  });
});

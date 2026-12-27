import 'phaser';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import type { Statistic } from '@/domain/Statistics';
import { Armor } from '@/domain/Statistics';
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

describe('CardStatisticView', () => {
  let view: Record<string, unknown> & { statisticText: FakeText };

  const update = (statistic: Statistic) => methods.update.call(view, statistic);

  beforeEach(() => {
    view = {
      width: 40, height: 20, displayWidth: 40, displayHeight: 20,
      iconPosition: 'left',
      statisticText: createFakeText('5'),
      statisticIcon: { setDisplaySize: vi.fn(), setPosition: vi.fn(), setOrigin: vi.fn() }
    };
    for (const name of ['updateChildren', 'getTextColor', 'getIconPosition']) {
      view[name] = (...args: unknown[]) => methods[name].call(view, ...args);
    }
  });

  // VIEW-6, VIEW-36
  it('writes the new value', () => {
    update(Armor('PHYSICAL', 3));

    expect(view.statisticText.text).toBe('3');
  });
});

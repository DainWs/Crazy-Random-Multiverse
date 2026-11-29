import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import * as Constants from '@/core/Constants';
import OptionMenu from '@/core/OptionMenu';

type Letter = 'A' | 'B' | 'C';

// UI-36, UI-37, VIEW-60
describe('OptionMenu', () => {
  const key = (code: string, shiftKey = false) => new KeyboardEvent('keydown', { code, shiftKey });

  let chosen: Letter[];
  let menu: OptionMenu<Letter>;

  beforeEach(() => {
    vi.useFakeTimers();
    chosen = [];
    menu = new OptionMenu<Letter>(['A', 'B', 'C'], (option) => chosen.push(option));
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  it('selects the first option', () => {
    expect(menu.selection.value).toBe('A');
  });

  it('selects the option under the pointer', () => {
    menu.select('C');

    expect(menu.selection.value).toBe('C');
  });

  it.each([
    { code: 'ArrowDown', shiftKey: false, from: 'A', expected: 'B' },
    { code: 'ArrowRight', shiftKey: false, from: 'C', expected: 'A' },
    { code: 'Tab', shiftKey: false, from: 'B', expected: 'C' },
    { code: 'ArrowUp', shiftKey: false, from: 'A', expected: 'C' },
    { code: 'ArrowLeft', shiftKey: false, from: 'B', expected: 'A' },
    { code: 'Tab', shiftKey: true, from: 'B', expected: 'A' }
  ])('moves the selection from $from with $code', ({ code, shiftKey, from, expected }) => {
    menu.select(from as Letter);

    menu.onKey(key(code, shiftKey));

    expect(menu.selection.value).toBe(expected);
  });

  it('chooses the selected option with Enter after the wait', () => {
    menu.select('B');

    menu.onKey(key('Enter'));
    vi.advanceTimersByTime(Constants.MENU_CHOICE_WAIT_MS);

    expect(chosen).toEqual(['B']);
  });

  it('does not act before the wait ends', () => {
    menu.choose('B');

    vi.advanceTimersByTime(Constants.MENU_CHOICE_WAIT_MS - 1);

    expect(chosen).toEqual([]);
  });

  it('keeps the chosen option while it waits', () => {
    menu.choose('B');

    menu.select('C');

    expect(menu.selection.value).toBe('B');
  });

  it('ignores a second choice while it waits', () => {
    menu.choose('B');

    menu.choose('C');
    vi.advanceTimersByTime(Constants.MENU_CHOICE_WAIT_MS);

    expect(chosen).toEqual(['B']);
  });

  it('forgets the choice after it acts', () => {
    menu.choose('B');

    vi.advanceTimersByTime(Constants.MENU_CHOICE_WAIT_MS);

    expect(menu.choice.value).toBeUndefined();
  });

  it('does not act after the choice is forgotten', () => {
    menu.choose('B');

    menu.forgetChoice();
    vi.advanceTimersByTime(Constants.MENU_CHOICE_WAIT_MS);

    expect(chosen).toEqual([]);
  });

  it('goes back to the first option on reset', () => {
    menu.select('C');

    menu.reset();

    expect(menu.selection.value).toBe('A');
  });

  it('leaves the other keys alone', () => {
    expect(menu.onKey(key('KeyA'))).toBe('NOT_USED');
  });
});

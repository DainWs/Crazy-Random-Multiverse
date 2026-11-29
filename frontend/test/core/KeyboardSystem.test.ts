import type { KeyAnswer } from '@/core/KeyboardSystem';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import KeyboardSystem, { KEY_TABLE } from '@/core/KeyboardSystem';

// UI-32
describe('KeyboardSystem', () => {
    let received: string[];

    const press = (code: string, shiftKey = false) => {
        const event = new KeyboardEvent('keydown', { code, shiftKey, cancelable: true, bubbles: true });
        window.dispatchEvent(event);

        return event;
    };

    const layerAnswering = (name: string, answer: KeyAnswer) => {
        return {
            onKey: () => {
                received.push(name);
                return answer;
            }
        };
    };

    beforeEach(() => {
        received = [];
        document.body.innerHTML = '';
        KeyboardSystem.stop();
        KeyboardSystem.start();
    });

    afterEach(() => {
        KeyboardSystem.stop();
    });

    describe('propagation', () => {
        it('gives the key to the layer on top first', () => {
            KeyboardSystem.pushLayer('GAME', layerAnswering('game', 'USED_AND_PASSED'));
            KeyboardSystem.pushLayer('DRAG', layerAnswering('drag', 'USED_AND_PASSED'));

            press('Escape');

            expect(received).toEqual(['drag', 'game']);
        });

        // UI-37
        it('keeps the layer of the main menu under the ones opened before it', () => {
            KeyboardSystem.pushLayer('SESSION_NOTICE', layerAnswering('notice', 'USED_AND_PASSED'));
            KeyboardSystem.pushLayer('MAIN_MENU', layerAnswering('menu', 'USED_AND_PASSED'));

            press('Enter');

            expect(received).toEqual(['notice', 'menu']);
        });

        it('does not give the key to the layers under one that uses it and stops it', () => {
            KeyboardSystem.pushLayer('GAME', layerAnswering('game', 'USED_AND_PASSED'));
            KeyboardSystem.pushLayer('ATTACK', layerAnswering('attack', 'USED_AND_STOPPED'));

            press('Escape');

            expect(received).toEqual(['attack']);
        });

        it('gives the key to the layers under a layer that uses it and lets it go on', () => {
            KeyboardSystem.pushLayer('GAME', layerAnswering('game', 'USED_AND_STOPPED'));
            KeyboardSystem.pushLayer('DRAG', { ...layerAnswering('drag', 'USED_AND_PASSED'), blocking: false });

            press('Escape');

            expect(received).toEqual(['drag', 'game']);
        });

        it('gives the key to the layers under a layer that does not use it and is not blocking', () => {
            KeyboardSystem.pushLayer('GAME', layerAnswering('game', 'USED_AND_STOPPED'));
            KeyboardSystem.pushLayer('ATTACK', { ...layerAnswering('attack', 'NOT_USED'), blocking: false });

            press('Space');

            expect(received).toEqual(['attack', 'game']);
        });

        it('stops a key that a blocking layer does not use', () => {
            KeyboardSystem.pushLayer('GAME', layerAnswering('game', 'USED_AND_STOPPED'));
            KeyboardSystem.pushLayer('DIALOG', layerAnswering('dialog', 'NOT_USED'));

            press('Space');

            expect(received).toEqual(['dialog']);
        });

        it('cancels the default of the browser for a key that a layer used', () => {
            KeyboardSystem.pushLayer('GAME', layerAnswering('game', 'USED_AND_STOPPED'));

            expect(press('Space').defaultPrevented).toBe(true);
        });

        it('keeps the default of the browser for a key that no layer used', () => {
            KeyboardSystem.pushLayer('GAME', layerAnswering('game', 'NOT_USED'));

            expect(press('KeyA').defaultPrevented).toBe(false);
        });

        it('keeps the default of the browser for a key that a blocking layer stopped without using it', () => {
            KeyboardSystem.pushLayer('RESULT', layerAnswering('result', 'NOT_USED'));

            expect(press('Space').defaultPrevented).toBe(false);
        });
    });

    describe('layers', () => {
        it('replaces a layer pushed again in the same place', () => {
            KeyboardSystem.pushLayer('GAME', layerAnswering('old', 'USED_AND_PASSED'));
            KeyboardSystem.pushLayer('DRAG', layerAnswering('drag', 'USED_AND_PASSED'));
            KeyboardSystem.pushLayer('GAME', layerAnswering('new', 'USED_AND_PASSED'));

            press('Escape');

            expect(received).toEqual(['drag', 'new']);
        });

        it('takes a layer out of the middle of the stack without touching the others', () => {
            KeyboardSystem.pushLayer('GAME', layerAnswering('game', 'USED_AND_PASSED'));
            KeyboardSystem.pushLayer('DRAG', layerAnswering('drag', 'USED_AND_PASSED'));
            KeyboardSystem.pushLayer('ATTACK', layerAnswering('attack', 'USED_AND_PASSED'));

            KeyboardSystem.removeLayer('DRAG');
            press('Escape');

            expect(received).toEqual(['attack', 'game']);
        });

        it('gives no key to a layer that was removed', () => {
            KeyboardSystem.pushLayer('GAME', layerAnswering('game', 'USED_AND_STOPPED'));

            KeyboardSystem.removeLayer('GAME');
            press('Space');

            expect(received).toEqual([]);
        });

        it('listens once however many times it starts', () => {
            KeyboardSystem.start();
            KeyboardSystem.pushLayer('GAME', layerAnswering('game', 'USED_AND_STOPPED'));

            press('Space');

            expect(received).toEqual(['game']);
        });

        it('stops listening and empties the stack on stop', () => {
            KeyboardSystem.pushLayer('GAME', layerAnswering('game', 'USED_AND_STOPPED'));

            KeyboardSystem.stop();
            press('Space');

            expect([received, KeyboardSystem.hasLayer('GAME')]).toEqual([[], false]);
        });
    });

    describe('matches', () => {
        it.each([
            { code: 'Space', shiftKey: false, key: 'END_TURN' as const, expected: true },
            { code: 'Tab', shiftKey: false, key: 'FOCUS_NEXT' as const, expected: true },
            { code: 'Tab', shiftKey: true, key: 'FOCUS_NEXT' as const, expected: false },
            { code: 'Tab', shiftKey: true, key: 'FOCUS_PREVIOUS' as const, expected: true },
            { code: 'NumpadEnter', shiftKey: false, key: 'CONFIRM' as const, expected: true },
            { code: 'ArrowUp', shiftKey: false, key: 'ARROW_PREVIOUS' as const, expected: true },
            { code: 'ArrowDown', shiftKey: false, key: 'ARROW_NEXT' as const, expected: true },
            { code: 'KeyA', shiftKey: false, key: 'ESCAPE' as const, expected: false }
        ])('answers $expected for $code with shift $shiftKey as $key', ({ code, shiftKey, key, expected }) => {
            const event = new KeyboardEvent('keydown', { code, shiftKey });

            expect(KeyboardSystem.matches(event, key)).toBe(expected);
        });

        it('gives each key of the table its own text', () => {
            const textKeys = [...KEY_TABLE.values()].map((binding) => binding.textKey);

            expect(new Set(textKeys).size).toBe(KEY_TABLE.size);
        });
    });

    // UI-36
    describe('Escape through the layers', () => {
        it.each([
            { layer: 'RESULT', answer: 'NOT_USED', blocking: true, expected: [] },
            { layer: 'DIALOG', answer: 'USED_AND_STOPPED', blocking: true, expected: [] },
            { layer: 'SESSION_NOTICE', answer: 'NOT_USED', blocking: true, expected: [] },
            { layer: 'SETTINGS', answer: 'USED_AND_STOPPED', blocking: true, expected: [] },
            { layer: 'MENU', answer: 'USED_AND_STOPPED', blocking: true, expected: [] },
            { layer: 'ATTACK', answer: 'USED_AND_STOPPED', blocking: false, expected: [] },
            { layer: 'DRAG', answer: 'USED_AND_PASSED', blocking: false, expected: ['game'] }
        ] as const)('gives the game  when the top layer is ', ({ layer, answer, blocking, expected }) => {
            KeyboardSystem.pushLayer('GAME', layerAnswering('game', 'USED_AND_STOPPED'));
            KeyboardSystem.pushLayer(layer, { ...layerAnswering(layer, answer), blocking });

            press('Escape');

            expect(received.filter((name) => name === 'game')).toEqual(expected);
        });
    });

    // UI-9, UI-10
    describe('syncNoticeLayer', () => {
        it('pushes the layer of a notice that is shown', () => {
            KeyboardSystem.syncNoticeLayer('SESSION_NOTICE', true, document.createElement('p'));

            expect(KeyboardSystem.hasLayer('SESSION_NOTICE')).toBe(true);
        });

        it('keeps the stack as it is while the element is not drawn', () => {
            KeyboardSystem.syncNoticeLayer('CONNECTION_NOTICE', true, null);

            expect(KeyboardSystem.hasLayer('CONNECTION_NOTICE')).toBe(false);
        });

        it('removes the layer of a notice that goes', () => {
            KeyboardSystem.syncNoticeLayer('CONNECTION_NOTICE', true, document.createElement('p'));

            KeyboardSystem.syncNoticeLayer('CONNECTION_NOTICE', false, null);

            expect(KeyboardSystem.hasLayer('CONNECTION_NOTICE')).toBe(false);
        });

        it('takes every key under it', () => {
            KeyboardSystem.pushLayer('GAME', layerAnswering('game', 'USED_AND_STOPPED'));
            KeyboardSystem.syncNoticeLayer('SESSION_NOTICE', true, document.createElement('p'));

            press('Escape');

            expect(received).toEqual([]);
        });
    });

    // UI-32, UI-33
    describe('focus of a layer of Vue', () => {
        let panel: HTMLElement;
        let outside: HTMLButtonElement;
        let first: HTMLButtonElement;
        let second: HTMLButtonElement;

        beforeEach(() => {
            outside = document.createElement('button');
            panel = document.createElement('section');
            first = document.createElement('button');
            second = document.createElement('button');
            panel.append(first, second);
            document.body.append(outside, panel);
            outside.focus();
            KeyboardSystem.pushLayer('SETTINGS', layerAnswering('settings', 'NOT_USED'));
        });

        it('moves the focus to its first button', () => {
            KeyboardSystem.focusInto('SETTINGS', panel);

            expect(document.activeElement).toBe(first);
        });

        it('moves the focus to the element itself when it has no button', () => {
            const text = document.createElement('p');
            document.body.append(text);

            KeyboardSystem.focusInto('SETTINGS', text);

            expect(document.activeElement).toBe(text);
        });

        it('moves the focus to the next button on Tab', () => {
            KeyboardSystem.focusInto('SETTINGS', panel);

            press('Tab');

            expect(document.activeElement).toBe(second);
        });

        it('goes round from the last button to the first on Tab', () => {
            KeyboardSystem.focusInto('SETTINGS', panel);
            second.focus();

            press('Tab');

            expect(document.activeElement).toBe(first);
        });

        it('goes round from the first button to the last on Shift+Tab', () => {
            KeyboardSystem.focusInto('SETTINGS', panel);

            press('Tab', true);

            expect(document.activeElement).toBe(second);
        });

        it('cancels the default of Tab, so the browser does not move the focus out', () => {
            KeyboardSystem.focusInto('SETTINGS', panel);

            expect(press('Tab').defaultPrevented).toBe(true);
        });

        it('brings the focus back when it goes to an element outside', () => {
            KeyboardSystem.focusInto('SETTINGS', panel);

            outside.focus();

            expect(document.activeElement).toBe(first);
        });

        it('gives the focus back to the element that had it when the layer is removed', () => {
            KeyboardSystem.focusInto('SETTINGS', panel);

            KeyboardSystem.removeLayer('SETTINGS');

            expect(document.activeElement).toBe(outside);
        });

        it('reaches an element with a tabindex', () => {
            const scroll = document.createElement('div');
            scroll.tabIndex = 0;
            panel.insertBefore(scroll, second);
            KeyboardSystem.focusInto('SETTINGS', panel);

            press('Tab');

            expect(document.activeElement).toBe(scroll);
        });

        it('skips a hidden button', () => {
            first.hidden = true;

            KeyboardSystem.focusInto('SETTINGS', panel);

            expect(document.activeElement).toBe(second);
        });

        it('leaves the focus of the elements of Vue when a layer of Phaser goes on top', () => {
            KeyboardSystem.focusInto('SETTINGS', panel);

            KeyboardSystem.pushLayer('DIALOG', layerAnswering('dialog', 'NOT_USED'));

            expect(document.activeElement).toBe(document.body);
        });
    });
});

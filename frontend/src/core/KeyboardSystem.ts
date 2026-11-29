/** What a layer does with a key: it uses it and stops it, it uses it and lets it go on, or it does not use it (UI-32). */
type KeyAnswer = 'USED_AND_STOPPED' | 'USED_AND_PASSED' | 'NOT_USED';

/** The pieces that use keys (UI-32, UI-36). Their order in the stack is the order they were opened in. */
type KeyLayerName =
    | 'MAIN_MENU'
    | 'GAME'
    | 'DRAG'
    | 'ATTACK'
    | 'MENU'
    | 'HELP'
    | 'SETTINGS'
    | 'SESSION_NOTICE'
    | 'CONNECTION_NOTICE'
    | 'DIALOG'
    | 'RESULT';

/** The layers that stay under the others, because their screen is already there when a notice or a dialog opens over it. */
const BASE_LAYERS: readonly KeyLayerName[] = ['MAIN_MENU'];

type KeyLayer = {
    onKey: (event: KeyboardEvent) => KeyAnswer;
    /** A blocking layer stops the keys it does not use, so nothing under it receives them. It is blocking unless it says `false`. */
    blocking?: boolean;
};

type KeyName = 'END_TURN' | 'ESCAPE' | 'FOCUS_NEXT' | 'FOCUS_PREVIOUS' | 'ARROW_PREVIOUS' | 'ARROW_NEXT' | 'CONFIRM';

type KeyBinding = {
    codes: readonly string[];
    /** Only the keys pressed with (`true`) or without (`false`) Shift; any when it is not given. */
    shift?: boolean;
    /** The key of the text that the tab "Controles" of the settings screen shows for it (UI-33). */
    textKey: string;
};

/** Every key that does something, and what the tab "Controles" of the settings screen lists (UI-32, UI-33, UI-36). */
const KEY_TABLE: ReadonlyMap<KeyName, KeyBinding> = new Map<KeyName, KeyBinding>([
    ['END_TURN', { codes: ['Space'], textKey: 'ui.keys.end_turn' }],
    ['ESCAPE', { codes: ['Escape'], textKey: 'ui.keys.escape' }],
    ['FOCUS_NEXT', { codes: ['Tab'], shift: false, textKey: 'ui.keys.tab' }],
    ['FOCUS_PREVIOUS', { codes: ['Tab'], shift: true, textKey: 'ui.keys.shift_tab' }],
    ['ARROW_PREVIOUS', { codes: ['ArrowLeft', 'ArrowUp'], textKey: 'ui.keys.arrow_previous' }],
    ['ARROW_NEXT', { codes: ['ArrowRight', 'ArrowDown'], textKey: 'ui.keys.arrow_next' }],
    ['CONFIRM', { codes: ['Enter', 'NumpadEnter'], textKey: 'ui.keys.confirm' }]
]);

const FOCUSABLE_SELECTOR =
    'button:not([disabled]), [href], input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])';

type StackEntry = { name: KeyLayerName; layer: KeyLayer; element?: HTMLElement; returnTo?: Element | null };

/** The only listener of the keyboard of the frontend (UI-32). The keys go down a stack of layers from the top, as the events of
 * the browser do, and a layer is pushed when its piece opens and removed when it closes. */
class KeyboardSystem {
    private static stack: StackEntry[] = [];
    private static listening = false;

    public static start() {
        if (!KeyboardSystem.listening) {
            window.addEventListener('keydown', KeyboardSystem.onKeyDown);
            window.addEventListener('focusin', KeyboardSystem.onFocusIn);
            KeyboardSystem.listening = true;
        }
    }

    public static stop() {
        window.removeEventListener('keydown', KeyboardSystem.onKeyDown);
        window.removeEventListener('focusin', KeyboardSystem.onFocusIn);
        KeyboardSystem.listening = false;
        KeyboardSystem.stack = [];
    }

    /** Puts the layer on top, remembering the element that has the focus to give it back when the layer goes.
     * A layer that is already there is replaced, in the same place. */
    public static pushLayer(name: KeyLayerName, layer: KeyLayer) {
        const index = KeyboardSystem.stack.findIndex((entry) => entry.name === name);
        if (index === -1) {
            const entry = { name, layer, returnTo: document.activeElement };
            if (BASE_LAYERS.includes(name)) {
                KeyboardSystem.stack.unshift(entry);
            } else {
                KeyboardSystem.stack.push(entry);
            }
        } else {
            KeyboardSystem.stack[index].layer = layer;
        }

        KeyboardSystem.releaseFocusUnderPhaser();
    }

    /** Takes the layer out of the stack from wherever it is, and gives the focus back if it was holding it. */
    public static removeLayer(name: KeyLayerName) {
        const index = KeyboardSystem.stack.findIndex((entry) => entry.name === name);
        if (index !== -1) {
            const [removed] = KeyboardSystem.stack.splice(index, 1);
            KeyboardSystem.giveFocusBack(removed);
        }
    }

    public static hasLayer(name: KeyLayerName): boolean {
        return KeyboardSystem.stack.some((entry) => entry.name === name);
    }

    /** The layer of a piece of Vue moves the focus into its element, which keeps it there with Tab and Shift+Tab. */
    public static focusInto(name: KeyLayerName, element: HTMLElement) {
        const entry = KeyboardSystem.stack.find((candidate) => candidate.name === name);
        if (entry) {
            entry.element = element;
            KeyboardSystem.focusFirst(element);
        }
    }

    /** The layer of a notice of Vue: it is on top while the notice is shown, takes every key and moves the focus into the notice,
     * and it is removed when the notice goes (UI-9, UI-10). An element that is not drawn yet leaves the stack as it is. */
    public static syncNoticeLayer(name: Extract<KeyLayerName, 'SESSION_NOTICE' | 'CONNECTION_NOTICE'>, isOpen: boolean, element: HTMLElement | null) {
        if (isOpen && element) {
            KeyboardSystem.pushLayer(name, { onKey: () => 'NOT_USED' });
            KeyboardSystem.focusInto(name, element);
        } else if (!isOpen) {
            KeyboardSystem.removeLayer(name);
        }
    }

    public static matches(event: KeyboardEvent, key: KeyName): boolean {
        const binding = KEY_TABLE.get(key)!;
        const shiftMatches = binding.shift === undefined || binding.shift === event.shiftKey;

        return binding.codes.includes(event.code) && shiftMatches;
    }

    private static readonly onKeyDown = (event: KeyboardEvent) => {
        let used = false;
        let stopped = false;

        for (let index = KeyboardSystem.stack.length - 1; index >= 0 && !stopped; index--) {
            const entry = KeyboardSystem.stack[index];
            const answer = KeyboardSystem.answer(entry, event);
            used = used || answer !== 'NOT_USED';
            stopped = answer === 'USED_AND_STOPPED' || (answer === 'NOT_USED' && entry.layer.blocking !== false);
        }

        if (used) {
            event.preventDefault();
        }
    };

    private static answer(entry: StackEntry, event: KeyboardEvent): KeyAnswer {
        const ownAnswer = entry.layer.onKey(event);
        const isOnTop = KeyboardSystem.stack[KeyboardSystem.stack.length - 1] === entry;

        return ownAnswer === 'NOT_USED' && entry.element && isOnTop ? KeyboardSystem.moveFocus(entry.element, event) : ownAnswer;
    }

    private static moveFocus(element: HTMLElement, event: KeyboardEvent): KeyAnswer {
        const isTab = KeyboardSystem.matches(event, 'FOCUS_NEXT') || KeyboardSystem.matches(event, 'FOCUS_PREVIOUS');
        if (isTab) {
            KeyboardSystem.cycleFocus(element, event.shiftKey);
        }

        return isTab ? 'USED_AND_STOPPED' : 'NOT_USED';
    }

    private static cycleFocus(element: HTMLElement, backwards: boolean) {
        const focusables = KeyboardSystem.focusablesOf(element);
        const current = focusables.indexOf(document.activeElement as HTMLElement);
        const first = backwards ? focusables.length - 1 : 0;
        const next = current === -1 ? first : current + (backwards ? -1 : 1);

        const target = focusables.length === 0 ? element : focusables[(next + focusables.length) % focusables.length];
        target.focus();
    }

    private static readonly onFocusIn = (event: FocusEvent) => {
        const top = KeyboardSystem.stack[KeyboardSystem.stack.length - 1];
        if (top?.element && !top.element.contains(event.target as Node)) {
            KeyboardSystem.focusFirst(top.element);
        }
    };

    /** While the layer on top is drawn by Phaser, the focus leaves the elements of Vue, so Enter or Space press nothing under it. */
    private static releaseFocusUnderPhaser() {
        const top = KeyboardSystem.stack[KeyboardSystem.stack.length - 1];
        const active = document.activeElement;
        if (!top.element && active instanceof HTMLElement && active !== document.body) {
            active.blur();
        }
    }

    private static giveFocusBack(removed: StackEntry) {
        const top = KeyboardSystem.stack[KeyboardSystem.stack.length - 1];
        const hadFocus = removed.element?.contains(document.activeElement) ?? false;
        if (hadFocus && !top?.element && removed.returnTo instanceof HTMLElement) {
            removed.returnTo.focus();
        }
    }

    private static focusFirst(element: HTMLElement) {
        const [first] = KeyboardSystem.focusablesOf(element);
        if (!first) {
            element.tabIndex = -1;
        }

        (first ?? element).focus();
    }

    private static focusablesOf(element: HTMLElement): HTMLElement[] {
        const candidates = Array.from(element.querySelectorAll<HTMLElement>(FOCUSABLE_SELECTOR));

        return candidates.filter((candidate) => KeyboardSystem.isShown(candidate));
    }

    private static isShown(element: HTMLElement): boolean {
        let shown = true;
        for (let current: HTMLElement | null = element; current && shown; current = current.parentElement) {
            const style = window.getComputedStyle(current);
            shown = !current.hidden && style.display !== 'none' && style.visibility !== 'hidden';
        }

        return shown;
    }
}

export type { KeyAnswer, KeyBinding, KeyLayer, KeyLayerName, KeyName };
export { KEY_TABLE };
export default KeyboardSystem;

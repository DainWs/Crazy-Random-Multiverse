import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import FileDropSystem from '@/core/FileDropSystem';

// UI-38
describe('FileDropSystem', () => {
    /** jsdom has no DataTransfer, so the event carries one made by hand. */
    const drag = (type: 'dragover' | 'drop', content: 'Files' | 'text/plain') => {
        const event = new Event(type, { bubbles: true, cancelable: true });
        const dataTransfer = { types: [content], dropEffect: 'copy' };
        document.body.dispatchEvent(Object.assign(event, { dataTransfer }));

        return event as unknown as DragEvent;
    };

    beforeEach(() => {
        FileDropSystem.start();
    });

    afterEach(() => {
        FileDropSystem.stop();
    });

    it.each([
        { type: 'dragover' as const },
        { type: 'drop' as const }
    ])('keeps the browser from opening a file on $type', ({ type }) => {
        const event = drag(type, 'Files');

        expect(event.defaultPrevented).toBe(true);
    });

    it('shows that a file cannot be dropped', () => {
        const event = drag('dragover', 'Files');

        expect(event.dataTransfer!.dropEffect).toBe('none');
    });

    it('lets a screen accept the file', () => {
        const accept = (event: DragEvent) => {
            event.dataTransfer!.dropEffect = 'copy';
        };
        document.body.addEventListener('dragover', accept, { once: true });

        const event = drag('dragover', 'Files');

        expect(event.dataTransfer!.dropEffect).toBe('copy');
    });

    it('leaves a dragged text to the browser', () => {
        const event = drag('drop', 'text/plain');

        expect(event.defaultPrevented).toBe(false);
    });

    it('does nothing after it stops', () => {
        FileDropSystem.stop();

        const event = drag('drop', 'Files');

        expect(event.defaultPrevented).toBe(false);
    });
});

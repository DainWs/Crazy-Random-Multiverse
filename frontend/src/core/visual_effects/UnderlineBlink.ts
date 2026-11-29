import { UNDERLINE_BLINK_PERIOD_MS } from '@/core/Constants';

/** Opacity of the underline of a selected option `elapsedMs` after it was selected: 1 at that moment, down to 0 and back to 1
 * as a smooth wave once every `UNDERLINE_BLINK_PERIOD_MS` (VIEW-60, VIEW-42). */
function underlineBlinkAlpha(elapsedMs: number): number {
    const phase = (elapsedMs % UNDERLINE_BLINK_PERIOD_MS) / UNDERLINE_BLINK_PERIOD_MS;

    return (1 + Math.cos(2 * Math.PI * phase)) / 2;
}

export { underlineBlinkAlpha };

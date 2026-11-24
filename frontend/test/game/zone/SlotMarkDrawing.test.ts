import { afterEach, describe, expect, it } from 'vitest';
import type { Corners3D } from '@/domain/Geometry';
import type { MarkKind, MarkLook } from '@/game/hud/HudSkin';
import { DEFAULT_HUD_SKIN } from '@/game/hud/HudSkin';
import { drawMark } from '@/game/zone/SlotMarkDrawing';

const CORNERS = { tl: { x: 0, y: 0 }, tr: { x: 10, y: 0 }, br: { x: 10, y: 10 }, bl: { x: 0, y: 10 } } as Corners3D;

/** A graphics that keeps how many separate lines were stroked, and with which colors. */
function fakeGraphics() {
  const graphics = {
    strokes: 0,
    colors: [] as number[],
    clear: () => graphics,
    lineStyle: (_width: number, color: number) => graphics.colors.push(color),
    fillStyle: () => undefined,
    beginPath: () => undefined,
    moveTo: () => undefined,
    lineTo: () => undefined,
    closePath: () => undefined,
    fillPath: () => undefined,
    strokePath: () => { graphics.strokes += 1; }
  };

  return graphics;
}

function strokesOf(mark: MarkKind): number {
  const graphics = fakeGraphics();
  const look = DEFAULT_HUD_SKIN.marks.get(mark) as MarkLook;

  drawMark(graphics as never, look, { mark, corners: CORNERS });

  return graphics.strokes;
}

// VIEW-39
describe('drawMark', () => {
  afterEach(() => {
    window.history.replaceState(null, '', '/');
  });

  it('frames the source slot with one solid line in the base game', () => {
    expect(strokesOf('SOURCE')).toBe(1);
  });

  it('frames the source slot with dashes when the extra marks are on', () => {
    window.history.replaceState(null, '', '/?extraMarks=1');

    expect(strokesOf('SOURCE')).toBeGreaterThan(1);
  });

  it('frames a card that can attack with one solid line in the base game', () => {
    expect(strokesOf('READY')).toBe(1);
  });

  it('marks a card that can attack with its four corners when the extra marks are on', () => {
    window.history.replaceState(null, '', '/?extraMarks=1');

    expect(strokesOf('READY')).toBe(4);
  });

  it('draws the frame of the valid slot with the color of its look', () => {
    const graphics = fakeGraphics();

    drawMark(graphics as never, DEFAULT_HUD_SKIN.marks.get('VALID') as MarkLook, { mark: 'VALID', corners: CORNERS });

    expect(graphics.colors).toEqual([0x2ecc71]);
  });
});

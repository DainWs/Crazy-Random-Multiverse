import 'phaser';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import ZoneSlotView from '@/game/zone/ZoneSlotView';
import { paletteFill } from '@/game/utils/Palette';
import Player from '@/domain/Player';

const localPlayer = new Player('p-1', 'One');
const getPlayer = vi.hoisted(() => vi.fn());

vi.mock('@/core/StoreSystem', () => ({ default: { getPlayer } }));

type PrivateSlot = {
  restoreBackground(): void;
  setBackgroundColor(color: number): void;
};

const corners = { tl: { x: 0, y: 0 }, tr: { x: 1, y: 0 }, br: { x: 1, y: 1 }, bl: { x: 0, y: 1 } };

function createGraphics() {
  return {
    clear: vi.fn(),
    fillStyle: vi.fn(),
    lineStyle: vi.fn(),
    beginPath: vi.fn(),
    moveTo: vi.fn(),
    lineTo: vi.fn(),
    closePath: vi.fn(),
    fillPath: vi.fn(),
    strokePath: vi.fn()
  };
}

/** The tint of the own zone is a mark, which the slot only shows and hides. */
function createTint() {
  return {
    container: {
      visible: false,
      setVisible(visible: boolean) { this.visible = visible; }
    }
  };
}

/** Runs the private background of a slot with the pieces it reads, without building a Phaser container. */
function restoreBackgroundOf(owner: Player) {
  const backgroundGraphics = createGraphics();
  const ownZoneTint = createTint();
  const zone = { isPlayerOwner: (player: Player) => player.code === owner.code };
  const slotView = {
    zone,
    corners,
    backgroundGraphics,
    ownZoneTint,
    showOwnZoneLines: vi.fn(),
    setBackgroundColor: ZoneSlotView.prototype.setBackgroundColor
  };

  (ZoneSlotView.prototype as unknown as PrivateSlot).restoreBackground.call(slotView);

  return slotView;
}

describe('ZoneSlotView background', () => {
  beforeEach(() => {
    getPlayer.mockReturnValue(localPlayer);
  });

  // VIEW-27
  it('shows the tint in the zone of the local player', () => {
    expect(restoreBackgroundOf(localPlayer).ownZoneTint.container.visible).toBe(true);
  });

  // VIEW-27
  it('clears the background in the zone of the local player', () => {
    expect(restoreBackgroundOf(localPlayer).backgroundGraphics.clear).toHaveBeenCalled();
  });

  // VIEW-27
  it('hides the tint in the zone of a rival', () => {
    expect(restoreBackgroundOf(new Player('p-2', 'Two')).ownZoneTint.container.visible).toBe(false);
  });

  // VIEW-27
  it('leaves the slots of the zone of a rival white', () => {
    const slotView = restoreBackgroundOf(new Player('p-2', 'Two'));

    expect(slotView.backgroundGraphics.fillStyle.mock.calls[0][0]).toBe(0xffffff);
  });

  // VIEW-27
  it('hides the tint under a color given to the background', () => {
    const ownZoneTint = createTint();
    ownZoneTint.container.setVisible(true);
    const slotView = { corners, backgroundGraphics: createGraphics(), ownZoneTint };

    ZoneSlotView.prototype.setBackgroundColor.call(slotView as unknown as ZoneSlotView, paletteFill('SLOT_SOURCE_FILL'));

    expect(ownZoneTint.container.visible).toBe(false);
  });

  // VIEW-39
  it('asks for the diagonal lines in the zone of the local player', () => {
    expect(restoreBackgroundOf(localPlayer).showOwnZoneLines).toHaveBeenCalled();
  });

  // VIEW-39
  it('asks for no diagonal lines in the zone of a rival', () => {
    expect(restoreBackgroundOf(new Player('p-2', 'Two')).showOwnZoneLines).not.toHaveBeenCalled();
  });
});

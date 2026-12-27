import type CombatantView from '@/game/cards/CombatantView';
import type { GameScene } from '@/scenes/Game';
import { playMotion, waitFor } from '@/core/visual_effects/Motion';
import * as Constants from '@/core/Constants';
import { paletteFill } from '@/game/utils/Palette';

/** The card, with its equipment, shrinks towards its center while it fades out; the leader first turns dark grey and waits (VIEW-7, VIEW-18). */
async function playDeath(scene: GameScene, view: CombatantView): Promise<void> {
  if (view.combatant.type === 'LEADER') {
    view.coverWith(paletteFill('LEADER_DEATH_TINT'), Constants.LEADER_DEATH_TINT_ALPHA);
    await waitFor(scene, Constants.LEADER_STILL_MS, 'ESSENTIAL');
  }

  await playMotion(scene, {
    targets: view,
    to: { alpha: 0, scaleX: view.scaleX * Constants.DEATH_END_SCALE, scaleY: view.scaleY * Constants.DEATH_END_SCALE },
    duration: 'SLOW',
    curve: 'LEAVE',
    kind: 'ESSENTIAL'
  });
}

export { playDeath };

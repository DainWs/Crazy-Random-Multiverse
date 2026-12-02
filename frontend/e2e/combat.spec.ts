import type { Page } from '@playwright/test';
import type { CardDto } from '@/api/dtos/CardDto';
import type { GameDto } from '@/api/dtos/GameDto';
import type { Point } from '@/support/board';
import type BackendDouble from '@/support/BackendDouble';
import {
    EMPTY_TABLE,
    END_TURN_BUTTON,
    END_TURN_BUTTON_AREA,
    OWN_WARRIOR,
    RIVAL_LEADER,
    RIVAL_WARRIOR,
    cardArea,
    countFramePixels,
    countFramesBeforeEnd,
    frameOf,
    hasFrameSince,
    hover,
    openBoard,
    openGame,
    sameFrame,
    waitForStillFrame
} from '@/support/board';
import { createEquipment, createPreparedGame, withCombatant, withEliminatedPlayer } from '@/support/preparedGame';
import { expect, test } from '@/support/test';

const GAME_CODE = 'game-1';
const OWN_ZONE = 0;
const RIVAL_ZONE = 1;
const TOP_RIVAL_ZONE = 2;
const WARRIOR_POSITION = { row: 1, column: 0 };
const LEADER_POSITION = { row: 0, column: 0 };
const ARMOR_DAMAGE = 2;
const HEALTH_DAMAGE = 2;
const LEADER_HEALTH = 30;
/** The leader of the zone at the top of the table of three players. */
const TOP_RIVAL_LEADER: Point = { x: 960, y: 180 };
const TOP_RIVAL_LEADER_AREA = cardArea(TOP_RIVAL_LEADER);
/** Room for the equipment that peeks out from behind a card of the board (VIEW-36). */
const EQUIPPED_CARD_MARGIN = 120;
const EQUIPPED_CARD_AREA = {
    x: RIVAL_WARRIOR.x - EQUIPPED_CARD_MARGIN,
    y: RIVAL_WARRIOR.y - EQUIPPED_CARD_MARGIN,
    width: EQUIPPED_CARD_MARGIN * 2,
    height: EQUIPPED_CARD_MARGIN * 2
};
/** Time to wait for a click that was refused: a request that was accepted reaches the double in less. */
const REFUSED_CLICK_WAIT_MS = 250;

function emitHit(backend: BackendDouble, game: GameDto): void {
    const attacker = game.zones[OWN_ZONE].combatants[WARRIOR_POSITION.row][WARRIOR_POSITION.column].combatant!;
    const target = game.zones[RIVAL_ZONE].combatants[WARRIOR_POSITION.row][WARRIOR_POSITION.column].combatant!;
    const spent = withCombatant(game, OWN_ZONE, WARRIOR_POSITION, { ...attacker, attackAvailable: false });
    const damaged = { ...target, armor: target.armor! - ARMOR_DAMAGE, health: target.health! - HEALTH_DAMAGE };

    backend.emitGameEvent('PLAYER_ATTACK_CARD', {
        game: withCombatant(spent, RIVAL_ZONE, WARRIOR_POSITION, damaged),
        sourcePlayer: game.zones[OWN_ZONE].owner,
        sourcePosition: WARRIOR_POSITION,
        targetPlayer: game.zones[RIVAL_ZONE].owner,
        targetPosition: WARRIOR_POSITION,
        armorDamage: ARMOR_DAMAGE,
        healthDamage: HEALTH_DAMAGE,
        targetDead: false
    });
}

// VIEW-5, VIEW-6, VIEW-33, UI-4
test.describe('attack with the animations on', () => {
    test.use({ instantMotion: false });
    const game = createPreparedGame(2).game;

    test.beforeEach(async ({ page, backend }) => {
        await openBoard(page, backend);
        await hover(page, EMPTY_TABLE);
    });

    test('moves the attacker', async ({ page, backend }) => {
        emitHit(backend, game);

        expect(await countFramesBeforeEnd(page, cardArea(OWN_WARRIOR))).toBeGreaterThan(0);
    });

    test('animates the target and its values', async ({ page, backend }) => {
        emitHit(backend, game);

        expect(await countFramesBeforeEnd(page, cardArea(RIVAL_WARRIOR))).toBeGreaterThan(0);
    });

    test('dims the end turn button until the effects end', async ({ page, backend }) => {
        emitHit(backend, game);

        expect(await countFramesBeforeEnd(page, END_TURN_BUTTON_AREA)).toBeGreaterThan(0);
    });

    test('sends no action while the effects play', async ({ page, backend }) => {
        emitHit(backend, game);

        await page.mouse.click(END_TURN_BUTTON.x, END_TURN_BUTTON.y);
        await page.waitForTimeout(REFUSED_CLICK_WAIT_MS);

        expect(backend.actions).toEqual([]);
    });

    test('accepts the end turn button once the effects end', async ({ page, backend }) => {
        emitHit(backend, game);

        await expect
            .poll(async () => {
                await page.mouse.click(END_TURN_BUTTON.x, END_TURN_BUTTON.y);
                return backend.actions.map((action) => action.type);
            })
            .toEqual(['PASS_TURN']);
    });
});

// PROT-2, PROT-6
test.describe('attack on a leader', () => {
    test('frames no target on a leader protected by a warrior', async ({ page, backend }) => {
        await openBoard(page, backend);
        const before = await countFramePixels(page, RIVAL_LEADER, 'green');
        await page.mouse.click(OWN_WARRIOR.x, OWN_WARRIOR.y);

        await hover(page, RIVAL_LEADER);

        expect(await hasFrameSince(page, RIVAL_LEADER, 'green', before)).toBe(false);
    });

    test('sends no action when clicking a protected leader', async ({ page, backend }) => {
        await openBoard(page, backend);
        await page.mouse.click(OWN_WARRIOR.x, OWN_WARRIOR.y);
        await hover(page, RIVAL_LEADER);

        await page.mouse.click(RIVAL_LEADER.x, RIVAL_LEADER.y);
        await waitForStillFrame(page);

        expect(backend.actions).toEqual([]);
    });

    test('sends the attack on a leader with no warrior in its zone', async ({ page, backend }) => {
        const prepared = createPreparedGame(2);
        const leader = prepared.game.zones[RIVAL_ZONE].combatants[LEADER_POSITION.row][LEADER_POSITION.column].combatant!;
        const exposed = { ...leader, protected: false, targetable: true };
        const withoutWarrior = withCombatant(prepared.game, RIVAL_ZONE, WARRIOR_POSITION);
        await openGame(page, backend, { ...prepared, game: withCombatant(withoutWarrior, RIVAL_ZONE, LEADER_POSITION, exposed) });
        await page.mouse.click(OWN_WARRIOR.x, OWN_WARRIOR.y);
        await hover(page, RIVAL_LEADER);

        await page.mouse.click(RIVAL_LEADER.x, RIVAL_LEADER.y);

        await expect.poll(() => backend.actions).toEqual([
            {
                game: GAME_CODE,
                type: 'ATTACK_ACTION',
                sourcePlayer: 'user-1',
                sourcePosition: WARRIOR_POSITION,
                targetPlayer: 'user-2',
                targetPosition: LEADER_POSITION
            }
        ]);
    });
});

// COMBAT-7, EQUIP-8, VIEW-7, VIEW-18
test.describe('death of a warrior', () => {
    const prepared = createPreparedGame(2);
    const emptied = withCombatant(prepared.game, RIVAL_ZONE, WARRIOR_POSITION);
    const warrior = prepared.game.zones[RIVAL_ZONE].combatants[WARRIOR_POSITION.row][WARRIOR_POSITION.column].combatant!;
    const equipped = { ...warrior, equipment: [createEquipment('40')] };

    /** The slot as the board draws it when the card was never there, and as it is after the card dies. */
    async function drawSlotAfterDeath(page: Page, backend: BackendDouble, card: CardDto) {
        await openGame(page, backend, { ...prepared, game: emptied });
        const neverThere = await frameOf(page, EQUIPPED_CARD_AREA);

        backend.prepare({ ...prepared, game: withCombatant(prepared.game, RIVAL_ZONE, WARRIOR_POSITION, card) });
        await backend.reloadPage();
        await backend.waitForBoardDrawn();
        await waitForStillFrame(page);
        backend.emitGameEvent('PLAYER_ATTACK_CARD', {
            game: emptied,
            sourcePlayer: prepared.game.zones[OWN_ZONE].owner,
            sourcePosition: WARRIOR_POSITION,
            targetPlayer: prepared.game.zones[RIVAL_ZONE].owner,
            targetPosition: WARRIOR_POSITION,
            armorDamage: ARMOR_DAMAGE,
            healthDamage: HEALTH_DAMAGE,
            targetDead: true
        });
        await hover(page, EMPTY_TABLE);

        return { neverThere, afterDeath: await frameOf(page, EQUIPPED_CARD_AREA) };
    }

    test('removes the card from the board drawn afterwards', async ({ page, backend }) => {
        const { neverThere, afterDeath } = await drawSlotAfterDeath(page, backend, warrior);

        expect(await sameFrame(page, afterDeath, neverThere)).toBe(true);
    });

    test('removes its equipment with it', async ({ page, backend }) => {
        const { neverThere, afterDeath } = await drawSlotAfterDeath(page, backend, equipped);

        expect(await sameFrame(page, afterDeath, neverThere)).toBe(true);
    });
});

// ELIM-3, VIEW-7, VIEW-33
test.describe('death of a leader with the animations on', () => {
    test.use({ instantMotion: false });

    test('plays its animation over several frames', async ({ page, backend }) => {
        const { game } = createPreparedGame(3);
        await openBoard(page, backend, 3);
        const eliminated = withEliminatedPlayer(game, TOP_RIVAL_ZONE);
        const loser = eliminated.zones[TOP_RIVAL_ZONE].owner;

        backend.emitGameEvent('PLAYER_ATTACK_CARD', {
            game: eliminated,
            sourcePlayer: game.zones[OWN_ZONE].owner,
            sourcePosition: WARRIOR_POSITION,
            targetPlayer: loser,
            targetPosition: LEADER_POSITION,
            armorDamage: 0,
            healthDamage: LEADER_HEALTH,
            targetDead: true
        });
        backend.emitGameEvent('PLAYER_DIE', { game: eliminated, targetPlayer: loser });

        expect(await countFramesBeforeEnd(page, TOP_RIVAL_LEADER_AREA)).toBeGreaterThan(1);
    });
});

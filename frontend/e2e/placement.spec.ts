import type { Page } from '@playwright/test';
import type BackendDouble from '@/support/BackendDouble';
import type { Area, Point } from '@/support/board';
import {
    DRAG_STEPS,
    EMPTY_OWN_SLOT,
    EMPTY_TABLE,
    EXPANDED_HAND_AREA,
    HAND_CARD,
    OWN_SLOT_AREA,
    OWN_WARRIOR,
    TOOLTIP_AREA,
    cardArea,
    countFramesBeforeEnd,
    dragTo,
    frameOf,
    hover,
    openBoard,
    openGame,
    sameFrame,
    waitForStillFrame
} from '@/support/board';
import { createEquipment, createPreparedGame, withCombatant } from '@/support/preparedGame';
import { expect, test } from '@/support/test';

const GAME_CODE = 'game-1';
const LOCAL_PLAYER = 'user-1';
const OWN_ZONE = 0;
const WARRIOR_POSITION = { row: 1, column: 0 };
const FREE_BACK_SLOT_POSITION = { row: 1, column: 1 };
/** The front row is the closest to the center of the table (CON-14), so it is drawn above the back row. */
const FRONT_OWN_SLOT: Point = { x: 960, y: 658 };
/** The equipment is the third card of the hand of the prepared game, and the expanded hand shows it to the right of the others. */
const HAND_EQUIPMENT: Point = { x: 1110, y: 1000 };
const HAND_EQUIPMENT_CODE = { code: '30', type: 'EQUIPMENT' };
const EQUIPMENT_DAMAGE = 3;
/** The strip of the hand at rest, at the bottom edge of the screen (VIEW-16). */
const RESTING_HAND_AREA: Area = { x: 700, y: 1030, width: 520, height: 50 };

test.describe('placement of a card of the hand', () => {
    test.beforeEach(async ({ page, backend }) => {
        await openBoard(page, backend);
    });

    // BOARD-5, UI-25
    test('sends no action to the front row while the back row has a gap', async ({ page, backend }) => {
        await dragTo(page, HAND_CARD, FRONT_OWN_SLOT);
        await waitForStillFrame(page);

        expect(backend.actions).toEqual([]);
    });

    // BOARD-5, UI-25
    test('leaves the card in the hand when the front row is not allowed', async ({ page }) => {
        await hover(page, EMPTY_TABLE);
        const handAtRest = await frameOf(page, EXPANDED_HAND_AREA);

        await dragTo(page, HAND_CARD, FRONT_OWN_SLOT);
        await hover(page, EMPTY_TABLE);

        expect(await sameFrame(page, await frameOf(page, EXPANDED_HAND_AREA), handAtRest)).toBe(true);
    });

    // VIEW-16, VIEW-32
    test('raises the rest of the hand to its strip after the drop', async ({ page }) => {
        await hover(page, HAND_CARD);
        await page.mouse.down();
        await page.mouse.move(EMPTY_OWN_SLOT.x, EMPTY_OWN_SLOT.y, { steps: DRAG_STEPS });
        await waitForStillFrame(page);
        const hiddenHand = await frameOf(page, RESTING_HAND_AREA);

        await page.mouse.up();
        await waitForStillFrame(page);

        expect(await sameFrame(page, await frameOf(page, RESTING_HAND_AREA), hiddenHand)).toBe(false);
    });
});

test.describe('movement of a card on the board', () => {
    const game = createPreparedGame(2).game;

    test.beforeEach(async ({ page, backend }) => {
        await openBoard(page, backend);
    });

    // BOARD-7, CON-14
    test('sends MOVE_ACTION to a free slot of its zone', async ({ page, backend }) => {
        await dragTo(page, OWN_WARRIOR, EMPTY_OWN_SLOT);

        expect(backend.actions).toEqual([
            {
                game: GAME_CODE,
                type: 'MOVE_ACTION',
                sourcePlayer: LOCAL_PLAYER,
                sourcePosition: WARRIOR_POSITION,
                targetPlayer: LOCAL_PLAYER,
                targetPosition: FREE_BACK_SLOT_POSITION
            }
        ]);
    });

    // BOARD-7, CON-17
    test('draws the card in the free slot after the event', async ({ page, backend }) => {
        const freeSlot = await frameOf(page, OWN_SLOT_AREA);
        const warrior = game.zones[OWN_ZONE].combatants[WARRIOR_POSITION.row][WARRIOR_POSITION.column].combatant;
        const moved = withCombatant(withCombatant(game, OWN_ZONE, WARRIOR_POSITION), OWN_ZONE, FREE_BACK_SLOT_POSITION, warrior);
        await dragTo(page, OWN_WARRIOR, EMPTY_OWN_SLOT);

        backend.emitGameEvent('PLAYER_MOVE_CARD', {
            game: moved,
            sourcePlayer: game.zones[OWN_ZONE].owner,
            sourcePosition: WARRIOR_POSITION,
            targetPlayer: game.zones[OWN_ZONE].owner,
            targetPosition: FREE_BACK_SLOT_POSITION
        });
        await hover(page, EMPTY_TABLE);

        expect(await sameFrame(page, await frameOf(page, OWN_SLOT_AREA), freeSlot)).toBe(false);
    });
});

test.describe('equipment dropped on a warrior', () => {
    const prepared = createPreparedGame(2);
    const [, , equipment] = prepared.hand;
    const warrior = prepared.game.zones[OWN_ZONE].combatants[WARRIOR_POSITION.row][WARRIOR_POSITION.column].combatant!;
    const equipped = { ...warrior, damage: warrior.damage! + EQUIPMENT_DAMAGE, equipment: [equipment] };

    /** The equipment is only under the pointer once the hand is expanded (VIEW-66). */
    async function dragEquipmentToWarrior(page: Page) {
        await hover(page, HAND_CARD);
        await dragTo(page, HAND_EQUIPMENT, OWN_WARRIOR);
    }

    function emitEquip(backend: BackendDouble) {
        backend.emitGameEvent('PLAYER_EQUIP_CARD', {
            game: withCombatant(prepared.game, OWN_ZONE, WARRIOR_POSITION, equipped),
            sourcePlayer: prepared.game.zones[OWN_ZONE].owner,
            sourceCard: equipment,
            targetPlayer: prepared.game.zones[OWN_ZONE].owner,
            targetPosition: WARRIOR_POSITION,
            targetDead: false
        });
    }

    test.beforeEach(async ({ page, backend }) => {
        await openBoard(page, backend);
    });

    // CON-14, EQUIP-3
    test('sends EQUIP_ACTION with the card and the slot of the warrior', async ({ page, backend }) => {
        await dragEquipmentToWarrior(page);

        expect(backend.actions).toEqual([
            {
                game: GAME_CODE,
                type: 'EQUIP_ACTION',
                sourcePlayer: LOCAL_PLAYER,
                sourceCard: HAND_EQUIPMENT_CODE,
                targetPlayer: LOCAL_PLAYER,
                targetPosition: WARRIOR_POSITION
            }
        ]);
    });

    // HAND-2, CON-13
    test('removes the equipment from the hand after the event', async ({ page, backend }) => {
        await hover(page, HAND_CARD);
        const fullHand = await frameOf(page, EXPANDED_HAND_AREA);
        await dragEquipmentToWarrior(page);

        emitEquip(backend);
        await hover(page, HAND_CARD);

        expect(await sameFrame(page, await frameOf(page, EXPANDED_HAND_AREA), fullHand)).toBe(false);
    });

    // UI-6
    test('puts the equipment back in the hand when the server rejects it', async ({ page, backend }) => {
        await hover(page, HAND_CARD);
        const fullHand = await frameOf(page, EXPANDED_HAND_AREA);
        backend.holdActions();
        await dragEquipmentToWarrior(page);

        await backend.rejectHeldActions('exception.player-action.allowed_only_on_turn');
        await hover(page, HAND_CARD);

        expect(await sameFrame(page, await frameOf(page, EXPANDED_HAND_AREA), fullHand)).toBe(true);
    });

    // EQUIP-1, EQUIP-4
    test('adds its values to the warrior after the event', async ({ page, backend }) => {
        await hover(page, OWN_WARRIOR);
        const panelBefore = await frameOf(page, TOOLTIP_AREA);
        await dragEquipmentToWarrior(page);

        emitEquip(backend);
        await hover(page, OWN_WARRIOR);

        expect(await sameFrame(page, await frameOf(page, TOOLTIP_AREA), panelBefore)).toBe(false);
    });
});

// EQUIP-5, VIEW-36
test.describe('equipment that only takes an attack, with the animations on', () => {
    test.use({ instantMotion: false });

    /** The table above the own warrior, where only the floating text is drawn. */
    const FLOATING_TEXT_AREA: Area = { x: 800, y: 660, width: 160, height: 50 };

    // VIEW-36, EQUIP-9
    test('raises a text over the card', async ({ page, backend }) => {
        const prepared = createPreparedGame(2);
        const { owner, combatants } = prepared.game.zones[OWN_ZONE];
        const warrior = combatants[WARRIOR_POSITION.row][WARRIOR_POSITION.column].combatant!;
        const equipment = createEquipment('30', { damage: 0, attacks: -1 });
        const equipped = { ...warrior, attacks: 0, attacksLeft: 0, attackAvailable: false, equipment: [equipment] };
        await openGame(page, backend, prepared);

        backend.emitGameEvent('PLAYER_EQUIP_CARD', {
            game: withCombatant(prepared.game, OWN_ZONE, WARRIOR_POSITION, equipped),
            sourcePlayer: owner,
            sourceCard: equipment,
            targetPlayer: owner,
            targetPosition: WARRIOR_POSITION,
            armorDamage: 0,
            healthDamage: 0,
            targetDead: false
        });

        expect(await countFramesBeforeEnd(page, FLOATING_TEXT_AREA)).toBeGreaterThan(0);
    });
});

test.describe('equipment that kills the warrior it is attached to', () => {
    const prepared = createPreparedGame(2);
    const emptied = withCombatant(prepared.game, OWN_ZONE, WARRIOR_POSITION);
    const poison = createEquipment('30', { texts: { name: 'Veneno de prueba', description: 'Equipo de prueba' }, damage: 5, health: -10 });

    function emitDeadlyEquip(backend: BackendDouble) {
        backend.emitGameEvent('PLAYER_EQUIP_CARD', {
            game: emptied,
            sourcePlayer: prepared.game.zones[OWN_ZONE].owner,
            sourceCard: poison,
            targetPlayer: prepared.game.zones[OWN_ZONE].owner,
            targetPosition: WARRIOR_POSITION,
            targetDead: true
        });
    }

    test('leaves its slot as if the card was never there', async ({ page, backend }) => {
        await openGame(page, backend, { ...prepared, game: emptied });
        await hover(page, EMPTY_TABLE);
        const neverThere = await frameOf(page, cardArea(OWN_WARRIOR));
        backend.prepare(prepared);
        await backend.reloadPage();
        await backend.waitForBoardDrawn();
        await waitForStillFrame(page);

        emitDeadlyEquip(backend);
        await hover(page, EMPTY_TABLE);

        expect(await sameFrame(page, await frameOf(page, cardArea(OWN_WARRIOR)), neverThere)).toBe(true);
    });

    test.describe('with the animations on', () => {
        test.use({ instantMotion: false });

        test('plays its equipment and its death over several frames', async ({ page, backend }) => {
            await openBoard(page, backend);
            await hover(page, EMPTY_TABLE);

            emitDeadlyEquip(backend);

            expect(await countFramesBeforeEnd(page, cardArea(OWN_WARRIOR))).toBeGreaterThan(0);
        });
    });
});

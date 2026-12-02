import type { Area } from '@/support/board';
import {
    EMPTY_OWN_SLOT,
    EMPTY_TABLE,
    END_TURN_BUTTON,
    EXPANDED_HAND_AREA,
    HAND_CARD,
    OWN_SLOT_AREA,
    OWN_WARRIOR,
    RIVAL_WARRIOR,
    countFramePixels,
    dragTo,
    frameOf,
    hasFrameSince,
    hover,
    openBoard,
    openGame,
    sameFrame,
    waitForStillFrame
} from '@/support/board';
import { createPreparedGame } from '@/support/preparedGame';
import { expect, test } from '@/support/test';

const RIVAL_ZONE = 1;
const NEXT_ROUND = 2;
const NOT_YOUR_TURN_KEY = 'exception.player-action.allowed_only_on_turn';

/** The panel of the round and the turn, in the top left corner (VIEW-44). */
const TURN_PANEL_AREA: Area = { x: 10, y: 10, width: 280, height: 70 };
const REJECTION_MESSAGE_AREA: Area = { x: 660, y: 40, width: 600, height: 40 };

/** The game of the prepared state, with the turn of the rival (UI-4). */
function createRivalTurnGame() {
    const prepared = createPreparedGame(2);
    const rival = prepared.game.zones[RIVAL_ZONE].owner;

    return { ...prepared, game: { ...prepared.game, playerWithTurn: rival } };
}

// UI-3, VIEW-44
test.describe('round and turn on the HUD', () => {
    const prepared = createPreparedGame(2);

    test.beforeEach(async ({ page, backend }) => {
        await openBoard(page, backend);
    });

    test('shows the turn of the rival when the turn changes', async ({ page, backend }) => {
        const ownTurn = await frameOf(page, TURN_PANEL_AREA);
        const rival = prepared.game.zones[RIVAL_ZONE].owner;

        backend.emitGameEvent('TURN_CHANGE', { game: { ...prepared.game, playerWithTurn: rival } });
        await waitForStillFrame(page);

        expect(await sameFrame(page, await frameOf(page, TURN_PANEL_AREA), ownTurn)).toBe(false);
    });

    test('shows the next round when the round changes', async ({ page, backend }) => {
        const firstRound = await frameOf(page, TURN_PANEL_AREA);

        backend.emitGameEvent('ROUND_CHANGE', { game: { ...prepared.game, round: NEXT_ROUND } });
        await waitForStillFrame(page);

        expect(await sameFrame(page, await frameOf(page, TURN_PANEL_AREA), firstRound)).toBe(false);
    });

    // CON-22
    test('shows the own turn again in the next round', async ({ page, backend }) => {
        const rival = prepared.game.zones[RIVAL_ZONE].owner;
        const rivalTurn = { ...prepared.game, playerWithTurn: rival };
        backend.emitGameEvent('TURN_CHANGE', { game: rivalTurn });
        await waitForStillFrame(page);
        const rivalTurnPanel = await frameOf(page, TURN_PANEL_AREA);

        backend.emitGameEvent('ROUND_CHANGE', { game: { ...rivalTurn, round: NEXT_ROUND } });
        backend.emitGameEvent('TURN_CHANGE', { game: { ...prepared.game, round: NEXT_ROUND } });
        await waitForStillFrame(page);

        expect(await sameFrame(page, await frameOf(page, TURN_PANEL_AREA), rivalTurnPanel)).toBe(false);
    });
});

// UI-4
test.describe('end of the turn', () => {
    // VIEW-43
    test('sends PASS_TURN with the button', async ({ page, backend }) => {
        await openBoard(page, backend);

        await page.mouse.click(END_TURN_BUTTON.x, END_TURN_BUTTON.y);

        await expect.poll(() => backend.actions.map((action) => action.type)).toEqual(['PASS_TURN']);
    });
});

// UI-4
test.describe('player without the turn', () => {
    test.beforeEach(async ({ page, backend }) => {
        await openGame(page, backend, createRivalTurnGame());
    });

    test('sends no action when clicking the end turn button', async ({ page, backend }) => {
        await page.mouse.click(END_TURN_BUTTON.x, END_TURN_BUTTON.y);
        await waitForStillFrame(page);

        expect(backend.actions).toEqual([]);
    });

    test('sends no action when dropping a card of the hand', async ({ page, backend }) => {
        await dragTo(page, HAND_CARD, EMPTY_OWN_SLOT);
        await waitForStillFrame(page);

        expect(backend.actions).toEqual([]);
    });

    test('selects no attacker', async ({ page }) => {
        const before = await countFramePixels(page, RIVAL_WARRIOR, 'green');
        await page.mouse.click(OWN_WARRIOR.x, OWN_WARRIOR.y);

        await hover(page, RIVAL_WARRIOR);

        expect(await hasFrameSince(page, RIVAL_WARRIOR, 'green', before)).toBe(false);
    });
});

// UI-6
test.describe('card of the hand rejected by the server', () => {
    test.beforeEach(async ({ page, backend }) => {
        await openBoard(page, backend);
        await hover(page, EMPTY_TABLE);
        backend.holdActions();
    });

    test('shows the message of the rejection', async ({ page, backend }) => {
        const noMessage = await frameOf(page, REJECTION_MESSAGE_AREA);
        await dragTo(page, HAND_CARD, EMPTY_OWN_SLOT);

        await backend.rejectHeldActions(NOT_YOUR_TURN_KEY);

        await expect.poll(async () => sameFrame(page, await frameOf(page, REJECTION_MESSAGE_AREA), noMessage)).toBe(false);
    });

    test('puts the card back in the hand', async ({ page, backend }) => {
        const fullHand = await frameOf(page, EXPANDED_HAND_AREA);
        await dragTo(page, HAND_CARD, EMPTY_OWN_SLOT);

        await backend.rejectHeldActions(NOT_YOUR_TURN_KEY);
        await hover(page, EMPTY_TABLE);

        expect(await sameFrame(page, await frameOf(page, EXPANDED_HAND_AREA), fullHand)).toBe(true);
    });

    test('empties the slot again', async ({ page, backend }) => {
        const emptySlot = await frameOf(page, OWN_SLOT_AREA);
        await dragTo(page, HAND_CARD, EMPTY_OWN_SLOT);

        await backend.rejectHeldActions(NOT_YOUR_TURN_KEY);
        await hover(page, EMPTY_TABLE);

        expect(await sameFrame(page, await frameOf(page, OWN_SLOT_AREA), emptySlot)).toBe(true);
    });
});

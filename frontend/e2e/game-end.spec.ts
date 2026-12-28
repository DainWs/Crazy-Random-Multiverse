import type { Page } from '@playwright/test';
import type { GameDto } from '@/api/dtos/GameDto';
import type { PartyDto } from '@/api/dtos/PartyDto';
import type BackendDouble from '@/support/BackendDouble';
import type { PreparedGame } from '@/support/preparedGame';
import {
    ACTION_WAIT_MS,
    CONFIRM_YES_BUTTON,
    ELIMINATION_DURATION_MS,
    END_TURN_BUTTON,
    EMPTY_TABLE,
    EXPANDED_HAND_AREA,
    HAND_CARD,
    OWN_WARRIOR,
    RIVAL_WARRIOR,
    SURRENDER_BUTTON,
    TABLE_AREA,
    frameOf,
    hover,
    openGame,
    sameFrame,
    waitForStillFrame
} from '@/support/board';
import { LOCAL_USER, createLoadingGame, createPreparedGame, withCombatant, withEliminatedPlayer } from '@/support/preparedGame';
import { expect, test } from '@/support/test';

const OWN_ZONE = 0;
const RIVAL_ZONE = 1;
const ATTACKER_POSITION = { row: 1, column: 0 };
const RIVAL_WARRIOR_POSITION = { row: 1, column: 0 };
const RIVAL_LEADER_POSITION = { row: 0, column: 0 };
const LEADER_HEALTH = 30;

/** A pixel of the background, which only changes when the veil of the result covers the screen. */
const BACKGROUND_PIXEL = { x: 200, y: 200, width: 1, height: 1 };

/** The attack and the death of a leader last at least 2.4 s, and a slow render only makes them longer. */
const ANIMATIONS_MIN_DURATION_MS = 2000;
const RESULT_TIMEOUT_MS = 15000;

/** The only thing protecting the rival leader is gone, so it can receive the last attack (PROT-2). */
function createGameWithExposedLeader(): PreparedGame {
    const prepared = createPreparedGame(2);
    prepared.game = withCombatant(prepared.game, RIVAL_ZONE, RIVAL_WARRIOR_POSITION);

    return prepared;
}

/** The server removes the cards of the eliminated player and has no player with the turn (ELIM-3, CON-23). */
function gameAfterLastAttack(game: GameDto): GameDto {
    const ended = withEliminatedPlayer(game, RIVAL_ZONE);
    delete ended.playerWithTurn;

    return ended;
}

/** The events of the last attack of a game, all together, in the order of CON-22. */
function emitLastAttack(backend: BackendDouble, game: GameDto): void {
    const ended = gameAfterLastAttack(game);
    const winner = game.zones[OWN_ZONE].owner;
    const loser = ended.zones[RIVAL_ZONE].owner;

    backend.emitGameEvent('PLAYER_ATTACK_CARD', {
        game: ended,
        sourcePlayer: winner,
        sourcePosition: ATTACKER_POSITION,
        targetPlayer: loser,
        targetPosition: RIVAL_LEADER_POSITION,
        armorDamage: 0,
        healthDamage: LEADER_HEALTH,
        targetDead: true
    });
    backend.emitGameEvent('PLAYER_DIE', { game: ended, targetPlayer: loser });
    backend.emitGameEvent('GAME_END', { game: ended });
    backend.emitGameEvent('GAME_END_WITH_WINNER', { game: ended, targetPlayer: winner });
}

async function isBackgroundCoveredWithin(page: Page, background: Buffer, durationMs: number): Promise<boolean> {
    const end = Date.now() + durationMs;

    while (Date.now() < end) {
        if (!(await frameOf(page, BACKGROUND_PIXEL)).equals(background)) {
            return true;
        }
    }

    return false;
}

test.describe('last attack of a game', () => {
    const prepared = createGameWithExposedLeader();

    test.beforeEach(async ({ page, backend }) => {
        await openGame(page, backend, prepared);
    });

    test.describe('with the animations on', () => {
        test.use({ instantMotion: false });

        // UI-4, WIN-4
        test('shows no result while the animations play', async ({ page, backend }) => {
            const background = await frameOf(page, BACKGROUND_PIXEL);

            emitLastAttack(backend, prepared.game);

            expect(await isBackgroundCoveredWithin(page, background, ANIMATIONS_MIN_DURATION_MS)).toBe(false);
        });
    });

    // WIN-4, VIEW-12
    test('shows the result after the last animation', async ({ page, backend }) => {
        const background = await frameOf(page, BACKGROUND_PIXEL);

        emitLastAttack(backend, prepared.game);

        await expect.poll(async () => (await frameOf(page, BACKGROUND_PIXEL)).equals(background), { timeout: RESULT_TIMEOUT_MS }).toBe(false);
    });
});

// ELIM-5, VIEW-11
test.describe('elimination of a rival in a game of three', () => {
    const prepared = createPreparedGame(3);

    test('keeps the game going and covers the zone of the eliminated rival', async ({ page, backend }) => {
        await openGame(page, backend, prepared);
        const before = await frameOf(page, TABLE_AREA);
        const eliminated = withEliminatedPlayer(prepared.game, RIVAL_ZONE);

        backend.emitGameEvent('PLAYER_DIE', { game: eliminated, targetPlayer: eliminated.zones[RIVAL_ZONE].owner });
        await waitForStillFrame(page, before);

        expect(await frameOf(page, TABLE_AREA)).not.toEqual(before);
    });
});

// VIEW-11, VIEW-20: the pulse of the gold frame reads the clock of its slot, which a reduced motion run skips. The frame never stays still, so the board is not waited for
test.describe('elimination of a rival with the animations on', () => {
    test.use({ reducedMotion: 'no-preference', instantMotion: false });
    const prepared = createPreparedGame(3);

    test('fades the zone in and shows the notice without errors', async ({ page, backend }) => {
        const errors: string[] = [];
        page.on('pageerror', (error) => errors.push(error.message));
        backend.prepare(prepared);
        await page.goto('/');
        await backend.waitForBoardDrawn();
        const eliminated = withEliminatedPlayer(prepared.game, RIVAL_ZONE);

        backend.emitGameEvent('PLAYER_DIE', { game: eliminated, targetPlayer: eliminated.zones[RIVAL_ZONE].owner });
        await page.waitForTimeout(ELIMINATION_DURATION_MS);

        expect(errors).toEqual([]);
    });
});

// UI-8, UI-15, SPEC-3
test.describe('spectator who was eliminated', () => {
    const LEAVE_BUTTON = { x: 1850, y: 1035 };
    const prepared = createPreparedGame(3);

    test('leaves the game after confirming and returns to the main menu', async ({ page, backend }) => {
        await openGame(page, backend, prepared);
        const eliminated = withEliminatedPlayer(prepared.game, OWN_ZONE);
        backend.emitGameEvent('PLAYER_DIE', { game: eliminated, targetPlayer: eliminated.zones[OWN_ZONE].owner });
        await waitForStillFrame(page);

        await page.mouse.click(LEAVE_BUTTON.x, LEAVE_BUTTON.y);
        await waitForStillFrame(page);
        await page.mouse.click(CONFIRM_YES_BUTTON.x, CONFIRM_YES_BUTTON.y);

        await expect(page.getByRole('menuitem', { name: 'Crear partida' })).toBeVisible();
        expect(backend.leaveCalls).toBe(1);
    });

    test.describe('with the animations on', () => {
        test.use({ instantMotion: false });

        const SPECTATOR_LABEL_AREA = { x: 1600, y: 975, width: 300, height: 35 };
        /** The elimination lasts 4200 ms (VIEW-11), and a slow render only makes it longer. */
        const ELIMINATION_MIN_DURATION_MS = 3800;

        async function hasLabelWithin(page: Page, noLabel: Buffer, durationMs: number): Promise<boolean> {
            const end = Date.now() + durationMs;

            while (Date.now() < end) {
                if (!(await sameFrame(page, await frameOf(page, SPECTATOR_LABEL_AREA), noLabel))) {
                    return true;
                }
            }

            return false;
        }

        test.beforeEach(async ({ page, backend }) => {
            await openGame(page, backend, prepared);
        });

        // VIEW-28
        test('is not told that they are watching while the elimination plays', async ({ page, backend }) => {
            const noLabel = await frameOf(page, SPECTATOR_LABEL_AREA);
            const eliminated = withEliminatedPlayer(prepared.game, OWN_ZONE);

            backend.emitGameEvent('PLAYER_DIE', { game: eliminated, targetPlayer: eliminated.zones[OWN_ZONE].owner });

            expect(await hasLabelWithin(page, noLabel, ELIMINATION_MIN_DURATION_MS)).toBe(false);
        });

        // VIEW-28
        test('is told that they are watching when the elimination ends', async ({ page, backend }) => {
            const noLabel = await frameOf(page, SPECTATOR_LABEL_AREA);
            const eliminated = withEliminatedPlayer(prepared.game, OWN_ZONE);
            backend.emitGameEvent('PLAYER_DIE', { game: eliminated, targetPlayer: eliminated.zones[OWN_ZONE].owner });
            await page.waitForTimeout(ELIMINATION_MIN_DURATION_MS);

            expect(await hasLabelWithin(page, noLabel, RESULT_TIMEOUT_MS)).toBe(true);
        });
    });
});

const SURRENDER_DIALOG = { clip: { x: 699, y: 439, width: 522, height: 202 }, maxDiffPixels: 0 };
/** The title and the winner of the result, without the countdown line below them, which changes every second (VIEW-23). */
const RESULT_TEXTS = { clip: { x: 580, y: 444, width: 760, height: 160 }, maxDiffPixels: 0, timeout: RESULT_TIMEOUT_MS };
const RIVAL_USER = { id: 'user-2', username: 'Rival', ai: false };
const NEXT_GAME_CODE = 'game-2';

/** The party once the server unlocks it, with the members of the game that ended (WIN-5). */
function createUnlockedParty(): PartyDto {
    return {
        code: 'party-1',
        name: LOCAL_USER.username,
        gameMode: 'CLASSIC',
        userCount: 2,
        maxUsers: 4,
        owner: LOCAL_USER,
        users: [LOCAL_USER, RIVAL_USER],
        locked: false,
        aiAvailable: false
    };
}

/** The rival kills the leader of the local player, so the game ends with the defeat of the local player (ELIM-3, WIN-3). */
function emitDefeat(backend: BackendDouble, game: GameDto): void {
    const ended = withEliminatedPlayer(game, OWN_ZONE);
    delete ended.playerWithTurn;

    backend.emitGameEvent('PLAYER_DIE', { game: ended, targetPlayer: ended.zones[OWN_ZONE].owner });
    backend.emitGameEvent('GAME_END', { game: ended });
    backend.emitGameEvent('GAME_END_WITH_WINNER', { game: ended, targetPlayer: game.zones[RIVAL_ZONE].owner });
}

async function waitForResult(page: Page, background: Buffer): Promise<void> {
    await expect.poll(async () => (await frameOf(page, BACKGROUND_PIXEL)).equals(background), { timeout: RESULT_TIMEOUT_MS }).toBe(false);
}

// UI-15, ELIM-2
test.describe('surrender', () => {
    test.beforeEach(async ({ page, backend }) => {
        await openGame(page, backend, createPreparedGame(2));
        await page.mouse.click(SURRENDER_BUTTON.x, SURRENDER_BUTTON.y);
        await waitForStillFrame(page);
    });

    test('asks for confirmation', async ({ page }) => {
        await expect(page).toHaveScreenshot('surrender-dialog.png', SURRENDER_DIALOG);
    });

    test('sends no action before the answer', async ({ backend }) => {
        expect(backend.actions).toEqual([]);
    });

    test('sends no action with Escape', async ({ page, backend }) => {
        await page.keyboard.press('Escape');
        await waitForStillFrame(page);

        expect(backend.actions).toEqual([]);
    });

    test('sends SURRENDER_ACTION on confirming', async ({ page, backend }) => {
        await page.mouse.click(CONFIRM_YES_BUTTON.x, CONFIRM_YES_BUTTON.y);

        await expect.poll(() => backend.actions.map((action) => action.type)).toEqual(['SURRENDER_ACTION']);
    });
});

// WIN-4, VIEW-23
test.describe('result of the game', () => {
    const prepared = createGameWithExposedLeader();

    test.beforeEach(async ({ page, backend }) => {
        await openGame(page, backend, prepared);
    });

    test('says victory and names the winner', async ({ page, backend }) => {
        emitLastAttack(backend, prepared.game);

        await expect(page).toHaveScreenshot('result-victory.png', RESULT_TEXTS);
    });

    test('says defeat and names the winner', async ({ page, backend }) => {
        emitDefeat(backend, prepared.game);

        await expect(page).toHaveScreenshot('result-defeat.png', RESULT_TEXTS);
    });

    test('disables the end turn button', async ({ page, backend }) => {
        const background = await frameOf(page, BACKGROUND_PIXEL);
        emitLastAttack(backend, prepared.game);
        await waitForResult(page, background);

        await page.mouse.click(END_TURN_BUTTON.x, END_TURN_BUTTON.y);
        await page.keyboard.press('Space');
        await page.waitForTimeout(ACTION_WAIT_MS);

        expect(backend.actions).toEqual([]);
    });
});

// WIN-5, UI-17
test.describe('party after the result', () => {
    const prepared = createGameWithExposedLeader();

    test.beforeEach(async ({ page, backend }) => {
        await openGame(page, backend, prepared);
        const background = await frameOf(page, BACKGROUND_PIXEL);
        emitLastAttack(backend, prepared.game);
        await waitForResult(page, background);
        backend.emitUpdatedParty(createUnlockedParty());
    });

    test('goes back to the party when it unlocks', async ({ page }) => {
        await expect(page.getByRole('heading', { name: 'Partida de Tester' })).toBeVisible();
    });
});

// UI-17
test.describe('second game of the party', () => {
    const prepared = createGameWithExposedLeader();

    test('starts without errors from the first', async ({ page, backend }) => {
        const errors: string[] = [];
        page.on('pageerror', (error) => errors.push(error.message));
        await openGame(page, backend, prepared);
        const background = await frameOf(page, BACKGROUND_PIXEL);
        emitLastAttack(backend, prepared.game);
        await waitForResult(page, background);
        backend.emitUpdatedParty(createUnlockedParty());
        await expect(page.getByRole('heading', { name: 'Partida de Tester' })).toBeVisible();
        const next = createPreparedGame(2).game;

        backend.emitGameEvent('GAME_LOADING', { game: { ...createLoadingGame(2).game, code: NEXT_GAME_CODE } });
        await expect.poll(() => backend.readyCalls).toBe(1);
        backend.emitGameEvent('GAME_START', { game: { ...next, code: NEXT_GAME_CODE } });
        await waitForStillFrame(page);
        await page.mouse.click(OWN_WARRIOR.x, OWN_WARRIOR.y);
        await hover(page, RIVAL_WARRIOR);
        await page.mouse.click(RIVAL_WARRIOR.x, RIVAL_WARRIOR.y);

        await expect.poll(() => backend.actions.map((action) => action.game)).toEqual([NEXT_GAME_CODE]);
        expect(errors).toEqual([]);
    });
});

// ELIM-3, SPEC-1, UI-8
test.describe('player who was eliminated', () => {
    const prepared = createPreparedGame(3);

    test.beforeEach(async ({ page, backend }) => {
        await openGame(page, backend, prepared);
        const eliminated = withEliminatedPlayer(prepared.game, OWN_ZONE);
        backend.emitGameEvent('PLAYER_DIE', { game: eliminated, targetPlayer: eliminated.zones[OWN_ZONE].owner });
        await waitForStillFrame(page);
    });

    test('has an empty hand', async ({ page }) => {
        await hover(page, EMPTY_TABLE);
        const noHand = await frameOf(page, EXPANDED_HAND_AREA);

        await hover(page, HAND_CARD);

        expect(await sameFrame(page, await frameOf(page, EXPANDED_HAND_AREA), noHand)).toBe(true);
    });

    test('sends no action when clicking the buttons of a player', async ({ page, backend }) => {
        await page.mouse.click(END_TURN_BUTTON.x, END_TURN_BUTTON.y);
        await page.mouse.click(SURRENDER_BUTTON.x, SURRENDER_BUTTON.y);
        await page.waitForTimeout(ACTION_WAIT_MS);

        expect(backend.actions).toEqual([]);
    });
});

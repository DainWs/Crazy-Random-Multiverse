import type { Page } from '@playwright/test';
import type BackendDouble from '@/support/BackendDouble';
import { cardImageKey } from '@/domain/ResourceKeys';
import { OWN_WARRIOR, RIVAL_WARRIOR, TABLE_AREA, frameOf, hover, sameFrame, waitForStillFrame } from '@/support/board';
import { createLoadingGame, createPreparedGame } from '@/support/preparedGame';
import { expect, test } from '@/support/test';

/** The loading screen is centered on the window of 1920 by 1080, with its panel a little below the middle (VIEW-29). */
const LOADING_VIEW = { clip: { x: 660, y: 450, width: 600, height: 260 }, maxDiffPixels: 0 };
const RETRY_BUTTON = { x: 960, y: 644 };
const REQUIRED_TEXTURE = 'card.unknown';

async function openLoadWaitingForTexture(page: Page, backend: BackendDouble): Promise<void> {
    backend.holdTexture(REQUIRED_TEXTURE);

    await page.goto('/');
    await expect.poll(() => backend.textureRequests).toContain(REQUIRED_TEXTURE);
    await waitForStillFrame(page);
}

async function openLoadWithFailedTexture(page: Page, backend: BackendDouble): Promise<void> {
    backend.failTextureOnce(REQUIRED_TEXTURE);

    await page.goto('/');
    await expect.poll(() => backend.textureRequests).toContain(REQUIRED_TEXTURE);
    await waitForStillFrame(page);
}

test.describe('game load', () => {
    test.beforeEach(({ backend }) => {
        backend.prepareLoading(createLoadingGame(2));
    });

    // UI-22
    test('shows the progress of the downloads', async ({ page, backend }) => {
        await openLoadWaitingForTexture(page, backend);

        await expect(page).toHaveScreenshot('loading.png', LOADING_VIEW);
    });

    // LOAD-2
    test('sends no ready while a download is pending', async ({ page, backend }) => {
        await openLoadWaitingForTexture(page, backend);

        expect(backend.readyCalls).toBe(0);
    });

    // LOAD-2
    test('sends ready after the downloads', async ({ page, backend }) => {
        await openLoadWaitingForTexture(page, backend);

        await backend.releaseTextures();

        await expect.poll(() => backend.readyCalls).toBe(1);
    });

    // UI-22
    test('shows the wait for the other players', async ({ page, backend }) => {
        await openLoadWaitingForTexture(page, backend);

        await backend.releaseTextures();
        await expect.poll(() => backend.readyCalls).toBe(1);
        await waitForStillFrame(page);

        await expect(page).toHaveScreenshot('waiting.png', LOADING_VIEW);
    });

    // LOAD-2
    test('reaches the board when the game starts after ready', async ({ page, backend }) => {
        await openLoadWaitingForTexture(page, backend);
        await backend.releaseTextures();
        await expect.poll(() => backend.readyCalls).toBe(1);
        await waitForStillFrame(page);
        const waiting = await frameOf(page, TABLE_AREA);
        const started = createPreparedGame(2).game;

        backend.emitGameEvent('GAME_START', { game: started });
        await waitForStillFrame(page, waiting);

        expect(await sameFrame(page, await frameOf(page, TABLE_AREA), waiting)).toBe(false);
    });

    // UI-12
    test('shows the failure of a download', async ({ page, backend }) => {
        await openLoadWithFailedTexture(page, backend);

        await expect(page).toHaveScreenshot('load-failed.png', LOADING_VIEW);
    });

    // UI-12
    test('sends no ready after a failed download', async ({ page, backend }) => {
        await openLoadWithFailedTexture(page, backend);

        expect(backend.readyCalls).toBe(0);
    });

    // UI-12
    test('retries only the download that failed', async ({ page, backend }) => {
        await openLoadWithFailedTexture(page, backend);
        const requestsBeforeRetry = backend.textureRequests.length;

        await page.mouse.click(RETRY_BUTTON.x, RETRY_BUTTON.y);
        await expect.poll(() => backend.readyCalls).toBe(1);

        expect(backend.textureRequests.slice(requestsBeforeRetry)).toEqual([REQUIRED_TEXTURE]);
    });
});

// LOAD-4, LOAD-5
test.describe('cancelled game load', () => {
    test('goes back to the party, explains it and sends no ready', async ({ page, backend }) => {
        const prepared = createLoadingGame(2);
        backend.prepareLoading(prepared);
        await openLoadWaitingForTexture(page, backend);

        backend.emitGameEvent('GAME_CANCELLED', { game: prepared.game });
        await backend.releaseTextures();

        await expect(page.getByRole('alert')).toContainText('La partida se ha cancelado');
        expect(backend.readyCalls).toBe(0);
    });
});

// UI-21
test.describe('art of a card that fails to download', () => {
    const RIVAL_ART_KEY = cardImageKey('WARRIOR', '11', 'COMMON');

    test('keeps the game going', async ({ page, backend }) => {
        const errors: string[] = [];
        page.on('pageerror', (error) => errors.push(error.message));
        backend.prepare(createPreparedGame(2));
        backend.failTextureOnce(RIVAL_ART_KEY);

        await page.goto('/');
        await expect.poll(() => backend.textureRequests).toContain(RIVAL_ART_KEY);
        await waitForStillFrame(page);
        await page.mouse.click(OWN_WARRIOR.x, OWN_WARRIOR.y);
        await hover(page, RIVAL_WARRIOR);
        await page.mouse.click(RIVAL_WARRIOR.x, RIVAL_WARRIOR.y);

        await expect.poll(() => backend.actions.map((action) => action.type)).toEqual(['ATTACK_ACTION']);
        expect(errors).toEqual([]);
    });
});

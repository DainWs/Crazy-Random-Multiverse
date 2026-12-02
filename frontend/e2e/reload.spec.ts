import type { Page } from '@playwright/test';
import type BackendDouble from '@/support/BackendDouble';
import { EMPTY_TABLE, EXPANDED_HAND_AREA, HAND_CARD, frameOf, hover, openBoard, openGame, sameFrame, waitForStillFrame } from '@/support/board';
import { createEquipment, createLoadingGame, createPreparedGame, createWarrior } from '@/support/preparedGame';
import { expect, test } from '@/support/test';

const FIXED_TEXTURE = 'card.unknown';

function requestsOf(backend: BackendDouble, key: string): number {
    return backend.textureRequests.filter((requested) => requested === key).length;
}

async function reloadDuringTheGame(page: Page, backend: BackendDouble): Promise<void> {
    await backend.reloadPage();
    await backend.waitForBoardDrawn();
    await waitForStillFrame(page);
}

async function reloadDuringTheLoad(page: Page, backend: BackendDouble): Promise<void> {
    await backend.reloadPage();
    await expect.poll(() => requestsOf(backend, FIXED_TEXTURE)).toBe(2);
    await waitForStillFrame(page);
}

test.describe('page reload', () => {
    test.describe('during a game', () => {
        test.beforeEach(async ({ page, backend }) => {
            await openBoard(page, backend);
        });

        // CON-23
        test('shows the board again', async ({ page, backend }) => {
            const boardBeforeReload = await page.screenshot();

            await reloadDuringTheGame(page, backend);

            expect(await sameFrame(page, await page.screenshot(), boardBeforeReload)).toBe(true);
        });

        // LOAD-6
        test('downloads the fixed resources again', async ({ page, backend }) => {
            await reloadDuringTheGame(page, backend);

            expect(requestsOf(backend, FIXED_TEXTURE)).toBe(2);
        });

        // LOAD-6
        test('sends no ready', async ({ page, backend }) => {
            await reloadDuringTheGame(page, backend);

            expect(backend.readyCalls).toBe(0);
        });
    });

    test.describe('during the load', () => {
        test.beforeEach(async ({ page, backend }) => {
            backend.prepareLoading(createLoadingGame(2));
            backend.holdTexture(FIXED_TEXTURE);

            await page.goto('/');
            await expect.poll(() => requestsOf(backend, FIXED_TEXTURE)).toBe(1);
            await waitForStillFrame(page);
        });

        // CON-23
        test('goes back to the loading screen', async ({ page, backend }) => {
            const loadingBeforeReload = await page.screenshot();

            await reloadDuringTheLoad(page, backend);

            expect(await sameFrame(page, await page.screenshot(), loadingBeforeReload)).toBe(true);
        });

        // LOAD-2
        test('confirms ready after the downloads', async ({ page, backend }) => {
            await reloadDuringTheLoad(page, backend);

            await backend.releaseTextures();

            await expect.poll(() => backend.readyCalls).toBe(1);
        });
    });
});

// UI-9
test.describe('lost connection', () => {
    test.beforeEach(async ({ page, backend }) => {
        await openBoard(page, backend);
    });

    test('covers the game while the client reconnects and uncovers it when the state is back', async ({ page, backend }) => {
        const notice = page.getByRole('alert');

        backend.dropSocket();

        await expect(notice).toHaveText('Sin conexión. Reconectando...');
        await expect(notice).toBeHidden();
    });
});

// CON-11, CON-13, HAND-4
test.describe('hand with copies of the same card', () => {
    const prepared = createPreparedGame(2);
    const withCopies = { ...prepared, hand: [createWarrior('20'), createWarrior('20'), createEquipment('30')] };

    async function frameOfExpandedHand(page: Page) {
        await hover(page, HAND_CARD);
        const expandedHand = await frameOf(page, EXPANDED_HAND_AREA);
        await hover(page, EMPTY_TABLE);

        return expandedHand;
    }

    test.beforeEach(async ({ page, backend }) => {
        await openGame(page, backend, withCopies);
    });

    test('is restored after a reload', async ({ page, backend }) => {
        const handBefore = await frameOfExpandedHand(page);

        await reloadDuringTheGame(page, backend);

        expect(await sameFrame(page, await frameOfExpandedHand(page), handBefore)).toBe(true);
    });

    test('is restored after a lost connection', async ({ page, backend }) => {
        const handBefore = await frameOfExpandedHand(page);

        backend.dropSocket();
        await expect(page.getByRole('alert')).toBeVisible();
        await expect(page.getByRole('alert')).toBeHidden();

        expect(await sameFrame(page, await frameOfExpandedHand(page), handBefore)).toBe(true);
    });
});

// UI-24
test.describe('server unreachable at startup', () => {
    test('shows the main menu with a notice to reload the page', async ({ page, backend }) => {
        backend.makeUnreachable();

        await page.goto('/');

        await expect(page.getByRole('menuitem', { name: 'Crear partida' })).toBeVisible();
        await expect(page.getByRole('alert')).toContainText('Recarga la página');
    });

    // UI-32
    test('puts the focus on the button of the notice and keeps it there', async ({ page, backend }) => {
        backend.makeUnreachable();

        await page.goto('/');
        const dismiss = page.getByRole('button', { name: 'Aceptar' });
        await expect(dismiss).toBeFocused();
        await page.keyboard.press('Tab');

        await expect(dismiss).toBeFocused();
    });
});

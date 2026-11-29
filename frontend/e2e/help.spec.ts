import type { Page } from '@playwright/test';
import type BackendDouble from '@/support/BackendDouble';
import { MENU_BUTTON, openGame, waitForStillFrame } from '@/support/board';
import { createPreparedGame } from '@/support/preparedGame';
import { expect, test } from '@/support/test';

const ACTION_WAIT_MS = 1000;
const LEGEND_ROWS = 8;
const RULE_PARAGRAPHS = 6;

/** Opens the board with the extra signals of the marks on (UI-31). */
async function openGameWithExtraMarks(page: Page, backend: BackendDouble): Promise<void> {
    backend.prepare(createPreparedGame(2));

    await page.goto('/?extraMarks=1');
    await expect(page.locator('#game-container')).toBeVisible();
    await backend.waitForBoardDrawn();
    await waitForStillFrame(page);
}

// UI-34
test.describe('help in the main menu', () => {
    test('has no help button', async ({ page }) => {
        await page.goto('/');

        await expect(page.getByRole('button', { name: 'Ayuda' })).toBeHidden();
    });
});

// UI-34, VIEW-58
test.describe('help in the game', () => {
    test.beforeEach(async ({ page, backend }) => {
        await openGame(page, backend, createPreparedGame(2));
        await page.mouse.click(MENU_BUTTON.x, MENU_BUTTON.y);
        await page.getByRole('menuitem', { name: 'Ayuda' }).click();
        await expect(page.getByRole('dialog')).toBeVisible();
    });

    test('opens the panel with the legend of the marks', async ({ page }) => {
        await expect(page.getByRole('dialog').getByRole('listitem')).toHaveCount(LEGEND_ROWS);
    });

    test('closes with its own button', async ({ page }) => {
        await page.getByRole('button', { name: 'Cerrar' }).click();

        await expect(page.getByRole('dialog')).toBeHidden();
    });

    test('closes with Escape', async ({ page }) => {
        await page.keyboard.press('Escape');

        await expect(page.getByRole('dialog')).toBeHidden();
    });

    test('closes with a click outside it', async ({ page }) => {
        await page.mouse.click(20, 500);

        await expect(page.getByRole('dialog')).toBeHidden();
    });

    test('stays open with a click inside it', async ({ page }) => {
        await page.getByRole('heading', { name: 'Ayuda' }).click();

        await expect(page.getByRole('dialog')).toBeVisible();
    });

    test('puts the focus on the close button', async ({ page }) => {
        await expect(page.getByRole('button', { name: 'Cerrar' })).toBeFocused();
    });

    // UI-34
    test('scrolls the sections with the keyboard', async ({ page }) => {
        const sections = page.getByRole('region', { name: 'Ayuda' });

        await page.keyboard.press('Tab');
        await expect(sections).toBeFocused();
        await page.keyboard.press('End');

        await expect.poll(() => sections.evaluate((element) => element.scrollTop)).toBeGreaterThan(0);
    });

    // UI-4, UI-32
    test('does not end the turn with Space while it is open', async ({ page, backend }) => {
        await page.getByRole('heading', { name: 'Ayuda' }).click();

        await page.keyboard.press('Space');
        await page.waitForTimeout(ACTION_WAIT_MS);

        expect(backend.actions).toEqual([]);
    });

    test('shows no signal of the marks in the base game', async ({ page }) => {
        await expect(page.getByRole('dialog').getByText('Señal:')).toHaveCount(0);
    });

    test('draws the legend in the base game', async ({ page }) => {
        await expect(page.getByRole('dialog')).toHaveScreenshot('help-legend.png', { maxDiffPixels: 0 });
    });

    // UI-35
    test('shows the six paragraphs of the rules', async ({ page }) => {
        await expect(page.getByRole('region', { name: 'Reglas' }).getByRole('paragraph')).toHaveCount(RULE_PARAGRAPHS);
    });

    // UI-35
    test('starts the rules with the goal', async ({ page }) => {
        const goal = page.getByRole('region', { name: 'Reglas' }).getByRole('paragraph').first();

        await expect(goal).toHaveText(
            'Objetivo. Cada jugador tiene un líder a la vista de todos. ' +
                'Elimina a los líderes rivales antes de que eliminen al tuyo: gana el último jugador vivo.'
        );
    });

    // UI-35, VIEW-58
    test('draws the rules at the end of the panel', async ({ page }) => {
        await page.getByRole('region', { name: 'Reglas' }).getByRole('paragraph').last().scrollIntoViewIfNeeded();

        await expect(page.getByRole('dialog')).toHaveScreenshot('help-rules.png', { maxDiffPixels: 0 });
    });
});

// UI-34, VIEW-58, UI-31
test.describe('help with the extra signals', () => {
    test.beforeEach(async ({ page, backend }) => {
        await openGameWithExtraMarks(page, backend);
        await page.mouse.click(MENU_BUTTON.x, MENU_BUTTON.y);
        await page.getByRole('menuitem', { name: 'Ayuda' }).click();
        await expect(page.getByRole('dialog')).toBeVisible();
    });

    test('shows the signal of each mark', async ({ page }) => {
        await expect(page.getByRole('dialog').getByText('Señal:')).toHaveCount(LEGEND_ROWS);
    });

    test('draws the legend with the second signals', async ({ page }) => {
        await expect(page.getByRole('dialog')).toHaveScreenshot('help-legend-extra-marks.png', { maxDiffPixels: 0 });
    });
});

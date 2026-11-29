import { ACTION_WAIT_MS, EMPTY_TABLE, MENU_BUTTON, MENU_VEIL_POINT, OWN_WARRIOR, hover, openGame } from '@/support/board';
import { createPreparedGame } from '@/support/preparedGame';
import { expect, test } from '@/support/test';

// UI-36, VIEW-60
test.describe('game menu', () => {
    test.beforeEach(async ({ page, backend }) => {
        await openGame(page, backend, createPreparedGame(2));
    });

    test('opens with Escape, with "Reanudar" selected', async ({ page }) => {
        await page.keyboard.press('Escape');

        await expect(page.getByRole('menuitem')).toHaveText(['Reanudar', 'Ajustes', 'Ayuda']);
    });

    // VIEW-60
    test('draws the options on the left over the veil', async ({ page }) => {
        await page.keyboard.press('Escape');

        await expect(page).toHaveScreenshot('game-menu.png', { maxDiffPixels: 0 });
    });

    test('opens with the menu button', async ({ page }) => {
        await page.mouse.click(MENU_BUTTON.x, MENU_BUTTON.y);

        await expect(page.getByRole('menu')).toBeVisible();
    });

    test('closes with Escape', async ({ page }) => {
        await page.keyboard.press('Escape');

        await page.keyboard.press('Escape');

        await expect(page.getByRole('menu')).toBeHidden();
    });

    test('closes with a click on the veil', async ({ page }) => {
        await page.keyboard.press('Escape');

        await page.mouse.click(MENU_VEIL_POINT.x, MENU_VEIL_POINT.y);

        await expect(page.getByRole('menu')).toBeHidden();
    });

    test('closes with "Reanudar"', async ({ page }) => {
        await page.keyboard.press('Escape');

        await page.keyboard.press('Enter');

        await expect(page.getByRole('menu')).toBeHidden();
    });

    test('opens the settings screen with Tab and Enter', async ({ page }) => {
        await page.keyboard.press('Escape');

        await page.keyboard.press('Tab');
        await page.keyboard.press('Enter');

        await expect(page.getByRole('heading', { name: 'Ajustes' })).toBeVisible();
    });

    test('opens the help panel with Shift+Tab and Enter', async ({ page }) => {
        await page.keyboard.press('Escape');

        await page.keyboard.press('Shift+Tab');
        await page.keyboard.press('Enter');

        await expect(page.getByRole('heading', { name: 'Ayuda' })).toBeVisible();
    });

    test('goes back to the game, not to the menu, when the help closes', async ({ page }) => {
        await page.keyboard.press('Escape');
        await page.getByRole('menuitem', { name: 'Ayuda' }).click();

        await page.keyboard.press('Escape');

        await expect(page.getByRole('dialog').or(page.getByRole('menu'))).toBeHidden();
    });

    test('does not end the turn with Space while it is open', async ({ page, backend }) => {
        await page.keyboard.press('Escape');

        await page.keyboard.press('Space');
        await page.waitForTimeout(ACTION_WAIT_MS);

        expect(backend.actions).toEqual([]);
    });

    // VIEW-4
    test('cancels the attack selection with Escape without opening the menu', async ({ page }) => {
        await page.mouse.click(OWN_WARRIOR.x, OWN_WARRIOR.y);
        await hover(page, EMPTY_TABLE);

        await page.keyboard.press('Escape');

        await expect(page.getByRole('menu')).toBeHidden();
    });
});

import type { Page } from '@playwright/test';
import { ACTION_WAIT_MS, MENU_BUTTON, openGame, waitForStillFrame } from '@/support/board';
import { createPreparedGame } from '@/support/preparedGame';
import { expect, test } from '@/support/test';

const SETTINGS_TABS = ['Perfil', 'Gráficos', 'Controles', 'Créditos'];

async function openSettingsFromMainMenu(page: Page) {
    await page.goto('/');
    await page.getByRole('menuitem', { name: 'Ajustes' }).click();
    await expect(page.getByRole('dialog')).toBeVisible();
}

// UI-33
test.describe('settings in the main menu', () => {
    test.beforeEach(async ({ page }) => {
        await openSettingsFromMainMenu(page);
    });

    test('lists its four tabs in order, opening on "Perfil"', async ({ page }) => {
        await expect(page.getByRole('tab')).toHaveText(SETTINGS_TABS);
        await expect(page.getByRole('tab', { name: 'Perfil' })).toHaveAttribute('aria-selected', 'true');
    });

    test('closes with its X', async ({ page }) => {
        await page.getByRole('button', { name: 'Cerrar' }).click();

        await expect(page.getByRole('dialog')).toBeHidden();
    });

    // UI-33
    test('stays open with Escape outside the game screen', async ({ page }) => {
        await page.keyboard.press('Escape');

        await expect(page.getByRole('dialog')).toBeVisible();
    });

    // UI-33
    test('stays open with a click on the content', async ({ page }) => {
        await page.getByRole('heading', { name: 'Ajustes' }).click();

        await expect(page.getByRole('dialog')).toBeVisible();
    });

    // VIEW-57
    test('chooses the top-down camera the first time', async ({ page }) => {
        await page.getByRole('tab', { name: 'Gráficos' }).click();

        await expect(page.getByRole('radio', { name: 'Cenital' })).toBeChecked();
        await expect(page.getByRole('radio', { name: 'Inclinada' })).not.toBeChecked();
    });

    // VIEW-57
    test('keeps the chosen camera after reloading the page', async ({ page, backend }) => {
        await page.getByRole('tab', { name: 'Gráficos' }).click();
        await page.getByRole('radio', { name: 'Inclinada' }).check();

        await backend.reloadPage();
        await page.getByRole('menuitem', { name: 'Ajustes' }).click();
        await page.getByRole('tab', { name: 'Gráficos' }).click();

        await expect(page.getByRole('radio', { name: 'Inclinada' })).toBeChecked();
    });

    // UI-32, UI-33
    test('lists the keys of the game in "Controles"', async ({ page }) => {
        await page.getByRole('tab', { name: 'Controles' }).click();

        await expect(page.getByRole('term')).toHaveText([
            'Espacio',
            'Escape',
            'Tab',
            'Mayús + Tab',
            'Flecha izquierda o arriba',
            'Flecha derecha o abajo',
            'Intro'
        ]);
    });

    test('opens on "Perfil" again after it is closed', async ({ page }) => {
        await page.getByRole('tab', { name: 'Gráficos' }).click();
        await page.getByRole('button', { name: 'Cerrar' }).click();

        await page.getByRole('menuitem', { name: 'Ajustes' }).click();

        await expect(page.getByRole('tab', { name: 'Perfil' })).toHaveAttribute('aria-selected', 'true');
    });
});

// UI-13, USER-3
test.describe('name in the settings', () => {
    test.beforeEach(async ({ page }) => {
        await openSettingsFromMainMenu(page);
    });

    test('shows the name of the user', async ({ page }) => {
        await expect(page.getByRole('textbox', { name: 'Nombre' })).toHaveValue('Tester');
    });

    test('saves the new name with Guardar and shows it in the main menu', async ({ page, backend }) => {
        await page.getByRole('textbox', { name: 'Nombre' }).fill('  Marta  ');
        await page.getByRole('button', { name: 'Guardar' }).click();
        await page.getByRole('button', { name: 'Cerrar' }).click();

        await expect(page.getByText('Marta')).toBeVisible();
        expect(backend.lobbyRequests).toEqual(['PUT /user']);
    });

    test('saves the new name with Enter', async ({ page, backend }) => {
        await page.getByRole('textbox', { name: 'Nombre' }).fill('Marta');
        await page.getByRole('textbox', { name: 'Nombre' }).press('Enter');

        await expect.poll(() => backend.lobbyRequests).toEqual(['PUT /user']);
    });

    test('shows a rejected name below the field', async ({ page, backend }) => {
        backend.rejectNext('RENAME', 'exception.user.invalid_username');

        await page.getByRole('textbox', { name: 'Nombre' }).fill('Ma');
        await page.getByRole('button', { name: 'Guardar' }).click();

        await expect(page.getByRole('alert')).toHaveText('El nombre debe tener entre 3 y 20 caracteres');
    });

    test('loses a name that was typed and not saved', async ({ page }) => {
        await page.getByRole('textbox', { name: 'Nombre' }).fill('Marta');
        await page.getByRole('button', { name: 'Cerrar' }).click();

        await page.getByRole('menuitem', { name: 'Ajustes' }).click();

        await expect(page.getByRole('textbox', { name: 'Nombre' })).toHaveValue('Tester');
    });
});

// UI-33, UI-32
test.describe('settings in the game', () => {
    test.beforeEach(async ({ page, backend }) => {
        await openGame(page, backend, createPreparedGame(2));
        await page.mouse.click(MENU_BUTTON.x, MENU_BUTTON.y);
        await page.getByRole('menuitem', { name: 'Ajustes' }).click();
        await expect(page.getByRole('dialog')).toBeVisible();
    });

    test('does not end the turn with Space while it is open', async ({ page, backend }) => {
        await page.getByRole('heading', { name: 'Ajustes' }).click();

        await page.keyboard.press('Space');
        await page.waitForTimeout(ACTION_WAIT_MS);

        expect(backend.actions).toEqual([]);
    });

    test('disables the name inside a party', async ({ page }) => {
        await expect(page.getByRole('textbox', { name: 'Nombre' })).toBeDisabled();
        await expect(page.getByText('No puedes cambiar el nombre dentro de una party.')).toBeVisible();
    });

    // VIEW-57
    test('draws the board again with the camera chosen', async ({ page }) => {
        const topDown = await page.screenshot();

        await page.getByRole('tab', { name: 'Gráficos' }).click();
        await page.getByRole('radio', { name: 'Inclinada' }).check();
        await page.keyboard.press('Escape');
        await waitForStillFrame(page, topDown);

        await expect(page).toHaveScreenshot('camera-changed-to-tilted.png', { maxDiffPixels: 0 });
    });

    test('ends the turn with Space again once it is closed', async ({ page, backend }) => {
        await page.keyboard.press('Escape');

        await page.keyboard.press('Space');

        await expect.poll(() => backend.actions.map((action) => action.type)).toEqual(['PASS_TURN']);
    });
});

import { expect, test } from '@/support/test';

// UI-1, VIEW-69
test.describe('main menu', () => {
    test.beforeEach(async ({ page }) => {
        await page.goto('/');
        await expect(page.getByRole('menuitem')).toHaveCount(3);
    });

    test('shows the title and its three options in order', async ({ page }) => {
        await expect(page.getByRole('heading', { name: 'CRM Game' })).toBeVisible();
        await expect(page.getByRole('menuitem')).toHaveText(['Crear partida', 'Unirse a partida', 'Ajustes']);
    });

    // UI-13
    test('shows who is playing', async ({ page }) => {
        await expect(page.getByText('Jugando como')).toBeVisible();
        await expect(page.getByText('Tester', { exact: true })).toBeVisible();
    });

    // UI-37
    test('selects "Crear partida" first', async ({ page }) => {
        await expect(page.getByRole('menuitem', { name: 'Crear partida' })).toHaveClass(/is-selected/);
    });

    // UI-37
    test('moves the selection with the arrows', async ({ page }) => {
        await page.keyboard.press('ArrowDown');

        await expect(page.getByRole('menuitem', { name: 'Unirse a partida' })).toHaveClass(/is-selected/);
    });

    // UI-37
    test('selects the option under the pointer', async ({ page }) => {
        await page.getByRole('menuitem', { name: 'Ajustes' }).hover();

        await expect(page.getByRole('menuitem', { name: 'Ajustes' })).toHaveClass(/is-selected/);
    });

    // UI-18
    test('creates a party with Enter', async ({ page, backend }) => {
        await page.keyboard.press('Enter');

        await expect(page.getByRole('heading', { name: 'Partida de Tester' })).toBeVisible();
        expect(backend.lobbyRequests).toEqual(['POST /party']);
    });

    // UI-14
    test('opens the party list with a click on "Unirse a partida"', async ({ page }) => {
        await page.getByRole('menuitem', { name: 'Unirse a partida' }).click();

        await expect(page.getByRole('heading', { name: 'Partidas' })).toBeVisible();
    });

    // UI-33
    test('opens the settings screen with a click on "Ajustes"', async ({ page }) => {
        await page.getByRole('menuitem', { name: 'Ajustes' }).click();

        await expect(page.getByRole('dialog')).toBeVisible();
    });

    // UI-33
    test('does nothing with Escape', async ({ page }) => {
        await page.keyboard.press('Escape');

        await expect(page.getByRole('menuitem')).toHaveCount(3);
    });

    // UI-18, UI-32
    test('shows a failure of creating a party as a notice with "Aceptar"', async ({ page, backend }) => {
        backend.rejectNext('CREATE', 'exception.party.user_already_in_party');

        await page.keyboard.press('Enter');

        await expect(page.getByRole('alert')).toContainText('Ya estás en una party');
        await expect(page.getByRole('button', { name: 'Aceptar' })).toBeFocused();
    });

    // UI-32
    test('closes the notice with Enter and goes on in the main menu', async ({ page, backend }) => {
        backend.rejectNext('CREATE', 'exception.party.user_already_in_party');
        await page.keyboard.press('Enter');
        await expect(page.getByRole('alert')).toBeVisible();

        await page.keyboard.press('Enter');

        await expect(page.getByRole('alert')).toBeHidden();
        await expect(page.getByRole('menuitem')).toHaveCount(3);
    });
});

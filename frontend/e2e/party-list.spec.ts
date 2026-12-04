import type { PartyDto } from '@/api/dtos/PartyDto';
import { expect, test } from '@/support/test';

function createListedParty(code: string, ownerName: string, userCount: number, maxUsers: number): PartyDto {
    return {
        code,
        name: ownerName,
        gameMode: 'CLASSIC',
        userCount,
        maxUsers,
        owner: { id: `owner-${code}`, username: ownerName, ai: false },
        users: [],
        locked: false,
        aiAvailable: false
    };
}

const LISTED_PARTIES = [createListedParty('p-1', 'Ana', 2, 4), createListedParty('p-2', 'Lucía', 4, 4)];

// UI-14, VIEW-70
test.describe('party list', () => {
    test.beforeEach(async ({ page, backend }) => {
        backend.setParties(LISTED_PARTIES);
        await page.goto('/');
        await page.getByRole('menuitem', { name: 'Unirse a partida' }).click();
        await expect(page.getByRole('heading', { name: 'Partidas' })).toBeVisible();
    });

    test('loads the parties when it opens', async ({ page, backend }) => {
        await expect(page.getByText('Partida de Ana')).toBeVisible();
        expect(backend.lobbyRequests).toEqual(['GET /party/list']);
    });

    test('shows the members out of the capacity', async ({ page }) => {
        await expect(page.getByText('2 / 4')).toBeVisible();
    });

    // PARTY-5
    test('disables the button of a full party', async ({ page }) => {
        await expect(page.getByRole('button', { name: 'Unirse Partida de Lucía' })).toBeDisabled();
        await expect(page.getByRole('button', { name: 'Unirse Partida de Ana' })).toBeEnabled();
    });

    test('loads the list again with "Actualizar"', async ({ page, backend }) => {
        await page.getByRole('button', { name: 'Actualizar' }).click();

        await expect.poll(() => backend.lobbyRequests).toEqual(['GET /party/list', 'GET /party/list']);
    });

    test('goes back to the main menu with "Volver"', async ({ page }) => {
        await page.getByRole('button', { name: 'Volver' }).click();

        await expect(page.getByRole('menuitem')).toHaveCount(3);
    });

    test('joins a party from the list and goes to its screen', async ({ page }) => {
        await page.getByRole('button', { name: 'Unirse Partida de Ana' }).click();

        await expect(page.getByRole('heading', { name: 'Partida de Ana' })).toBeVisible();
    });

    // UI-14
    test('shows a rejected join below the list and loads it again', async ({ page, backend }) => {
        backend.rejectNext('JOIN', 'exception.party.is_full');

        await page.getByRole('button', { name: 'Unirse Partida de Ana' }).click();

        await expect(page.getByRole('alert')).toHaveText('La party está llena');
        expect(backend.lobbyRequests).toEqual(['GET /party/list', expect.stringContaining('/join'), 'GET /party/list']);
    });

    // UI-18
    test('joins with the code of a party', async ({ page, backend }) => {
        await page.getByRole('textbox', { name: 'Unirse con código' }).fill('p-1');

        await page.getByRole('button', { name: 'Unirse', exact: true }).click();

        await expect(page.getByRole('heading', { name: 'Partida de Ana' })).toBeVisible();
        expect(backend.lobbyRequests.at(-1)).toContain('/join');
    });

    // UI-18
    test('disables joining with a code while the field is empty', async ({ page }) => {
        await expect(page.getByRole('button', { name: 'Unirse', exact: true })).toBeDisabled();
    });

    // UI-18
    test('shows a failure of joining with a code below the field', async ({ page, backend }) => {
        backend.rejectNext('JOIN', 'exception.party.not_found');
        await page.getByRole('textbox', { name: 'Unirse con código' }).fill('nada');

        await page.getByRole('button', { name: 'Unirse', exact: true }).click();

        await expect(page.getByRole('alert')).toHaveText('No existe ninguna party con ese código');
    });
});

// UI-14
test.describe('party list with no parties', () => {
    test('says there are none', async ({ page }) => {
        await page.goto('/');
        await page.getByRole('menuitem', { name: 'Unirse a partida' }).click();

        await expect(page.getByText('No hay partidas abiertas.')).toBeVisible();
    });
});

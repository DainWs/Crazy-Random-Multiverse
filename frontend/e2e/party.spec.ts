import type { Page } from '@playwright/test';
import type { PartyDto } from '@/api/dtos/PartyDto';
import type BackendDouble from '@/support/BackendDouble';
import { LOCAL_USER } from '@/support/preparedGame';
import { expect, test } from '@/support/test';

const LUCIA = { id: 'user-2', username: 'Lucía', ai: false };
const MARCOS = { id: 'user-3', username: 'Marcos', ai: false };

function createParty(overrides: Partial<PartyDto> = {}): PartyDto {
    return {
        code: 'party-own',
        name: LOCAL_USER.username,
        gameMode: 'CLASSIC',
        userCount: 3,
        maxUsers: 4,
        owner: LOCAL_USER,
        users: [LOCAL_USER, LUCIA, MARCOS],
        locked: false,
        aiAvailable: false,
        ...overrides
    };
}

/** Creates a party from the main menu, and then the server sends how it is. */
async function enterParty(page: Page, backend: BackendDouble, party: PartyDto) {
    await page.goto('/');
    await expect(page.getByRole('menuitem')).toHaveCount(3);
    await page.keyboard.press('Enter');
    await expect(page.getByRole('heading', { name: 'Partida de Tester' })).toBeVisible();

    backend.emitUpdatedParty(party);
}

// UI-19, VIEW-71
test.describe('party screen of the owner', () => {
    test.beforeEach(async ({ page, backend }) => {
        await enterParty(page, backend, createParty());
        await expect(page.getByRole('listitem')).toHaveCount(3);
    });

    test('shows the name and the members out of the capacity', async ({ page }) => {
        await expect(page.getByRole('heading', { name: 'Partida de Tester' })).toBeVisible();
        await expect(page.getByText('3 / 4 jugadores')).toBeVisible();
    });

    test('shows the code of the party', async ({ page }) => {
        await expect(page.getByLabel('Código', { exact: true })).toHaveText('party-own');
    });

    test('marks the owner and lists the members in order', async ({ page }) => {
        await expect(page.getByRole('listitem')).toHaveText([/Tester\s*★ Anfitrión/, /Lucía\s*Expulsar/, /Marcos\s*Expulsar/]);
    });

    test('puts the owner first when they joined after another member', async ({ page, backend }) => {
        backend.emitUpdatedParty(createParty({ users: [LUCIA, LOCAL_USER, MARCOS] }));

        await expect(page.getByRole('listitem').first()).toContainText('Tester');
    });

    // UI-15
    test('asks before leaving, with the focus on "No"', async ({ page }) => {
        await page.getByRole('button', { name: 'Salir de la party' }).click();

        await expect(page.getByRole('alertdialog')).toContainText('¿Seguro que quieres salir de la partida?');
        await expect(page.getByRole('button', { name: 'No', exact: true })).toBeFocused();
    });

    // UI-32
    test('stays in the party when the dialog is declined with Escape', async ({ page, backend }) => {
        await page.getByRole('button', { name: 'Salir de la party' }).click();

        await page.keyboard.press('Escape');

        await expect(page.getByRole('alertdialog')).toBeHidden();
        expect(backend.leaveCalls).toBe(0);
    });

    // UI-32
    test('moves the focus between its buttons with the arrows and Tab', async ({ page }) => {
        await page.getByRole('button', { name: 'Salir de la party' }).click();

        await page.keyboard.press('ArrowLeft');
        await expect(page.getByRole('button', { name: 'Sí', exact: true })).toBeFocused();
        await page.keyboard.press('Tab');

        await expect(page.getByRole('button', { name: 'No', exact: true })).toBeFocused();
    });

    // PARTY-6
    test('leaves the party and goes to the main menu with "Sí"', async ({ page, backend }) => {
        await page.getByRole('button', { name: 'Salir de la party' }).click();
        await page.keyboard.press('ArrowLeft');

        await page.keyboard.press('Enter');

        await expect(page.getByRole('menuitem')).toHaveCount(3);
        expect(backend.leaveCalls).toBe(1);
    });

    // UI-16
    test('shows a rejected leave below the button', async ({ page, backend }) => {
        backend.rejectNext('LEAVE', 'exception.party.user_not_in_party');
        await page.getByRole('button', { name: 'Salir de la party' }).click();

        await page.getByRole('button', { name: 'Sí', exact: true }).click();

        await expect(page.getByRole('alert')).toHaveText('Ese jugador ya no está en la party');
    });

    // UI-15, PARTY-6
    test('kicks a member after confirming', async ({ page, backend }) => {
        await page.getByRole('listitem').filter({ hasText: 'Lucía' }).getByRole('button', { name: 'Expulsar' }).click();
        await expect(page.getByRole('alertdialog')).toContainText('¿Seguro que quieres expulsar a Lucía?');

        await page.getByRole('button', { name: 'Sí', exact: true }).click();

        await expect.poll(() => backend.lobbyRequests.at(-1)).toContain('/kick/');
    });

    // UI-23
    test('shows a rejected kick below the configuration', async ({ page, backend }) => {
        backend.rejectNext('KICK', 'exception.party.user_not_in_party');
        await page.getByRole('listitem').filter({ hasText: 'Lucía' }).getByRole('button', { name: 'Expulsar' }).click();

        await page.getByRole('button', { name: 'Sí', exact: true }).click();

        await expect(page.getByRole('alert')).toHaveText('Ese jugador ya no está en la party');
    });

    // PARTY-2
    test('asks the server for one place more', async ({ page, backend }) => {
        await page.getByRole('button', { name: 'Más plazas' }).click();

        await expect.poll(() => backend.lobbyRequests.at(-1)).toBe('PUT /party/cGFydHktb3du');
    });

    // UI-23
    test('shows a rejected capacity below the controls', async ({ page, backend }) => {
        backend.rejectNext('UPDATE_PARTY', 'exception.party.max_users_out_of_range');

        await page.getByRole('button', { name: 'Menos plazas' }).click();

        await expect(page.getByRole('alert')).toContainText('La capacidad debe estar entre 2 y 10');
    });

    // PARTY-2
    test('disables the stepper at the limits', async ({ page, backend }) => {
        backend.emitUpdatedParty(createParty({ maxUsers: 10 }));

        await expect(page.getByRole('button', { name: 'Más plazas' })).toBeDisabled();
    });

    // PARTY-9
    test('starts the game with "Empezar partida"', async ({ page, backend }) => {
        await page.getByRole('button', { name: 'Empezar partida' }).click();

        await expect.poll(() => backend.lobbyRequests.at(-1)).toContain('/start');
    });

    // UI-20
    test('shows a rejected start below the button', async ({ page, backend }) => {
        backend.rejectNext('START', 'exception.party.not_enough_players');

        await page.getByRole('button', { name: 'Empezar partida' }).click();

        await expect(page.getByRole('alert')).toHaveText('Hacen falta al menos 2 jugadores');
    });

    // UI-20
    test('disables the start with fewer than two members', async ({ page, backend }) => {
        backend.emitUpdatedParty(createParty({ users: [LOCAL_USER], userCount: 1 }));

        await expect(page.getByRole('button', { name: 'Empezar partida' })).toBeDisabled();
    });

    // UI-20
    test('enables the start with two members', async ({ page, backend }) => {
        backend.emitUpdatedParty(createParty({ users: [LOCAL_USER, LUCIA], userCount: 2 }));

        await expect(page.getByRole('button', { name: 'Empezar partida' })).toBeEnabled();
    });

    // UI-16
    test('disables kicking, the configuration and the start while locked, and not leaving', async ({ page, backend }) => {
        backend.emitUpdatedParty(createParty({ locked: true }));

        await expect(page.getByRole('button', { name: 'Expulsar' }).first()).toBeDisabled();
        await expect(page.getByRole('button', { name: 'Más plazas' })).toBeDisabled();
        await expect(page.getByRole('button', { name: 'Empezar partida' })).toBeDisabled();
        await expect(page.getByRole('button', { name: 'Salir de la party' })).toBeEnabled();
    });
});

// UI-23, VIEW-71, AI-2
test.describe('AIs on the party screen', () => {
    const AI_1 = { id: 'ai-1', username: 'IA 1', ai: true };
    const USER_NAMED_LIKE_AN_AI = { id: 'user-4', username: 'IA 2', ai: false };

    test.beforeEach(async ({ page, backend }) => {
        await enterParty(page, backend, createParty({ aiAvailable: true }));
        await expect(page.getByRole('listitem')).toHaveCount(3);
    });

    test('asks the server for an AI with "Añadir IA"', async ({ page, backend }) => {
        await page.getByRole('button', { name: 'Añadir IA' }).click();

        await expect.poll(() => backend.lobbyRequests.at(-1)).toBe('POST /party/cGFydHktb3du/ai');
    });

    test('shows a rejected add below the configuration', async ({ page, backend }) => {
        backend.rejectNext('ADD_AI', 'exception.party.ai_unavailable');

        await page.getByRole('button', { name: 'Añadir IA' }).click();

        await expect(page.getByRole('alert')).toHaveText('Este servidor no tiene IA');
    });

    test('hides "Añadir IA" when the server has no AIs', async ({ page, backend }) => {
        backend.emitUpdatedParty(createParty({ aiAvailable: false }));

        await expect(page.getByRole('button', { name: 'Añadir IA' })).toHaveCount(0);
    });

    test('disables "Añadir IA" while the party is full', async ({ page, backend }) => {
        backend.emitUpdatedParty(createParty({ aiAvailable: true, maxUsers: 3 }));

        await expect(page.getByRole('button', { name: 'Añadir IA' })).toBeDisabled();
    });

    // UI-16
    test('disables "Añadir IA" while the party is locked', async ({ page, backend }) => {
        backend.emitUpdatedParty(createParty({ aiAvailable: true, locked: true }));

        await expect(page.getByRole('button', { name: 'Añadir IA' })).toBeDisabled();
    });

    test('marks the row of an AI with the robot icon', async ({ page, backend }) => {
        backend.emitUpdatedParty(createParty({ aiAvailable: true, users: [LOCAL_USER, AI_1], userCount: 2 }));

        await expect(page.getByRole('listitem').filter({ hasText: 'IA 1' }).locator('.party__ai-icon')).toHaveCount(1);
    });

    test('does not mark a user named like an AI', async ({ page, backend }) => {
        backend.emitUpdatedParty(createParty({ aiAvailable: true, users: [LOCAL_USER, USER_NAMED_LIKE_AN_AI], userCount: 2 }));

        await expect(page.getByRole('listitem').filter({ hasText: 'IA 2' }).locator('.party__ai-icon')).toHaveCount(0);
    });

    // AI-4, UI-15
    test('kicks an AI after confirming', async ({ page, backend }) => {
        backend.emitUpdatedParty(createParty({ aiAvailable: true, users: [LOCAL_USER, AI_1], userCount: 2 }));
        await page.getByRole('listitem').filter({ hasText: 'IA 1' }).getByRole('button', { name: 'Expulsar' }).click();
        await expect(page.getByRole('alertdialog')).toContainText('¿Seguro que quieres expulsar a IA 1?');

        await page.getByRole('button', { name: 'Sí', exact: true }).click();

        await expect.poll(() => backend.lobbyRequests.at(-1)).toContain('/kick/');
    });
});

// UI-23, UI-20
test.describe('party screen of a member', () => {
    test.beforeEach(async ({ page, backend }) => {
        await enterParty(page, backend, createParty({ owner: LUCIA, name: LUCIA.username, users: [LUCIA, LOCAL_USER] }));
        await expect(page.getByRole('heading', { name: 'Partida de Lucía' })).toBeVisible();
    });

    test('shows no kick, no configuration and no start', async ({ page }) => {
        await expect(page.getByRole('button', { name: 'Expulsar' })).toHaveCount(0);
        await expect(page.getByText('Configuración')).toHaveCount(0);
        await expect(page.getByRole('button', { name: 'Empezar partida' })).toHaveCount(0);
    });

    test('shows no "Añadir IA" although the server has AIs', async ({ page, backend }) => {
        const partyWithAis = createParty({ owner: LUCIA, name: LUCIA.username, users: [LUCIA, LOCAL_USER], aiAvailable: true });

        backend.emitUpdatedParty(partyWithAis);

        await expect(page.getByRole('button', { name: 'Añadir IA' })).toHaveCount(0);
    });

    test('can leave', async ({ page }) => {
        await expect(page.getByRole('button', { name: 'Salir de la party' })).toBeEnabled();
    });
});

// PARTY-12, UI-32
test.describe('kicked from the party', () => {
    test.beforeEach(async ({ page, backend }) => {
        await enterParty(page, backend, createParty());
        await expect(page.getByRole('listitem')).toHaveCount(3);
        backend.emitUpdatedParty(createParty({ users: [LUCIA, MARCOS], owner: LUCIA }));
    });

    test('goes to the main menu with a notice', async ({ page }) => {
        await expect(page.getByRole('alert')).toContainText('Te han expulsado de la party');
        await expect(page.getByRole('menuitem')).toHaveCount(3);
    });

    test('puts the focus on "Aceptar"', async ({ page }) => {
        await expect(page.getByRole('button', { name: 'Aceptar' })).toBeFocused();
    });
});

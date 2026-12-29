import type { Page } from '@playwright/test';
import type { PartyDto } from '@/api/dtos/PartyDto';
import type BackendDouble from '@/support/BackendDouble';
import { LOCAL_USER } from '@/support/preparedGame';
import { expect, test } from '@/support/test';

const LUCIA = { id: 'user-2', username: 'Lucía', ai: false };
const MESA = { code: 'secret-mesa', name: 'Mesa', cardCount: 298 };
const VIERNES = { code: 'secret-viernes', name: 'Viernes', cardCount: 1 };
const DECK_FILE = { name: 'mesa.deck', mimeType: 'application/octet-stream', buffer: Buffer.from('deck') };

const deckOf = ({ name, cardCount }: typeof MESA) => {
    return { name, cardCount };
};

function createParty(overrides: Partial<PartyDto> = {}): PartyDto {
    return {
        code: 'party-own',
        name: LOCAL_USER.username,
        gameMode: 'CLASSIC',
        userCount: 2,
        maxUsers: 4,
        owner: LOCAL_USER,
        users: [LOCAL_USER, LUCIA],
        locked: false,
        aiAvailable: false,
        ...overrides
    };
}

async function enterParty(page: Page, backend: BackendDouble, party: PartyDto = createParty()) {
    await page.goto('/');
    await expect(page.getByRole('menuitem')).toHaveCount(3);
    await page.keyboard.press('Enter');
    await expect(page.getByRole('heading', { name: 'Partida de Tester' })).toBeVisible();

    backend.emitUpdatedParty(party);
    await expect(page.getByRole('listitem')).toHaveCount(party.users.length);
}

const selectorOf = (page: Page) => {
    return page.getByRole('combobox', { name: 'Mazo' });
};
const chosenTextOf = (page: Page) => {
    return selectorOf(page).locator('option:checked');
};
const pickFile = (page: Page) => {
    return page.locator('input[type=file]').setInputFiles(DECK_FILE);
};

/** Uploads a deck, and the server sends the party that plays with it. */
async function uploadDeck(page: Page, backend: BackendDouble, deck: typeof MESA) {
    backend.acceptDeck(deck);
    await pickFile(page);
    await expect(selectorOf(page).locator('option', { hasText: deck.name })).toHaveCount(1);
    backend.emitUpdatedParty(createParty({ deck: deckOf(deck) }));
    await expect(chosenTextOf(page)).toContainText(deck.name);
}

/** The browser drops files of the desktop on the page, which Playwright cannot do, so the events are made by hand.
 * Gives whether the browser would go on with the event, which opens the file. */
function dragFile(page: Page, type: 'dragover' | 'drop'): Promise<boolean> {
    return page.evaluate((eventType) => {
        const dataTransfer = new DataTransfer();
        dataTransfer.items.add(new File(['deck'], 'mesa.deck'));

        return window.dispatchEvent(new DragEvent(eventType, { dataTransfer, bubbles: true, cancelable: true }));
    }, type);
}

// UI-38, UPLOAD-4
test.describe('deck of the party for a member', () => {
    const joined = { owner: LUCIA, users: [LUCIA, LOCAL_USER] };

    test('reads the name and the cards of an uploaded deck', async ({ page, backend }) => {
        await enterParty(page, backend, createParty({ ...joined, deck: deckOf(MESA) }));

        await expect(page.getByText('2 / 4 jugadores · Mesa · 298 cartas')).toBeVisible();
    });

    test('reads "Mazo del juego" for the deck of the server', async ({ page, backend }) => {
        await enterParty(page, backend, createParty(joined));

        await expect(page.getByText('2 / 4 jugadores · Mazo del juego')).toBeVisible();
    });

    test('does nothing with a dropped file', async ({ page, backend }) => {
        await enterParty(page, backend, createParty(joined));

        await dragFile(page, 'dragover');
        await expect(page.getByText('Suelta el mazo para subirlo')).toHaveCount(0);
        await dragFile(page, 'drop');

        expect(backend.lobbyRequests.filter((request) => request.endsWith('/deck'))).toEqual([]);
    });
});

// UI-38
test.describe('deck selector of the owner', () => {
    test.beforeEach(async ({ page, backend }) => {
        await enterParty(page, backend);
    });

    test('offers the deck of the server and the upload', async ({ page }) => {
        await expect(selectorOf(page).locator('option')).toHaveText(['Mazo del juego', 'Subir un mazo…']);
    });

    test('has the deck of the party that the browser does not remember', async ({ page, backend }) => {
        backend.emitUpdatedParty(createParty({ deck: deckOf(MESA) }));

        await expect(chosenTextOf(page)).toHaveText('Mesa · 298 cartas');
    });

    test('opens the file picker with "Subir un mazo…"', async ({ page }) => {
        const picker = page.waitForEvent('filechooser');

        await selectorOf(page).selectOption('Subir un mazo…');

        await expect(picker).resolves.toBeDefined();
    });

    test('stays on the deck of the party while a file is chosen', async ({ page }) => {
        const picker = page.waitForEvent('filechooser');

        await selectorOf(page).selectOption('Subir un mazo…');
        await picker;

        await expect(chosenTextOf(page)).toHaveText('Mazo del juego');
    });

    // PARTY-3
    test('is disabled while the party is locked', async ({ page, backend }) => {
        backend.emitUpdatedParty(createParty({ locked: true }));

        await expect(selectorOf(page)).toBeDisabled();
    });

    // UPLOAD-2, UPLOAD-5
    test('goes back to a remembered deck with its code', async ({ page, backend }) => {
        await uploadDeck(page, backend, MESA);
        await uploadDeck(page, backend, VIERNES);

        await selectorOf(page).selectOption('Mesa · 298 cartas');

        await expect.poll(() => backend.chosenDecks).toEqual([{ deckCode: 'secret-mesa' }]);
    });

    // UPLOAD-2
    test('goes back to the deck of the server without a code', async ({ page, backend }) => {
        await uploadDeck(page, backend, MESA);

        await selectorOf(page).selectOption('Mazo del juego');

        await expect.poll(() => backend.chosenDecks).toEqual([{}]);
    });

    // UPLOAD-5
    test('remembers the uploaded decks after a reload, the last one first', async ({ page, backend }) => {
        await uploadDeck(page, backend, MESA);
        await uploadDeck(page, backend, VIERNES);

        await enterParty(page, backend);

        const options = ['Mazo del juego', 'Viernes · 1 carta', 'Mesa · 298 cartas', 'Subir un mazo…'];
        await expect(selectorOf(page).locator('option')).toHaveText(options);
    });

    // UPLOAD-7
    test.describe('deck that the server no longer has', () => {
        test.beforeEach(async ({ page, backend }) => {
            await uploadDeck(page, backend, MESA);
            backend.emitUpdatedParty(createParty());
            await expect(chosenTextOf(page)).toHaveText('Mazo del juego');
            backend.rejectNext('CHOOSE_DECK', 'exception.deck.not_found');
        });

        test('is forgotten when it is chosen', async ({ page }) => {
            await selectorOf(page).selectOption('Mesa · 298 cartas');

            await expect(selectorOf(page).locator('option')).toHaveText(['Mazo del juego', 'Subir un mazo…']);
        });

        test('says that it has to be uploaded again', async ({ page }) => {
            await selectorOf(page).selectOption('Mesa · 298 cartas');

            await expect(page.getByRole('alert')).toHaveText('El servidor ya no tiene ese mazo. Vuelve a subirlo');
        });
    });
});

// UI-38
test.describe('upload of a deck', () => {
    test.beforeEach(async ({ page, backend }) => {
        await enterParty(page, backend);
        backend.acceptDeck(MESA);
    });

    test('replaces the selector with the progress', async ({ page, backend }) => {
        backend.holdUploads();

        await pickFile(page);

        await expect(page.getByRole('progressbar', { name: 'Mazo' })).toBeVisible();
        await expect(selectorOf(page)).toHaveCount(0);
    });

    // UI-20
    test('disables the start', async ({ page, backend }) => {
        backend.holdUploads();

        await pickFile(page);

        await expect(page.getByRole('button', { name: 'Empezar partida' })).toBeDisabled();
    });

    test('goes back to the selector when it is cancelled', async ({ page, backend }) => {
        backend.holdUploads();
        await pickFile(page);

        await page.getByRole('button', { name: 'Cancelar' }).click();

        await expect(chosenTextOf(page)).toHaveText('Mazo del juego');
        await expect(page.getByRole('alert')).toHaveCount(0);
    });

    // UI-9
    test('goes on while the connection is lost', async ({ page, backend }) => {
        backend.holdUploads();
        await pickFile(page);
        await expect(page.getByRole('progressbar', { name: 'Mazo' })).toBeVisible();

        backend.dropSocket();
        await expect(page.getByText('Sin conexión. Reconectando...')).toBeVisible();
        await backend.releaseUploads();

        await expect.poll(() => page.evaluate(() => window.localStorage.getItem('crm.uploadedDecks'))).toContain('secret-mesa');
    });

    test('shows a rejection under the controls', async ({ page, backend }) => {
        backend.rejectNext('UPLOAD_DECK', 'exception.deck.too_large');

        await pickFile(page);

        await expect(page.getByRole('alert')).toHaveText('El mazo supera el tamaño máximo');
        await expect(chosenTextOf(page)).toHaveText('Mazo del juego');
    });

    // UI-23
    test('shows its rejection in place of the one of an earlier change', async ({ page, backend }) => {
        backend.rejectNext('UPDATE_PARTY', 'exception.party.max_users_out_of_range');
        await page.getByRole('button', { name: 'Más plazas' }).click();
        await expect(page.getByRole('alert')).toContainText('La capacidad debe estar entre 2 y 10');
        backend.rejectNext('UPLOAD_DECK', 'exception.deck.too_large');

        await pickFile(page);

        await expect(page.getByRole('alert')).toHaveText('El mazo supera el tamaño máximo');
    });

    test('starts with a file dropped on the screen, after the veil', async ({ page, backend }) => {
        await dragFile(page, 'dragover');
        await expect(page.getByText('Suelta el mazo para subirlo')).toBeVisible();

        await dragFile(page, 'drop');

        await expect(page.getByText('Suelta el mazo para subirlo')).toHaveCount(0);
        await expect.poll(() => backend.lobbyRequests.at(-1)).toContain('/deck');
    });

    test('does not start with a file dropped while a dialog is open', async ({ page, backend }) => {
        await page.getByRole('button', { name: 'Salir de la party' }).click();

        await dragFile(page, 'dragover');
        await expect(page.getByText('Suelta el mazo para subirlo')).toHaveCount(0);
        await dragFile(page, 'drop');

        expect(backend.lobbyRequests.filter((request) => request.endsWith('/deck'))).toEqual([]);
    });
});

// UI-38
test.describe('file dropped out of the party screen', () => {
    test('is not opened by the browser on the main menu', async ({ page }) => {
        await page.goto('/');
        await expect(page.getByRole('menuitem')).toHaveCount(3);

        const isOpened = await dragFile(page, 'drop');

        expect(isOpened).toBe(false);
    });

    // UI-9
    test('is not opened by the browser while the connection is lost', async ({ page, backend }) => {
        await enterParty(page, backend);
        backend.dropSocket();
        await expect(page.getByText('Sin conexión. Reconectando...')).toBeVisible();

        const isOpened = await dragFile(page, 'drop');

        expect(isOpened).toBe(false);
    });
});

// UI-38, CON-40
test.describe('problems of a rejected deck', () => {
    const PROBLEMS = [
        { reason: 'exception.deck.problem.unexpected_file' },
        { cardCode: '7', cardName: '<b>Momo</b>', reason: 'exception.deck.problem.missing_image' },
        { cardCode: '118', reason: 'exception.deck.problem.missing_field' }
    ];
    const dialogOf = (page: Page) => {
        return page.getByRole('alertdialog', { name: 'Este mazo no se puede usar' });
    };

    async function rejectDeck(page: Page, backend: BackendDouble, problems: object[], problemCount: number) {
        await enterParty(page, backend);
        backend.rejectNextDeck({ problems: problems as typeof PROBLEMS, problemCount });
        await pickFile(page);
        await expect(dialogOf(page)).toBeVisible();
    }

    // FORMAT-7
    test('lists the card and the reason of each problem, as they are written', async ({ page, backend }) => {
        await rejectDeck(page, backend, PROBLEMS, 3);

        await expect(dialogOf(page).getByRole('listitem')).toHaveText([
            'Tiene un archivo que no es del formato',
            '<b>Momo</b>Le falta la imagen o el borde',
            'Carta 118Le falta un campo obligatorio'
        ]);
    });

    test('says how many problems are not in the list', async ({ page, backend }) => {
        await rejectDeck(page, backend, PROBLEMS, 15);

        await expect(dialogOf(page).getByText('y 12 más')).toBeVisible();
    });

    test('puts the focus on "Aceptar"', async ({ page, backend }) => {
        await rejectDeck(page, backend, PROBLEMS, 3);

        await expect(page.getByRole('button', { name: 'Aceptar' })).toBeFocused();
    });

    test('closes with "Aceptar"', async ({ page, backend }) => {
        await rejectDeck(page, backend, PROBLEMS, 3);

        await page.getByRole('button', { name: 'Aceptar' }).press('Enter');

        await expect(dialogOf(page)).toHaveCount(0);
    });

    // UI-32
    test('closes with Escape', async ({ page, backend }) => {
        await rejectDeck(page, backend, PROBLEMS, 3);

        await page.keyboard.press('Escape');

        await expect(dialogOf(page)).toHaveCount(0);
    });

    test('scrolls the list with the keyboard when it has the focus', async ({ page, backend }) => {
        const many = Array.from({ length: 20 }, (_, index) => ({ ...PROBLEMS[1], cardCode: String(index) }));
        await rejectDeck(page, backend, many, 20);
        const list = dialogOf(page).getByRole('region');

        await page.keyboard.press('Tab');
        await expect(list).toBeFocused();
        await page.keyboard.press('PageDown');

        await expect.poll(() => list.evaluate((element) => element.scrollTop)).toBeGreaterThan(0);
    });
});

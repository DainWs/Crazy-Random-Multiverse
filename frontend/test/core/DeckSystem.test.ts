import { beforeEach, describe, expect, it, vi } from 'vitest';
import { nextTick, shallowRef } from 'vue';
import type { UploadOptions } from '@/api/models/FileUpload';
import type { UploadedDeck } from '@/domain/Deck';
import type { UserState } from '@/domain/User';
import { partyOwnerApi } from '@/api';
import * as apiExceptions from '@/api/models/ApiException';
import { UPLOADED_DECKS_STORAGE_KEY } from '@/core/Constants';

const { ApiException, InvalidDeckException } = apiExceptions;

const session = vi.hoisted(() => ({ userState: undefined as unknown as { value: string } }));

vi.mock('@/api', () => ({ partyOwnerApi: { uploadDeck: vi.fn(), chooseDeck: vi.fn() } }));
vi.mock('@/core/SessionSystem', () => ({
    default: {
        get userState() {
            return session.userState;
        }
    }
}));

/** The decks are read when the module loads, so each test gets a fresh one. The exceptions are not reset, to recognize them. */
async function loadDeckSystem() {
    const module = await import('@/core/DeckSystem');

    return module.default;
}

describe('DeckSystem', () => {
    const file = new File(['deck'], 'game.deck');
    const mesa: UploadedDeck = { code: 'code-mesa', name: 'Mesa', cardCount: 298 };
    const viernes: UploadedDeck = { code: 'code-viernes', name: 'Viernes', cardCount: 40 };
    let DeckSystem: Awaited<ReturnType<typeof loadDeckSystem>>;

    const readStored = () => {
        return JSON.parse(window.localStorage.getItem(UPLOADED_DECKS_STORAGE_KEY) ?? 'null');
    };
    const storeDecks = (value: unknown) => {
        window.localStorage.setItem(UPLOADED_DECKS_STORAGE_KEY, JSON.stringify(value));
    };

    /** The upload stays in progress until it is cancelled. */
    const holdUpload = () => {
        vi.mocked(partyOwnerApi.uploadDeck).mockImplementationOnce((_partyCode, _file, { signal }) => {
            return new Promise((_resolve, reject) => signal.addEventListener('abort', () => reject(signal.reason)));
        });
    };
    const lastOptions = (): UploadOptions => {
        return vi.mocked(partyOwnerApi.uploadDeck).mock.lastCall![2];
    };

    beforeEach(async () => {
        vi.clearAllMocks();
        vi.resetModules();
        window.localStorage.clear();
        session.userState = shallowRef<UserState>('IN_PARTY');
        vi.doMock('@/api/models/ApiException', () => apiExceptions);
        DeckSystem = await loadDeckSystem();
    });

    // UPLOAD-5
    describe('remembered decks', () => {
        it('has none in a browser that never uploaded one', () => {
            expect(DeckSystem.uploadedDecks.value).toEqual([]);
        });

        it('reads the ones the browser kept', async () => {
            storeDecks([mesa, viernes]);
            vi.resetModules();

            const reloaded = await loadDeckSystem();

            expect(reloaded.uploadedDecks.value).toEqual([mesa, viernes]);
        });

        it.each([
            { content: 'text that is not JSON', stored: 'not json' },
            { content: 'something that is not a list', stored: '{"code":"x"}' },
            { content: 'wrong decks', stored: '[null,{"code":1}]' }
        ])(
            'has none with $content in the storage',
            async ({ stored }) => {
                window.localStorage.setItem(UPLOADED_DECKS_STORAGE_KEY, stored);
                vi.resetModules();

                const reloaded = await loadDeckSystem();

                expect(reloaded.uploadedDecks.value).toEqual([]);
            }
        );

        it('keeps an uploaded deck in the browser', async () => {
            vi.mocked(partyOwnerApi.uploadDeck).mockResolvedValueOnce(mesa);

            await DeckSystem.uploadDeck('party-1', file);

            expect(readStored()).toEqual([mesa]);
        });

        // UI-38
        it('puts the last uploaded one first', async () => {
            vi.mocked(partyOwnerApi.uploadDeck).mockResolvedValueOnce(mesa).mockResolvedValueOnce(viernes);

            await DeckSystem.uploadDeck('party-1', file);
            await DeckSystem.uploadDeck('party-1', file);

            expect(DeckSystem.uploadedDecks.value).toEqual([viernes, mesa]);
        });

        it('replaces the one with the same name', async () => {
            const corrected = { ...mesa, code: 'code-corrected', cardCount: 300 };
            vi.mocked(partyOwnerApi.uploadDeck).mockResolvedValueOnce(mesa).mockResolvedValueOnce(corrected);

            await DeckSystem.uploadDeck('party-1', file);
            await DeckSystem.uploadDeck('party-1', file);

            expect(DeckSystem.uploadedDecks.value).toEqual([corrected]);
        });
    });

    // UI-38
    describe('upload in progress', () => {
        it('starts with nothing sent', () => {
            holdUpload();

            void DeckSystem.uploadDeck('party-1', file);

            expect(DeckSystem.upload.value).toEqual({ phase: 'SENDING', percentage: 0 });
        });

        it('says the whole percentage already sent', () => {
            holdUpload();
            void DeckSystem.uploadDeck('party-1', file);

            lastOptions().onProgress(0.379);

            expect(DeckSystem.upload.value).toEqual({ phase: 'SENDING', percentage: 37 });
        });

        it('waits for the server once everything is sent', () => {
            holdUpload();
            void DeckSystem.uploadDeck('party-1', file);

            lastOptions().onProgress(1);

            expect(DeckSystem.upload.value).toEqual({ phase: 'CHECKING' });
        });

        it('ends when the server accepts the deck', async () => {
            vi.mocked(partyOwnerApi.uploadDeck).mockResolvedValueOnce(mesa);

            await DeckSystem.uploadDeck('party-1', file);

            expect(DeckSystem.upload.value).toBeUndefined();
        });

        it('ends without a failure when it is cancelled', async () => {
            holdUpload();
            const uploading = DeckSystem.uploadDeck('party-1', file);

            DeckSystem.cancelUpload();
            await uploading;

            expect([DeckSystem.upload.value, DeckSystem.uploadErrorKey.value]).toEqual([undefined, undefined]);
        });

        it('keeps the next upload when a cancelled one ends later', async () => {
            holdUpload();
            const cancelled = DeckSystem.uploadDeck('party-1', file);
            DeckSystem.cancelUpload();
            holdUpload();
            void DeckSystem.uploadDeck('party-1', file);

            await cancelled;

            expect(DeckSystem.upload.value).toEqual({ phase: 'SENDING', percentage: 0 });
        });

        it('is cancelled when the user leaves the party', async () => {
            holdUpload();
            void DeckSystem.uploadDeck('party-1', file);

            session.userState.value = 'IDLE';
            await nextTick();

            expect(lastOptions().signal.aborted).toBe(true);
        });
    });

    // UI-38
    describe('failed upload', () => {
        const problems = [{ reason: 'exception.deck.problem.unreadable' }];
            const invalid = new InvalidDeckException({ problems, problemCount: 1 });

        it('says the key of a rejection', async () => {
            vi.mocked(partyOwnerApi.uploadDeck).mockRejectedValueOnce(new ApiException('exception.deck.too_large'));

            await DeckSystem.uploadDeck('party-1', file);

            expect(DeckSystem.uploadErrorKey.value).toBe('exception.deck.too_large');
        });

        // CON-40
        it('gives the problems of the file instead of a key', async () => {
            vi.mocked(partyOwnerApi.uploadDeck).mockRejectedValueOnce(invalid);

            await DeckSystem.uploadDeck('party-1', file);

            expect([DeckSystem.rejection.value, DeckSystem.uploadErrorKey.value]).toEqual([invalid.rejection, undefined]);
        });

        it('forgets the failure when another upload starts', async () => {
            vi.mocked(partyOwnerApi.uploadDeck).mockRejectedValueOnce(new ApiException('exception.deck.too_large'));
            await DeckSystem.uploadDeck('party-1', file);
            holdUpload();

            void DeckSystem.uploadDeck('party-1', file);

            expect(DeckSystem.uploadErrorKey.value).toBeUndefined();
        });

        it('forgets the failure when the user leaves the party', async () => {
            vi.mocked(partyOwnerApi.uploadDeck).mockRejectedValueOnce(invalid);
            await DeckSystem.uploadDeck('party-1', file);

            session.userState.value = 'IDLE';
            await nextTick();

            expect(DeckSystem.rejection.value).toBeUndefined();
        });
    });

    describe('chooseDeck', () => {
        beforeEach(async () => {
            vi.mocked(partyOwnerApi.uploadDeck).mockResolvedValueOnce(mesa).mockResolvedValueOnce(viernes);
            await DeckSystem.uploadDeck('party-1', file);
            await DeckSystem.uploadDeck('party-1', file);
        });

        // UPLOAD-2
        it('asks for the deck with its code', async () => {
            await DeckSystem.chooseDeck('party-1', mesa);

            expect(partyOwnerApi.chooseDeck).toHaveBeenCalledWith('party-1', 'code-mesa');
        });

        // UPLOAD-7
        it('forgets a deck that the server no longer has', async () => {
            vi.mocked(partyOwnerApi.chooseDeck).mockRejectedValueOnce(new ApiException('exception.deck.not_found'));

            await DeckSystem.chooseDeck('party-1', mesa);

            expect([DeckSystem.uploadedDecks.value, readStored()]).toEqual([[viernes], [viernes]]);
        });

        it('keeps the deck after any other rejection', async () => {
            vi.mocked(partyOwnerApi.chooseDeck).mockRejectedValueOnce(new ApiException('exception.party.locked'));

            await DeckSystem.chooseDeck('party-1', mesa);

            expect(DeckSystem.uploadedDecks.value).toEqual([viernes, mesa]);
        });

        it('returns the key of a rejection', async () => {
            vi.mocked(partyOwnerApi.chooseDeck).mockRejectedValueOnce(new ApiException('exception.party.locked'));

            const errorKey = await DeckSystem.chooseDeck('party-1', mesa);

            expect(errorKey).toBe('exception.party.locked');
        });
    });
});

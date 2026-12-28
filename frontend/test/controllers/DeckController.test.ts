import { beforeEach, describe, expect, it, vi } from 'vitest';
import type { PartyDeck, UploadedDeck } from '@/domain/Deck';
import Party from '@/domain/Party';
import User from '@/domain/User';
import deckController from '@/controllers/DeckController';
import DeckSystem from '@/core/DeckSystem';

const deckState = vi.hoisted(() => ({ uploadedDecks: { value: [] as unknown[] }, upload: { value: undefined as unknown } }));

vi.mock('@/core/DeckSystem', () => ({ default: { ...deckState, chooseDeck: vi.fn(), uploadDeck: vi.fn() } }));

describe('DeckController', () => {
    const owner = new User('usr-1', 'One');
    const mesa: UploadedDeck = { code: 'code-mesa', name: 'Mesa', cardCount: 298 };
    const viernes: UploadedDeck = { code: 'code-viernes', name: 'Viernes', cardCount: 1 };

    const createParty = (overrides: Partial<Party> = {}) => {
        return Object.assign(new Party('party-1'), { owner, ...overrides });
    };
    const createPartyWith = (deck?: PartyDeck) => {
        return createParty({ deck });
    };

    beforeEach(() => {
        vi.clearAllMocks();
        deckState.uploadedDecks.value = [viernes, mesa];
        deckState.upload.value = undefined;
    });

    // UI-38
    describe('describeDeck', () => {
        it('says the name and the cards of an uploaded deck', () => {
            expect(deckController.describeDeck(mesa)).toBe('Mesa · 298 cartas');
        });

        it('says one card in singular', () => {
            expect(deckController.describeDeck(viernes)).toBe('Viernes · 1 carta');
        });

        it('names the deck of the server', () => {
            expect(deckController.describeDeck()).toBe('Mazo del juego');
        });
    });

    // UI-38
    describe('getOptions', () => {
        const textsOf = (party: Party) => {
            return deckController.getOptions(party).map(({ text }) => text);
        };

        it('lists the deck of the server, the remembered ones and the upload', () => {
            const texts = textsOf(createPartyWith());

            expect(texts).toEqual(['Mazo del juego', 'Viernes · 1 carta', 'Mesa · 298 cartas', 'Subir un mazo…']);
        });

        it('adds the deck of the party after the one of the server when the browser does not remember it', () => {
            const texts = textsOf(createPartyWith({ name: 'De otro', cardCount: 50 }));

            expect(texts.slice(0, 3)).toEqual(['Mazo del juego', 'De otro · 50 cartas', 'Viernes · 1 carta']);
        });
    });

    // UI-38
    describe('getChosenKey', () => {
        const chosenTextOf = (party: Party) => {
            const chosenKey = deckController.getChosenKey(party);

            return deckController.getOptions(party).find(({ key }) => key === chosenKey)?.text;
        };

        it('is the deck of the server for a party without a deck', () => {
            expect(chosenTextOf(createPartyWith())).toBe('Mazo del juego');
        });

        it('is the remembered deck with the name and the cards of the one of the party', () => {
            expect(deckController.getChosenKey(createPartyWith({ name: 'Mesa', cardCount: 298 }))).toBe('code-mesa');
        });

        it('is not a remembered deck with the same name and other cards', () => {
            expect(chosenTextOf(createPartyWith({ name: 'Mesa', cardCount: 12 }))).toBe('Mesa · 12 cartas');
        });
    });

    // UPLOAD-2
    describe('chooseDeck', () => {
        it('chooses the remembered deck of the option', async () => {
            await deckController.chooseDeck(createPartyWith(), 'code-mesa');

            expect(DeckSystem.chooseDeck).toHaveBeenCalledWith('party-1', mesa);
        });

        it('chooses the deck of the server with its option', async () => {
            const [serverOption] = deckController.getOptions(createPartyWith());

            await deckController.chooseDeck(createPartyWith(mesa), serverOption.key);

            expect(DeckSystem.chooseDeck).toHaveBeenCalledWith('party-1', undefined);
        });
    });

    // UI-38
    describe('canUploadDeck', () => {
        it('allows the owner of a party that is not locked', () => {
            expect(deckController.canUploadDeck(createParty(), owner)).toBe(true);
        });

        it('does not allow another member', () => {
            expect(deckController.canUploadDeck(createParty(), new User('usr-2', 'Two'))).toBe(false);
        });

        it('does not allow it in a locked party', () => {
            expect(deckController.canUploadDeck(createParty({ isLocked: true }), owner)).toBe(false);
        });

        it('does not allow it while another deck is uploaded', () => {
            deckState.upload.value = { phase: 'CHECKING' };

            expect(deckController.canUploadDeck(createParty(), owner)).toBe(false);
        });
    });

    // UI-38, CON-40
    describe('problems of a rejected deck', () => {
        const reason = 'exception.deck.problem.missing_image';
        const rowOf = (problem: object) => {
            return deckController.getProblemRows({ problems: [{ reason, ...problem }], problemCount: 1 })[0];
        };

        it('has the name of the card and the text of the reason', () => {
            expect(rowOf({ cardCode: '7', cardName: 'Momo' })).toEqual({ card: 'Momo', reason: 'Le falta la imagen o el borde' });
        });

        it('names a card without a valid name by its code', () => {
            expect(rowOf({ cardCode: '7' }).card).toBe('Carta 7');
        });

        it('has no card for a problem of the whole file', () => {
            expect(rowOf({}).card).toBeUndefined();
        });

        // FORMAT-7
        it('does not translate the name of a card', () => {
            expect(rowOf({ cardName: 'ui.party.deck' }).card).toBe('ui.party.deck');
        });

        it('counts the problems that did not arrive', () => {
            expect(deckController.countHiddenProblems({ problems: [{ reason }], problemCount: 13 })).toBe(12);
        });
    });
});

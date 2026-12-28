import type { DeckProblem, DeckRejection, PartyDeck } from '@/domain/Deck';
import type Party from '@/domain/Party';
import type User from '@/domain/User';
import { isSameDeck } from '@/domain/Deck';
import DeckSystem from '@/core/DeckSystem';
import { getText } from '@/core/Texts';
import partyController from '@/controllers/PartyController';

/** The keys of the options that are not a deck remembered by the browser. The key of a remembered one is its code (UI-38). */
const SERVER_DECK_KEY = 'SERVER_DECK';
const PARTY_DECK_KEY = 'PARTY_DECK';
const UPLOAD_KEY = 'UPLOAD';

type DeckOption = { key: string; text: string };

/** One row of the dialog with the problems of a deck. Without a card, the problem is of the whole file. */
type ProblemRow = { card?: string; reason: string };

/** The name of the deck of a party and its cards, or the one of the server (UI-38). */
const describeDeck = (deck?: PartyDeck): string => {
    if (!deck) {
        return getText('ui.party.deck.server');
    }

    const cardsKey = deck.cardCount === 1 ? 'ui.party.deck.card' : 'ui.party.deck.cards';

    return `${deck.name} · ${deck.cardCount} ${getText(cardsKey)}`;
};

/** The deck of the server, the one of the party if it is not remembered, the remembered ones and the upload (UI-38). */
const getOptions = (party: Party): DeckOption[] => {
    const serverDeck = { key: SERVER_DECK_KEY, text: describeDeck() };
    const partyDeck = { key: PARTY_DECK_KEY, text: describeDeck(party.deck) };
    const remembered = DeckSystem.uploadedDecks.value.map((deck) => ({ key: deck.code, text: describeDeck(deck) }));
    const upload = { key: UPLOAD_KEY, text: getText('ui.party.deck.upload') };
    const isUnknown = getChosenKey(party) === PARTY_DECK_KEY;

    return [serverDeck, ...(isUnknown ? [partyDeck] : []), ...remembered, upload];
};

/** The option of the deck that the party plays with. */
const getChosenKey = ({ deck }: Party): string => {
    if (!deck) {
        return SERVER_DECK_KEY;
    }

    const remembered = DeckSystem.uploadedDecks.value.find((candidate) => isSameDeck(candidate, deck));

    return remembered?.code ?? PARTY_DECK_KEY;
};

/** Plays with a remembered deck or with the one of the server. Returns the key of a rejection (UPLOAD-2). */
const chooseDeck = (party: Party, optionKey: string): Promise<string | undefined> => {
    const deck = DeckSystem.uploadedDecks.value.find(({ code }) => code === optionKey);

    return DeckSystem.chooseDeck(party.code, deck);
};

const isUploadOption = (optionKey: string): boolean => {
    return optionKey === UPLOAD_KEY;
};

const canUploadDeck = (party: Party, user: User): boolean => {
    return partyController.isOwner(party, user) && !party.isLocked && !DeckSystem.upload.value;
};

const uploadDeck = (party: Party, file: File): Promise<void> => {
    return DeckSystem.uploadDeck(party.code, file);
};

/** The texts of the card come from its deck, so they are not translated (FORMAT-7). */
const getProblemRows = ({ problems }: DeckRejection): ProblemRow[] => {
    return problems.map((problem) => ({ card: nameCard(problem), reason: getText(problem.reason) }));
};

function nameCard({ cardCode, cardName }: DeckProblem): string | undefined {
    const numbered = cardCode === undefined ? undefined : `${getText('ui.party.deck.problem_card')} ${cardCode}`;

    return cardName ?? numbered;
}

/** How many problems did not arrive (CON-40). */
const countHiddenProblems = ({ problems, problemCount }: DeckRejection): number => {
    return problemCount - problems.length;
};

const deckController = {
    describeDeck,
    getOptions,
    getChosenKey,
    chooseDeck,
    isUploadOption,
    canUploadDeck,
    uploadDeck,
    getProblemRows,
    countHiddenProblems
};

export type { DeckOption, ProblemRow };
export default deckController;

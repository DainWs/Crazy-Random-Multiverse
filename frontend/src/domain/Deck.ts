type DeckCode = string;

/** The uploaded deck of a party, as every member sees it (UPLOAD-4). */
interface PartyDeck {
    name: string;
    /** The cards that can be dealt (UPLOAD-9). */
    cardCount: number;
}

/** A deck uploaded from this browser. Whoever has its code can use it, so the code is never shown nor logged (UPLOAD-5). */
interface UploadedDeck extends PartyDeck {
    code: DeckCode;
}

/** One thing that is wrong in a rejected deck. Without a card, it is of the whole file (CON-40). */
interface DeckProblem {
    cardCode?: string;
    cardName?: string;
    /** The key of its text. */
    reason: string;
}

/** Why a deck was rejected: the first problems, and how many there are in all (CON-40). */
interface DeckRejection {
    problems: DeckProblem[];
    problemCount: number;
}

/** The deck of a party has no code, so it is known by the rest (UI-38). */
const isSameDeck = (deck: PartyDeck, other: PartyDeck): boolean => {
    return deck.name === other.name && deck.cardCount === other.cardCount;
};

export type { DeckCode, DeckProblem, DeckRejection, PartyDeck, UploadedDeck };
export { isSameDeck };

import type { ExceptionCodeDto } from '@/api/dtos/ExceptionDto';
import type { DeckProblem, DeckRejection, PartyDeck, UploadedDeck } from '@/domain/Deck';

interface PartyDeckDto {
    name: string;
    cardCount: number;
}

interface UploadedDeckDto extends PartyDeckDto {
    code: string;
}

/** Without `deckCode`, the party plays with the deck of the server (UPLOAD-2). */
interface ChooseDeckRequest {
    deckCode?: string;
}

/** The server sends null in the fields without a value. */
interface DeckProblemDto {
    cardCode?: string | null;
    cardName?: string | null;
    reason: string;
}

/** The body of `exception.deck.invalid` (CON-40). */
interface InvalidDeckDto extends ExceptionCodeDto {
    problems: DeckProblemDto[];
    problemCount: number;
}

const toPartyDeck = (dto: PartyDeckDto): PartyDeck => {
    return { name: dto.name, cardCount: dto.cardCount };
};

const toUploadedDeck = (dto: UploadedDeckDto): UploadedDeck => {
    return { code: dto.code, name: dto.name, cardCount: dto.cardCount };
};

const toDeckRejection = (dto: InvalidDeckDto): DeckRejection => {
    return { problems: dto.problems.map(toDeckProblem), problemCount: dto.problemCount };
};

function toDeckProblem(dto: DeckProblemDto): DeckProblem {
    return { cardCode: dto.cardCode ?? undefined, cardName: dto.cardName ?? undefined, reason: dto.reason };
}

export type { ChooseDeckRequest, InvalidDeckDto, PartyDeckDto, UploadedDeckDto };
export { toDeckRejection, toPartyDeck, toUploadedDeck };

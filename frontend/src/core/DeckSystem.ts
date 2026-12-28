import type { PartyCode } from '@/domain/Party';
import type { DeckRejection, UploadedDeck } from '@/domain/Deck';
import { computed, shallowRef, watch } from 'vue';
import { partyOwnerApi } from '@/api';
import { EXCEPTION_KEYS, InvalidDeckException, attemptRequest, toExceptionKey } from '@/api/models/ApiException';
import { UPLOADED_DECKS_STORAGE_KEY } from '@/core/Constants';
import SessionSystem from '@/core/SessionSystem';

/** The file is being sent, with the percentage already sent and no decimals, or it was sent and the server checks it (UI-38). */
type DeckUpload = { phase: 'SENDING'; percentage: number } | { phase: 'CHECKING' };

/** Reads what was kept. A browser without storage, or with something else in it, remembers no deck (UPLOAD-5). */
function loadDecks(): UploadedDeck[] {
    try {
        const stored: unknown = JSON.parse(window.localStorage.getItem(UPLOADED_DECKS_STORAGE_KEY) ?? '[]');

        return Array.isArray(stored) ? stored.filter(isUploadedDeck) : [];
    } catch {
        return [];
    }
}

function isUploadedDeck(value: unknown): value is UploadedDeck {
    const deck = value as Partial<UploadedDeck> | null;

    return typeof deck?.code === 'string' && typeof deck.name === 'string' && typeof deck.cardCount === 'number';
}

const currentDecks = shallowRef<readonly UploadedDeck[]>(loadDecks());
const currentUpload = shallowRef<DeckUpload | undefined>();
const currentErrorKey = shallowRef<string | undefined>();
const currentRejection = shallowRef<DeckRejection | undefined>();

/** Read-only views for Vue components; computed does not wrap the value in a proxy. */
const uploadedDecks = computed(() => currentDecks.value);
const upload = computed(() => currentUpload.value);
/** Why the last upload failed, except for the problems of its file. */
const uploadErrorKey = computed(() => currentErrorKey.value);
/** The problems of the file of the last upload, until they are dismissed. */
const rejection = computed(() => currentRejection.value);

let cancellation: AbortController | undefined;

/** Uploads the deck, which the party plays with from then on, and remembers it (UPLOAD-1, UPLOAD-5). Its result is in the state
 * and not in what it returns, because the party screen can go away and come back while the file is sent (UI-38). */
const uploadDeck = async (partyCode: PartyCode, file: File): Promise<void> => {
    const ownCancellation = new AbortController();
    const { signal } = ownCancellation;
    cancellation = ownCancellation;
    dismissFailure();
    currentUpload.value = { phase: 'SENDING', percentage: 0 };

    try {
        remember(await partyOwnerApi.uploadDeck(partyCode, file, { onProgress: showProgress, signal }));
    } catch (error) {
        showFailure(error, signal);
    } finally {
        finish(ownCancellation);
    }
};

function showProgress(sentShare: number) {
    const everythingSent = 1;
    const percentage = Math.floor(sentShare * 100);
    currentUpload.value = sentShare < everythingSent ? { phase: 'SENDING', percentage } : { phase: 'CHECKING' };
}

/** One deck for each name, the last uploaded first (UPLOAD-5, UI-38). */
function remember(deck: UploadedDeck) {
    const others = currentDecks.value.filter(({ name }) => name !== deck.name);
    saveDecks([deck, ...others]);
}

function showFailure(error: unknown, { aborted }: AbortSignal) {
    if (aborted) {
        return;
    }

    if (error instanceof InvalidDeckException) {
        currentRejection.value = error.rejection;
    } else {
        currentErrorKey.value = toExceptionKey(error);
    }
}

function finish(ended: AbortController) {
    if (cancellation === ended) {
        cancellation = undefined;
        currentUpload.value = undefined;
    }
}

function saveDecks(decks: readonly UploadedDeck[]) {
    currentDecks.value = decks;
    try {
        window.localStorage.setItem(UPLOADED_DECKS_STORAGE_KEY, JSON.stringify(decks));
    } catch {
        // They are still remembered until the page is closed
    }
}

const cancelUpload = () => {
    cancellation?.abort();
    cancellation = undefined;
    currentUpload.value = undefined;
};

const dismissFailure = () => {
    currentErrorKey.value = undefined;
    currentRejection.value = undefined;
};

/** The party plays with the deck, or with the one of the server without one (UPLOAD-2). Returns the key of a rejection.
 * A deck that the server no longer has is forgotten (UPLOAD-7). */
const chooseDeck = async (partyCode: PartyCode, deck?: UploadedDeck): Promise<string | undefined> => {
    const errorKey = await attemptRequest(() => partyOwnerApi.chooseDeck(partyCode, deck?.code));
    if (errorKey === EXCEPTION_KEYS.DECK_NOT_FOUND) {
        const available = currentDecks.value.filter(({ code }) => code !== deck?.code);
        saveDecks(available);
    }

    return errorKey;
};

/** The state of the user does not change while the connection is lost, so an upload goes on then, and it is cancelled when they
 * leave the party screen for another reason (UI-38). */
watch(SessionSystem.userState, (userState) => {
    if (userState !== 'IN_PARTY') {
        cancelUpload();
        dismissFailure();
    }
});

/** The decks uploaded from this browser and the upload in progress (UPLOAD-1, UPLOAD-5). It is not game state. */
const DeckSystem = {
    uploadedDecks,
    upload,
    uploadErrorKey,
    rejection,
    uploadDeck,
    cancelUpload,
    dismissFailure,
    chooseDeck
};

export type { DeckUpload };
export default DeckSystem;

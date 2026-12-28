import type { Page, Route, WebSocketRoute } from '@playwright/test';
import type { ActionDto } from '@/api/dtos/ActionDto';
import type { CardDto } from '@/api/dtos/CardDto';
import type { InvalidDeckDto, UploadedDeckDto } from '@/api/dtos/DeckDto';
import type { EventDetailsDto, EventDto } from '@/api/dtos/EventDto';
import type { PartyDto } from '@/api/dtos/PartyDto';
import type { UserDto } from '@/api/dtos/UserDto';
import type { ResourceDto, ResourceManifestDto } from '@/api/dtos/ResourceManifestDto';
import type { GameEventCode } from '@/api/models/GameEventCode';
import type { PreparedGame } from '@/support/preparedGame';
import { expect } from '@playwright/test';
import { fileURLToPath } from 'node:url';
import { toBase64UrlSafe } from '@/api/models/Codification';
import { cardImageKey } from '@/domain/ResourceKeys';
import { LOCAL_USER } from '@/support/preparedGame';

const SOCKET_URL = /\/socket\.io\//;
const ACTION_URL = /\/game\/[^/]+\/action$/;
const MANIFEST_URL = /\/game\/[^/]+\/resources$/;
const LEAVE_URL = /\/party\/[^/]+\/leave$/;
const PARTY_LIST_URL = /\/party\/list$/;
const CREATE_PARTY_URL = /\/party$/;
const JOIN_URL = /\/party\/([^/]+)\/join$/;
const UPDATE_PARTY_URL = /\/party\/(?!list$)[^/]+$/;
const KICK_URL = /\/party\/[^/]+\/kick\/[^/]+$/;
const START_URL = /\/party\/[^/]+\/start$/;
const ADD_AI_URL = /\/party\/[^/]+\/ai$/;
const DECK_URL = /\/party\/[^/]+\/deck$/;
const READY_URL = /\/game\/[^/]+\/ready$/;
const TEXTURE_URL = '**/resources/e2e/*';
const BACKEND_PATH = /^\/(game|party|register|user|resources|socket\.io)(\/|$)/;

const ENGINE_OPEN = `0${JSON.stringify({ sid: 'e2e-engine', upgrades: [], pingInterval: 25000, pingTimeout: 20000, maxPayload: 1000000 })}`;
const SOCKET_CONNECT = '40';
const SOCKET_CONNECTED = `40${JSON.stringify({ sid: 'e2e-socket' })}`;
const SOCKET_EVENT = '42';
const GAME_EVENT_CHANNEL = 'game:event';
const PARTY_INFO_CHANNEL = 'party:info';
const USER_SYNCED_CHANNEL = 'user:synced';
const GAME_SYNC_SEQUENCE = 10;
const BOARD_DRAWN_TIMEOUT_MS = 15000;
const LEADER_CARD_TYPE = 'LEADER';

/** The requests of the lobby that the double can answer with a rejection (UI-14, UI-18, UI-20, UI-23, UI-38). */
type LobbyRequest =
    | 'LIST'
    | 'CREATE'
    | 'JOIN'
    | 'UPDATE_PARTY'
    | 'KICK'
    | 'ADD_AI'
    | 'UPLOAD_DECK'
    | 'CHOOSE_DECK'
    | 'START'
    | 'LEAVE'
    | 'RENAME';

const NO_SESSION = { status: 400, json: { key: 'exception.user.not_found' } };
const TEXTURES_URL_PREFIX = '/resources/e2e/';
const TEXTURE_FILE_BY_KEY_PREFIX: Record<string, string> = { frame: 'frame.png', icon: 'icon.png', slot: 'slot.png' };
const ART_TEXTURE_FILE = 'art.png';

const FIXED_KEYS = [
    'icon.damage.physical',
    'icon.damage.magic',
    'icon.damage.true',
    'icon.armor.physical',
    'icon.armor.magic',
    'icon.health',
    'frame.common',
    'frame.uncommon',
    'frame.rare',
    'frame.epic',
    'frame.legendary',
    'frame.mythic',
    'frame.leader',
    'frame.equipment',
    'slot.warrior',
    'slot.leader',
    'card.unknown'
];

/** Plays the backend at the network boundary, so the application under test is the real one. */
class BackendDouble {
    public readonly actions: ActionDto[] = [];
    public readonly unexpectedRequests: string[] = [];
    public readonly textureRequests: string[] = [];
    /** The requests of the lobby that reached the double, as "METHOD path" (CON-29). */
    public readonly lobbyRequests: string[] = [];
    /** The bodies of the requests that chose a deck (UPLOAD-2). */
    public readonly chosenDecks: unknown[] = [];
    public readyCalls = 0;
    public leaveCalls = 0;

    private readonly servedTextures = new Set<string>();
    private readonly heldTextures = new Set<string>();
    private readonly failingTextures = new Set<string>();
    private readonly heldRoutes: Route[] = [];
    private readonly heldActionRoutes: Route[] = [];
    private holdingActions = false;
    private parties: PartyDto[] = [];
    private readonly rejections = new Map<LobbyRequest, { key: string }>();
    private readonly heldUploads: Route[] = [];
    private holdingUploads = false;
    private uploadedDeck?: UploadedDeckDto;
    private unreachable = false;
    private readonly page: Page;
    private socket?: WebSocketRoute;
    private prepared?: PreparedGame;
    private connectionEventCode: GameEventCode = 'GAME_SYNC';
    private sequence = GAME_SYNC_SEQUENCE;

    public constructor(page: Page) {
        this.page = page;
    }

    /** Later routes take precedence in Playwright, so the catch-all goes first. */
    public async install(): Promise<void> {
        await this.page.route('**/*', (route) => this.handleUnknownRequest(route));
        await this.page.route('**/user', (route) => this.handleFindUser(route));
        await this.page.route(PARTY_LIST_URL, (route) => this.answerLobby(route, 'LIST', { parties: this.parties }));
        await this.page.route(CREATE_PARTY_URL, (route) => this.answerLobby(route, 'CREATE', this.createOwnParty()));
        await this.page.route(JOIN_URL, (route) => this.answerLobby(route, 'JOIN', this.joinParty(route)));
        await this.page.route(UPDATE_PARTY_URL, (route) => this.answerLobby(route, 'UPDATE_PARTY'));
        await this.page.route(KICK_URL, (route) => this.answerLobby(route, 'KICK'));
        await this.page.route(ADD_AI_URL, (route) => this.answerLobby(route, 'ADD_AI'));
        await this.page.route(DECK_URL, (route) => this.handleDeck(route));
        await this.page.route(START_URL, (route) => this.answerLobby(route, 'START'));
        await this.page.route('**/register', (route) => route.fulfill({ json: LOCAL_USER }));
        await this.page.route(MANIFEST_URL, (route) => route.fulfill({ json: this.createManifest() }));
        await this.page.route(READY_URL, (route) => this.handleReady(route));
        await this.page.route(LEAVE_URL, (route) => this.handleLeave(route));
        await this.page.route(ACTION_URL, (route) => this.handleAction(route));
        await this.page.route(TEXTURE_URL, (route) => this.handleTexture(route));
        await this.page.routeWebSocket(SOCKET_URL, (socket) => this.handleSocket(socket));
    }

    /** With a prepared game the client finds a session and enters the game in progress (CON-23, LOAD-6). */
    public prepare(prepared: PreparedGame): void {
        this.prepared = prepared;
    }

    /** The client finds a session and a game that is still loading (CON-23). */
    public prepareLoading(prepared: PreparedGame): void {
        this.prepared = prepared;
        this.connectionEventCode = 'GAME_LOADING';
    }

    /** The parties of the public list (PARTY-4). */
    public setParties(parties: PartyDto[]): void {
        this.parties = parties;
    }

    /** The next request of this kind is rejected with the key, and the ones after it are accepted. */
    public rejectNext(request: LobbyRequest, key: string): void {
        this.rejections.set(request, { key });
    }

    /** The next uploaded deck is rejected because of what its file has (CON-40). */
    public rejectNextDeck(rejection: Omit<InvalidDeckDto, 'key'>): void {
        this.rejections.set('UPLOAD_DECK', { key: 'exception.deck.invalid', ...rejection });
    }

    /** What the server answers to the uploads of a deck (UPLOAD-1). */
    public acceptDeck(deck: UploadedDeckDto): void {
        this.uploadedDeck = deck;
    }

    /** The uploads stay unanswered until `releaseUploads`. */
    public holdUploads(): void {
        this.holdingUploads = true;
    }

    public async releaseUploads(): Promise<void> {
        this.holdingUploads = false;
        const answers = this.heldUploads.splice(0).map((route) => this.answerLobby(route, 'UPLOAD_DECK', this.uploadedDeck));
        await Promise.all(answers);
    }

    /** The server sends the updated party to the client (PARTY-10, PARTY-12). */
    public emitUpdatedParty(party: PartyDto): void {
        this.socket!.send(`${SOCKET_EVENT}${JSON.stringify([PARTY_INFO_CHANNEL, party])}`);
    }

    /** The download of this texture stays unanswered until `releaseTextures`. */
    public holdTexture(key: string): void {
        this.heldTextures.add(key);
    }

    public async releaseTextures(): Promise<void> {
        this.heldTextures.clear();
        await Promise.all(this.heldRoutes.splice(0).map((route) => this.fulfillTexture(route)));
    }

    /** The next download of this texture fails, and the ones after it work. */
    public failTextureOnce(key: string): void {
        this.failingTextures.add(key);
    }

    /** The actions stay unanswered until `rejectHeldActions`. */
    public holdActions(): void {
        this.holdingActions = true;
    }

    public async rejectHeldActions(key: string): Promise<void> {
        this.holdingActions = false;
        await Promise.all(this.heldActionRoutes.splice(0).map((route) => route.fulfill({ status: 400, json: { key } })));
    }

    /** The connection drops as if the network had been cut; the client connects again on its own (UI-9). */
    public dropSocket(): void {
        void this.socket!.close();
    }

    /** The requests get no response, as if the server were down (UI-24). */
    public makeUnreachable(): void {
        this.unreachable = true;
    }

    /** A reload drops the requests in flight, and the new page has to draw everything again. */
    public async reloadPage(): Promise<void> {
        this.heldRoutes.length = 0;
        this.servedTextures.clear();

        await this.page.reload();
    }

    /** Only the views of the cards request their art, and the leaders are downloaded earlier, so the rest mark a drawn board (UI-21). */
    public async waitForBoardDrawn(): Promise<void> {
        const cards = this.collectCards().filter((card) => card.type !== LEADER_CARD_TYPE);
        const keys = cards.map(imageKeyOf);

        await expect.poll(() => keys.filter((key) => !this.servedTextures.has(key)), { timeout: BOARD_DRAWN_TIMEOUT_MS }).toEqual([]);
    }

    public emitGameEvent(code: GameEventCode, details: EventDetailsDto): void {
        this.sequence += 1;
        this.emitEvent({ code, sequence: this.sequence, details });
    }

    private handleUnknownRequest(route: Route) {
        const url = new URL(route.request().url());
        if (url.hostname === 'localhost' && !BACKEND_PATH.test(url.pathname)) {
            return route.continue();
        }

        this.unexpectedRequests.push(`${route.request().method()} ${url.pathname}`);
        return route.abort();
    }

    private handleFindUser(route: Route) {
        if (this.unreachable) {
            return route.abort();
        }

        if (route.request().method() === 'PUT') {
            return this.answerLobby(route, 'RENAME');
        }

        return this.prepared ? route.fulfill({ json: this.prepared.user }) : route.fulfill(NO_SESSION);
    }

    private handleAction(route: Route) {
        this.actions.push(route.request().postDataJSON() as ActionDto);
        if (this.holdingActions) {
            this.heldActionRoutes.push(route);
            return undefined;
        }

        return route.fulfill({ status: 200 });
    }

    private handleLeave(route: Route) {
        this.leaveCalls += 1;
        return this.answerLobby(route, 'LEAVE');
    }

    private answerLobby(route: Route, request: LobbyRequest, body?: object) {
        const { pathname } = new URL(route.request().url());
        this.lobbyRequests.push(`${route.request().method()} ${pathname}`);

        const rejection = this.rejections.get(request);
        this.rejections.delete(request);

        return rejection ? route.fulfill({ status: 400, json: rejection }) : route.fulfill(body ? { json: body } : { status: 200 });
    }

    private handleDeck(route: Route) {
        if (route.request().method() === 'PUT') {
            this.chosenDecks.push(route.request().postDataJSON());
            return this.answerLobby(route, 'CHOOSE_DECK');
        }

        if (this.holdingUploads) {
            this.heldUploads.push(route);
            return undefined;
        }

        return this.answerLobby(route, 'UPLOAD_DECK', this.uploadedDeck);
    }

    private createOwnParty(): PartyDto {
        return { ...OWN_PARTY, users: [LOCAL_USER], owner: LOCAL_USER };
    }

    private joinParty(route: Route): PartyDto {
        const [, code] = JOIN_URL.exec(new URL(route.request().url()).pathname)!;
        const listed = this.parties.find((party) => toBase64UrlSafe(party.code) === code) ?? this.parties[0] ?? OWN_PARTY;

        return { ...listed, users: [listed.owner, LOCAL_USER], userCount: listed.userCount + 1 };
    }

    private handleReady(route: Route) {
        this.readyCalls += 1;
        return route.fulfill({ status: 200 });
    }

    private handleTexture(route: Route) {
        const key = textureKeyOf(route);
        this.textureRequests.push(key);

        if (this.failingTextures.delete(key)) {
            return route.fulfill({ status: 404 });
        }

        if (this.heldTextures.has(key)) {
            this.heldRoutes.push(route);
            return undefined;
        }

        return this.fulfillTexture(route);
    }

    private fulfillTexture(route: Route) {
        const key = textureKeyOf(route);
        const file = TEXTURE_FILE_BY_KEY_PREFIX[key.split('.')[0]] ?? ART_TEXTURE_FILE;
        this.servedTextures.add(key);

        return route.fulfill({ path: fileURLToPath(new URL(`../fixtures/textures/${file}`, import.meta.url)) });
    }

    private createManifest(): ResourceManifestDto {
        const dynamicKeys = this.collectCards().map(imageKeyOf);

        return { fixed: FIXED_KEYS.map(createResource), dynamic: [...new Set(dynamicKeys)].map(createResource) };
    }

    private collectCards(): CardDto[] {
        const { game, hand } = this.prepared!;
        const slots = game.zones.flatMap((zone) => zone.combatants.flat());
        const combatants = slots.flatMap((slot) => (slot.combatant ? [slot.combatant] : []));

        return [...combatants, ...hand];
    }

    private handleSocket(socket: WebSocketRoute) {
        this.socket = socket;
        socket.onMessage((message) => this.handleSocketMessage(String(message)));
        socket.send(ENGINE_OPEN);
    }

    private handleSocketMessage(message: string) {
        if (message.startsWith(SOCKET_CONNECT)) {
            this.socket!.send(SOCKET_CONNECTED);
            this.sendConnectionState();
        }
    }

    private sendConnectionState() {
        if (this.prepared) {
            this.emitPartyInfo(this.prepared.user);

            const { game, hand } = this.prepared;
            const details = this.connectionEventCode === 'GAME_SYNC' ? { game, hand } : { game };
            this.emitEvent({ code: this.connectionEventCode, sequence: GAME_SYNC_SEQUENCE, details });
        }

        this.socket!.send(`${SOCKET_EVENT}${JSON.stringify([USER_SYNCED_CHANNEL])}`);
    }

    /** The party of the user, locked because it has a game (PARTY-3). */
    private emitPartyInfo(user: UserDto) {
        const party: PartyDto = {
            code: 'party-1',
            name: 'Party',
            gameMode: 'CLASSIC',
            userCount: 1,
            maxUsers: 4,
            owner: user,
            users: [user],
            locked: true,
            aiAvailable: false
        };

        this.socket!.send(`${SOCKET_EVENT}${JSON.stringify([PARTY_INFO_CHANNEL, party])}`);
    }

    private emitEvent(event: EventDto) {
        this.socket!.send(`${SOCKET_EVENT}${JSON.stringify([GAME_EVENT_CHANNEL, event])}`);
    }
}

const OWN_PARTY: PartyDto = {
    code: 'party-own',
    name: LOCAL_USER.username,
    gameMode: 'CLASSIC',
    userCount: 1,
    maxUsers: 4,
    owner: LOCAL_USER,
    users: [LOCAL_USER],
    locked: false,
    aiAvailable: false
};

function textureKeyOf(route: Route): string {
    return new URL(route.request().url()).pathname.replace(TEXTURES_URL_PREFIX, '');
}

function imageKeyOf(card: CardDto): string {
    return cardImageKey(card.type, card.catalogCode.code, card.rarity);
}

function createResource(key: string): ResourceDto {
    return { key, type: 'IMAGE', url: `${TEXTURES_URL_PREFIX}${key}` };
}

export type { LobbyRequest };
export default BackendDouble;

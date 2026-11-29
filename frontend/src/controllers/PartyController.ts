import Party from '@/domain/Party';
import type User from '@/domain/User';
import { partyMemberApi, partyOwnerApi, userApi } from '@/api';
import { ApiException } from '@/api/models/ApiException';
import { MIN_PARTY_USERS_TO_START } from '@/core/Constants';
import SessionSystem from '@/core/SessionSystem';
import { getText } from '@/core/Texts';

const UNEXPECTED_ERROR_KEY = 'exception.unexpected';

/** The exception key of a failed request, which is what the player is shown (CON-18). */
const toErrorKey = (error: unknown): string => (error instanceof ApiException ? error.key : UNEXPECTED_ERROR_KEY);

/** Returns the exception key if the request was rejected, or undefined if it was accepted. */
const attempt = async (request: () => Promise<void>): Promise<string | undefined> => {
  try {
    await request();
    return undefined;
  } catch (error) {
    return toErrorKey(error);
  }
}

const createParty = (): Promise<string | undefined> =>
  attempt(async () => SessionSystem.enterParty(await userApi.createParty()));

const joinParty = (partyCode: string): Promise<string | undefined> =>
  attempt(async () => SessionSystem.enterParty(await userApi.joinParty(partyCode.trim())));

/** The list of parties, or the exception key if it could not be loaded (UI-14). */
type PartyListResult = { parties?: Party[]; errorKey?: string };

const loadParties = async (): Promise<PartyListResult> => {
  try {
    return { parties: await userApi.getPartyList() };
  } catch (error) {
    return { errorKey: toErrorKey(error) };
  }
}

const leaveParty = (party: Party): Promise<string | undefined> =>
  attempt(async () => {
    await partyMemberApi.leaveParty(party.code);
    SessionSystem.leaveParty();
  });

/** A spectator leaves the game and the party with it (SPEC-3). */
const leaveGame = (): Promise<string | undefined> =>
  attempt(async () => {
    const currentParty = SessionSystem.party.value;
    if (currentParty) {
      await partyMemberApi.leaveParty(currentParty.code);
    }

    SessionSystem.leaveGame();
  });

const kickMember = (party: Party, member: User): Promise<string | undefined> =>
  attempt(() => partyOwnerApi.kickoutUser(party.code, member.code));

/** The server also sends the updated party to every member (PARTY-10). */
const setCapacity = (party: Party, maxUsers: number): Promise<string | undefined> => {
  const requested = new Party(party.code);
  requested.maxUsers = maxUsers;
  requested.gameMode = party.gameMode;

  return attempt(() => partyOwnerApi.updateParty(requested));
}

const startGame = (party: Party): Promise<string | undefined> => attempt(() => partyOwnerApi.startPartyGame(party.code));

/** The name of a party as the interface shows it, "Partida de <name>" (UI-14, UI-19). */
const getTitle = (party: Party): string => `${getText('ui.party.name_of')} ${party.name}`;

/** The owner first, marked, and the others in the order they joined (UI-19, CON-38). */
const getMembers = (party: Party): User[] => {
  const owners = party.users.filter((member) => isOwner(party, member));
  const others = party.users.filter((member) => !isOwner(party, member));

  return [...owners, ...others];
}

const isFull = (party: Party): boolean => party.userCount >= party.maxUsers;

const isOwner = (party: Party, user: User): boolean => party.owner?.code === user.code;

/** Only the owner can start, with enough members and while the party is not locked (UI-16, UI-20). */
const canStartGame = (party: Party, user: User): boolean =>
  isOwner(party, user) && !party.isLocked && party.userCount >= MIN_PARTY_USERS_TO_START;

const partyController = {
  createParty,
  joinParty,
  loadParties,
  leaveParty,
  leaveGame,
  kickMember,
  setCapacity,
  startGame,
  getTitle,
  getMembers,
  isFull,
  isOwner,
  canStartGame
};

export default partyController;

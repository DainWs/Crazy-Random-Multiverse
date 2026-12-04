import Party from '@/domain/Party';
import type User from '@/domain/User';
import { partyMemberApi, partyOwnerApi, userApi } from '@/api';
import { attemptRequest, toExceptionKey } from '@/api/models/ApiException';
import { MAX_PARTY_USERS, MIN_PARTY_USERS, MIN_PARTY_USERS_TO_START } from '@/core/Constants';
import SessionSystem from '@/core/SessionSystem';
import { getText } from '@/core/Texts';

const attempt = attemptRequest;

const createParty = (): Promise<string | undefined> => {
  return attempt(async () => SessionSystem.enterParty(await userApi.createParty()));
};

const joinParty = (partyCode: string): Promise<string | undefined> => {
  return attempt(async () => SessionSystem.enterParty(await userApi.joinParty(partyCode.trim())));
};

/** The list of parties, or the exception key if it could not be loaded (UI-14). */
type PartyListResult = { parties?: Party[]; errorKey?: string };

const loadParties = async (): Promise<PartyListResult> => {
  try {
    return { parties: await userApi.getPartyList() };
  } catch (error) {
    return { errorKey: toExceptionKey(error) };
  }
}

const leaveParty = (party: Party): Promise<string | undefined> => {
  return attempt(async () => {
    await partyMemberApi.leaveParty(party.code);
    SessionSystem.leaveParty();
  });
};

/** A spectator leaves the game and the party with it (SPEC-3). */
const leaveGame = (): Promise<string | undefined> => {
  return attempt(async () => {
    const currentParty = SessionSystem.party.value;
    if (currentParty) {
      await partyMemberApi.leaveParty(currentParty.code);
    }

    SessionSystem.leaveGame();
  });
};

const kickMember = (party: Party, member: User): Promise<string | undefined> => {
  return attempt(() => partyOwnerApi.kickoutUser(party.code, member.code));
};

/** Whether the owner can add (`1`) or take away (`-1`) a place: inside the limits and while the party is not locked (PARTY-2, UI-16). */
const canChangeCapacity = (party: Party, step: number): boolean => {
  const maxUsers = party.maxUsers + step;

  return !party.isLocked && maxUsers >= MIN_PARTY_USERS && maxUsers <= MAX_PARTY_USERS;
};

/** The server also sends the updated party to every member (PARTY-10). */
const changeCapacity = (party: Party, step: number): Promise<string | undefined> => {
  const requested = new Party(party.code);
  requested.maxUsers = party.maxUsers + step;
  requested.gameMode = party.gameMode;

  return attempt(() => partyOwnerApi.updateParty(requested));
}

/** The server also sends the party with the new AI to every member (AI-2, PARTY-10). */
const addAi = (party: Party): Promise<string | undefined> => {
  return attempt(() => partyOwnerApi.addAi(party.code));
};

/** The owner sees the button only when the server has the AIs enabled (UI-23). */
const canSeeAddAi = (party: Party, user: User): boolean => {
  return isOwner(party, user) && party.isAiAvailable;
};

/** The button is disabled while the party is locked or full (UI-23). */
const canAddAi = (party: Party): boolean => {
  return !party.isLocked && !isFull(party);
};

const startGame = (party: Party): Promise<string | undefined> => {
  return attempt(() => partyOwnerApi.startPartyGame(party.code));
};

/** The name of a party as the interface shows it, "Partida de <name>" (UI-14, UI-19). */
const getTitle = (party: Party): string => {
  return `${getText('ui.party.name_of')} ${party.name}`;
};

/** The owner first, marked, and the others in the order they joined (UI-19, CON-38). */
const getMembers = (party: Party): User[] => {
  const owners = party.users.filter((member) => isOwner(party, member));
  const others = party.users.filter((member) => !isOwner(party, member));

  return [...owners, ...others];
}

const isFull = (party: Party): boolean => {
  return party.userCount >= party.maxUsers;
};

const isOwner = (party: Party, user: User): boolean => {
  return party.owner?.code === user.code;
};

/** Only the owner can start, with enough members and while the party is not locked (UI-16, UI-20). */
const canStartGame = (party: Party, user: User): boolean => {
  return isOwner(party, user) && !party.isLocked && party.userCount >= MIN_PARTY_USERS_TO_START;
};

const partyController = {
  createParty,
  joinParty,
  loadParties,
  leaveParty,
  leaveGame,
  kickMember,
  canChangeCapacity,
  changeCapacity,
  addAi,
  canSeeAddAi,
  canAddAi,
  startGame,
  getTitle,
  getMembers,
  isFull,
  isOwner,
  canStartGame
};

export default partyController;

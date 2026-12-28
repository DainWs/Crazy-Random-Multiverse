import type { GameMode } from "@/domain/GameConfiguration";
import type { UserDto } from "@/api/dtos/UserDto";
import type { PartyDeckDto } from "@/api/dtos/DeckDto";
import { toUser } from "@/api/dtos/UserDto";
import { toPartyDeck } from "@/api/dtos/DeckDto";
import Party from "@/domain/Party";

interface CreatePartyRequest {
  gameMode: GameMode;
  maxUsers: number;
}

interface UpdatePartyRequest {
  maxUsers: number;
  gameMode: GameMode;
}

interface PartyDto {
  code: string;
  name: string;
  gameMode: GameMode;
  userCount: number;
  maxUsers: number;
  owner: UserDto;
  users: UserDto[];
  locked: boolean;
  aiAvailable: boolean;
  /** Without a value, the party plays with the deck of the server (UPLOAD-4). */
  deck?: PartyDeckDto | null;
}


const toParty = (dto: PartyDto): Party => {
  const party = new Party(dto.code);
  party.name = dto.name;
  party.gameMode = dto.gameMode;
  party.userCount = dto.userCount;
  party.maxUsers = dto.maxUsers;
  party.owner = toUser(dto.owner);
  party.users = dto.users.map(toUser);
  party.isLocked = dto.locked;
  party.isAiAvailable = dto.aiAvailable;
  party.deck = dto.deck ? toPartyDeck(dto.deck) : undefined;
  return party;
}

const toMinimalParty = (dto: PartyDto): Party => {
  const party = new Party(dto.code);
  party.name = dto.name;
  party.gameMode = dto.gameMode;
  party.userCount = dto.userCount;
  party.maxUsers = dto.maxUsers;
  party.owner = toUser(dto.owner);
  party.isLocked = dto.locked;
  party.isAiAvailable = dto.aiAvailable;
  return party;
}

export type { CreatePartyRequest, UpdatePartyRequest, PartyDto }
export { toParty, toMinimalParty }
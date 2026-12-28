import type { ChooseDeckRequest, UploadedDeckDto } from "@/api/dtos/DeckDto";
import type { UpdatePartyRequest } from "@/api/dtos/PartyDto";
import type { UploadOptions } from "@/api/models/FileUpload";
import type { DeckCode, UploadedDeck } from "@/domain/Deck";
import type { UserCode } from "@/domain/User";
import Party, { PartyCode } from "@/domain/Party";
import { toUploadedDeck } from "@/api/dtos/DeckDto";
import { toBase64UrlSafe } from "@/api/models/Codification";
import { uploadForm } from "@/api/models/FileUpload";
import { request } from "@/api/models/Request";
import { checkResponse } from "@/api/models/ApiException";

const leaveParty = async (partyCode: PartyCode) => {
  const response = await request(`/party/${toBase64UrlSafe(partyCode)}/leave`, { method: 'POST' });
  await checkResponse(response);
};

const updateParty = async (party: Party) => {
  const updateRequest: UpdatePartyRequest = {
    maxUsers: party.maxUsers,
    gameMode: party.gameMode,
  }

  const response = await request(`/party/${toBase64UrlSafe(party.code)}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(updateRequest),
  });
  await checkResponse(response);
}

const kickoutUser = async (partyCode: PartyCode, userCode: UserCode) => {
  const response = await request(`/party/${toBase64UrlSafe(partyCode)}/kick/${toBase64UrlSafe(userCode)}`, { method: 'POST' });
  await checkResponse(response);
}

/** AI-2 */
const addAi = async (partyCode: PartyCode) => {
  const response = await request(`/party/${toBase64UrlSafe(partyCode)}/ai`, { method: 'POST' });
  await checkResponse(response);
}

/** UPLOAD-1 */
const uploadDeck = async (partyCode: PartyCode, file: File, options: UploadOptions): Promise<UploadedDeck> => {
  const form = new FormData();
  form.append('deck', file);

  const response = await uploadForm(`/party/${toBase64UrlSafe(partyCode)}/deck`, form, options);
  await checkResponse(response);
  const uploaded: UploadedDeckDto = await response.json();

  return toUploadedDeck(uploaded);
}

/** Without a code, the party plays with the deck of the server (UPLOAD-2). */
const chooseDeck = async (partyCode: PartyCode, deckCode?: DeckCode) => {
  const chooseRequest: ChooseDeckRequest = { deckCode };

  const response = await request(`/party/${toBase64UrlSafe(partyCode)}/deck`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(chooseRequest),
  });
  await checkResponse(response);
}

const startPartyGame = async (partyCode: PartyCode) => {
  const response = await request(`/party/${toBase64UrlSafe(partyCode)}/start`, { method: 'POST' });
  await checkResponse(response);
}

const partyMemberApi = {
  leaveParty,
}

const partyOwnerApi = {
  updateParty,
  kickoutUser,
  addAi,
  uploadDeck,
  chooseDeck,
  startPartyGame
}

export { partyMemberApi, partyOwnerApi }
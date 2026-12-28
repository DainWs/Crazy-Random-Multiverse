import { beforeEach, describe, expect, it, vi } from 'vitest';
import { partyMemberApi, partyOwnerApi } from '@/api/PartyApi';
import Party from '@/domain/Party';
import { toBase64UrlSafe } from '@/api/models/Codification';
import { ApiException } from '@/api/models/ApiException';
import { uploadForm } from '@/api/models/FileUpload';

vi.mock('@/api/models/FileUpload', () => ({ uploadForm: vi.fn() }));

describe('PartyApi', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  describe('partyMemberApi', () => {
    // CON-18
    it('leaveParty throws the key of a rejected request', async () => {
      vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce({
        ok: false,
        status: 400,
        json: async () => ({ key: 'exception.party.not_found' })
      } as Response);

      await expect(partyMemberApi.leaveParty('party-1')).rejects.toThrow(new ApiException('exception.party.not_found'));
    });

    it('leaveParty sends POST request to leave endpoint', async () => {
      const fetchSpy = vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce({ ok: true } as Response);
      const partyCode = 'party/test=1';

      await partyMemberApi.leaveParty(partyCode);

      expect(fetchSpy).toHaveBeenCalledWith(
        `/party/${toBase64UrlSafe(partyCode)}/leave`,
        { method: 'POST' }
      );
    });
  });

  describe('partyOwnerApi', () => {
    it('updateParty sends PUT with UpdatePartyRequest body', async () => {
      const fetchSpy = vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce({ ok: true } as Response);
      const party = new Party('party-1');
      party.maxUsers = 6;
      party.gameMode = 'CLASSIC';

      await partyOwnerApi.updateParty(party);

      expect(fetchSpy).toHaveBeenCalledWith(
        `/party/${toBase64UrlSafe(party.code)}`,
        {
          method: 'PUT',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            maxUsers: 6,
            gameMode: 'CLASSIC',
          }),
        }
      );
    });

    it('kickoutUser sends POST to kick endpoint with the user code in the path', async () => {
      const fetchSpy = vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce({ ok: true } as Response);

      await partyOwnerApi.kickoutUser('party-1', 'user-2');

      expect(fetchSpy).toHaveBeenCalledWith(
        `/party/${toBase64UrlSafe('party-1')}/kick/${toBase64UrlSafe('user-2')}`,
        { method: 'POST' }
      );
    });

    it('startPartyGame sends POST to start endpoint', async () => {
      const fetchSpy = vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce({ ok: true } as Response);

      await partyOwnerApi.startPartyGame('party-1');

      expect(fetchSpy).toHaveBeenCalledWith(
        `/party/${toBase64UrlSafe('party-1')}/start`,
        { method: 'POST' }
      );
    });

    // AI-2, CON-35
    it('addAi sends POST to the ai endpoint', async () => {
      const fetchSpy = vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce({ ok: true } as Response);

      await partyOwnerApi.addAi('party-1');

      expect(fetchSpy).toHaveBeenCalledWith(`/party/${toBase64UrlSafe('party-1')}/ai`, { method: 'POST' });
    });

    // UPLOAD-1, CON-35
    describe('uploadDeck', () => {
      const file = new File(['deck'], 'game.deck');
      const options = { onProgress: vi.fn(), signal: new AbortController().signal };
      const deckDto = { code: 'secret', name: 'Mesa', cardCount: 298 };

      it('sends the file in the part "deck" of a form to the deck endpoint', async () => {
        vi.mocked(uploadForm).mockResolvedValueOnce({ ok: true, json: async () => deckDto } as Response);

        await partyOwnerApi.uploadDeck('party-1', file, options);

        const [url, form] = vi.mocked(uploadForm).mock.lastCall!;
        expect([url, form.get('deck')]).toEqual([`/party/${toBase64UrlSafe('party-1')}/deck`, file]);
      });

      it('returns the uploaded deck with its code', async () => {
        vi.mocked(uploadForm).mockResolvedValueOnce({ ok: true, json: async () => deckDto } as Response);

        expect(await partyOwnerApi.uploadDeck('party-1', file, options)).toEqual(deckDto);
      });

      it('throws the key of a rejected upload', async () => {
        const rejection = { ok: false, status: 400, json: async () => ({ key: 'exception.deck.too_large' }) } as Response;
        vi.mocked(uploadForm).mockResolvedValueOnce(rejection);

        const upload = partyOwnerApi.uploadDeck('party-1', file, options);

        await expect(upload).rejects.toThrow(new ApiException('exception.deck.too_large'));
      });
    });

    // UPLOAD-2, UPLOAD-5
    it('chooseDeck sends PUT with the code of the deck', async () => {
      const fetchSpy = vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce({ ok: true } as Response);

      await partyOwnerApi.chooseDeck('party-1', 'secret');

      expect(fetchSpy).toHaveBeenCalledWith(`/party/${toBase64UrlSafe('party-1')}/deck`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: '{"deckCode":"secret"}'
      });
    });

    // UPLOAD-2
    it('chooseDeck sends no code for the deck of the server', async () => {
      const fetchSpy = vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce({ ok: true } as Response);

      await partyOwnerApi.chooseDeck('party-1');

      expect(fetchSpy.mock.lastCall![1]!.body).toBe('{}');
    });

    // AI-6, CON-36
    it('addAi throws the key of a rejected request', async () => {
      vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce({
        ok: false,
        status: 400,
        json: async () => ({ key: 'exception.party.ai_unavailable' })
      } as Response);

      await expect(partyOwnerApi.addAi('party-1')).rejects.toThrow(new ApiException('exception.party.ai_unavailable'));
    });
  });
});

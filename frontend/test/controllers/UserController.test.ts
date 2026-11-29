import { beforeEach, describe, expect, it, vi } from 'vitest';
import { userApi } from '@/api';
import { ApiException } from '@/api/models/ApiException';
import userController from '@/controllers/UserController';
import User from '@/domain/User';
import SessionSystem from '@/core/SessionSystem';
import StoreSystem from '@/core/StoreSystem';

vi.mock('@/api', async (importOriginal) => ({
  ...(await importOriginal<typeof import('@/api')>()),
  userApi: { updateAccount: vi.fn() }
}));

// UI-13, USER-3
describe('UserController', () => {
  describe('rename', () => {
    beforeEach(() => {
      vi.clearAllMocks();
      SessionSystem.setLocalUser(new User('usr-1', 'One'));
    });

    it('sends the name trimmed with the code of the user', async () => {
      vi.mocked(userApi.updateAccount).mockResolvedValueOnce(undefined);

      await userController.rename('  Marta  ');

      expect(userApi.updateAccount).toHaveBeenCalledWith(new User('usr-1', 'Marta'));
    });

    it('keeps the new name once the server accepts it', async () => {
      vi.mocked(userApi.updateAccount).mockResolvedValueOnce(undefined);

      const errorKey = await userController.rename('Marta');

      expect([errorKey, SessionSystem.user.value?.name, StoreSystem.getUser().name]).toEqual([undefined, 'Marta', 'Marta']);
    });

    it('returns the key of a rejection and keeps the name', async () => {
      vi.mocked(userApi.updateAccount).mockRejectedValueOnce(new ApiException('exception.user.invalid_username'));

      const errorKey = await userController.rename('Ma');

      expect([errorKey, SessionSystem.user.value?.name]).toEqual(['exception.user.invalid_username', 'One']);
    });

    it('returns the unexpected key for any other failure', async () => {
      vi.mocked(userApi.updateAccount).mockRejectedValueOnce(new Error('boom'));

      const errorKey = await userController.rename('Marta');

      expect(errorKey).toBe('exception.unexpected');
    });
  });
});

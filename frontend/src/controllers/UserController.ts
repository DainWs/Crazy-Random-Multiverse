import { userApi } from '@/api';
import { attemptRequest } from '@/api/models/ApiException';
import User from '@/domain/User';
import SessionSystem from '@/core/SessionSystem';
import StoreSystem from '@/core/StoreSystem';

/** Saves the name of the user, trimmed as the server stores it (USER-4). Returns the exception key if the request was rejected,
 * or undefined if it was accepted; the name stays as it was when it is rejected (UI-13). */
const rename = (name: string): Promise<string | undefined> =>
  attemptRequest(async () => {
    const renamed = new User(StoreSystem.getUser().code, name.trim());
    await userApi.updateAccount(renamed);
    SessionSystem.setLocalUser(renamed);
  });

const userController = { rename };

export default userController;

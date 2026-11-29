import { userApi } from '@/api';
import { ApiException } from '@/api/models/ApiException';
import User from '@/domain/User';
import SessionSystem from '@/core/SessionSystem';
import StoreSystem from '@/core/StoreSystem';

const UNEXPECTED_ERROR_KEY = 'exception.unexpected';

/** Saves the name of the user, trimmed as the server stores it (USER-4). Returns the exception key if the request was rejected,
 * or undefined if it was accepted; the name stays as it was when it is rejected (UI-13). */
const rename = async (name: string): Promise<string | undefined> => {
  try {
    const renamed = new User(StoreSystem.getUser().code, name.trim());
    await userApi.updateAccount(renamed);
    SessionSystem.setLocalUser(renamed);

    return undefined;
  } catch (error) {
    return error instanceof ApiException ? error.key : UNEXPECTED_ERROR_KEY;
  }
};

const userController = { rename };

export default userController;

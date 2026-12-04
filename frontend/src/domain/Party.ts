import { GameMode } from "@/domain/GameConfiguration";
import User from "@/domain/User";

type PartyCode = string;

class Party {
  public readonly code: PartyCode;
  public name: string;
  public gameMode: GameMode;
  public userCount: number;
  public maxUsers: number;
  public owner?: User;
  public users: User[];
  public isLocked: boolean;
  /** Whether the server has the AIs enabled, so the owner can add them (AI-6). */
  public isAiAvailable: boolean;

  public constructor(code: PartyCode) {
    this.code = code;
    this.name = '';
    this.gameMode = 'CLASSIC';
    this.userCount = 1;
    this.maxUsers = 4;
    this.users = [];
    this.isLocked = false;
    this.isAiAvailable = false;
  }
}


export type { PartyCode };
export default Party;
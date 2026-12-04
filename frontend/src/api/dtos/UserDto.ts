import User from "@/domain/User";

interface UserDto {
  id: string;
  username: string;
  ai: boolean;
}

const toUser = (dto: UserDto): User => {
  const user = new User(dto.id, dto.username);
  user.isAi = dto.ai;
  return user;
}

export type { UserDto }
export { toUser }
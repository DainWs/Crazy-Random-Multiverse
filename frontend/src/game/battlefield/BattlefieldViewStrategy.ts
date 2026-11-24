import type BattlefieldSkin from "@/game/battlefield/BattlefieldSkin";
import Battlefield from "@/domain/Battlefield";

interface BattlefieldViewStrategy {
  render(graphics: Phaser.GameObjects.Graphics, battlefield: Battlefield, skin: BattlefieldSkin): void;
}

export default BattlefieldViewStrategy;
# Cards: values

What the card of a combatant shows of its values, on the board, in the hand and enlarged in the side panel (`VIEW-14`). How the values change is in the effects listed at the end. Decided with the product owner on 2026-12-27, over images, when the uploaded decks brought decimals and several attacks per turn (`UPLOAD-10`).

- **VIEW-73** The card of a combatant shows its damage with a sword at the bottom left, its armor with a shield in the middle, and its health with a heart at the bottom right. The numbers are written as `CARD-8` says. A damage or an armor of 0 is not drawn, with its icon. One that goes down to 0, or up from 0, is seen while it counts (`VIEW-6`, `VIEW-36`).
  - **Health.** Only the current health, never the maximum, which is in the side panel (`VIEW-14`). A card without health (`CARD-9`) shows 0.
  - **Heart.** It empties from the top down as the card loses health: the part of its height that stays red, from the bottom, is the current health over the maximum, in whole rows of pixels of the icon, and the rest is the light grey of `VIEW-52`. A card with health left shows at least one red row, and one with 0 health, none. It has no option in the settings.
  - **Color of the numbers.** Green when the equipment of the card adds to that value in total, red when it subtracts, and black otherwise (`VIEW-52`). The heart does not change it: a card with 3 of 15 health and equipment of +5 health shows a green 3 with the heart almost empty.
  - **Attacks.** A combatant whose attacks per turn are not one (`BOARD-9`) shows "×N" above the sword, at the left edge of the card, where N is the attacks it has left (`attacksLeft`): in black, and in the grey on light of `VIEW-52` when it has none left. A card that its equipment leaves with 0 (`EQUIP-9`) shows "×0" in that grey. A card with one attack per turn shows nothing there.

## Scenarios

**A wounded card**
- Given a warrior with 5 of 10 health
- When the board is drawn
- Then the card shows "5" with the lower half of the heart red and the upper half grey

**A card without health**
- Given a warrior born with 0 health and 50 armor
- When the board is drawn
- Then the card shows "0" with the whole heart grey

**Attacks used**
- Given a warrior with 3 attacks per turn
- When it attacks for the first time in its turn
- Then the card shows "×2" once the attack has been played, and "×3" from the end of that turn

## Effects

- `docs/specs/ui/effects/combat-values.md` — the values that count down with a hit (`VIEW-6`).
- `docs/specs/ui/effects/cards-equip.md` — the values that change with a piece of equipment (`VIEW-36`).

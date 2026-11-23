# Draw order

What is drawn over what in the game screen and over it. Each layer is drawn over the ones under it. Decided by the product owner on 2026-11-22, from what was drawn that day and with the changes below. How it is built is in `.claude/skills/frontend-conventions/SKILL.md`, section 11.

- **VIEW-68** The parts of the interface are drawn in this order, from the top down:

  ```
  Page
  ├── Panels of Vue, over the whole canvas
  │   ├── Notice of a lost connection (UI-9), over the other panels
  │   └── Game menu, settings screen or help panel, never two at once (UI-34)
  └── Canvas of Phaser, from the top down
      ├── Result: veil and panel (VIEW-23)
      ├── Dialogs: confirmation dialog (UI-15)
      ├── Notices: turn, round and elimination (VIEW-15, VIEW-11), and the message of a rejected action (UI-6)
      ├── Side panel of a card (VIEW-14)
      ├── HUD fixed on the screen: round and turn, buttons, label of a spectator
      ├── Texts of combat (VIEW-6), which move with the camera
      ├── Card being dragged (VIEW-32)
      ├── Hand (VIEW-16)
      └── Board, from the top down
          ├── Labels of the zones (VIEW-49 to VIEW-51)
          ├── Zones, slots, cards and their marks, the attacking card over every other card (VIEW-4)
          ├── Effect layer over the table (FX-23)
          ├── Table (FX-10)
          ├── Darkening of the accessible mode (VIEW-45), over the whole window
          ├── Effect layer behind the table (FX-23)
          └── Surroundings of the table (FX-10)
  ```

  - **The board and the camera.** The board moves with the camera (`VIEW-19`), except the darkening of the accessible mode, which covers the whole window, and the surroundings of the table when they are fixed on the screen: the skin of the battlefield says whether its surroundings are fixed on the screen or move with the camera (`FX-10`). The surroundings of the default look, the gold background, are fixed on the screen. Decided by the product owner on 2026-11-23.
  - **The dragged card and the texts of combat.** The card being dragged is over the board and the hand and under the texts of combat, and the texts of combat are over the hand, as they were drawn on 2026-11-23. A card enlarged under the pointer (`VIEW-63`) stays in its layer, the board or the hand. Decided by the product owner on 2026-11-23.
  - **The effect layers.** The two effect layers of the battlefield are Post-MVP (`FX-23`), and are not created until the first effect of the battlefield.
  - **The result on top of the canvas.** The result goes over every layer of the canvas. The HUD is hidden during the result (`VIEW-23`), so the button to leave and the confirmation dialog are not seen then.
  - **The dialogs over the notices.** A dialog that asks for an answer is never covered: the confirmation dialog is over the notices and the message of a rejected action. Decided by the product owner on 2026-11-22.
  - **The hand under the HUD.** The buttons of the HUD can always be pressed, also when the hand is under them. Decided by the product owner on 2026-11-22.

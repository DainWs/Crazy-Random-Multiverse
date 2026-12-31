# Uploaded decks

A deck of cards made outside the game (`VAR-3`) is uploaded as a file and played in a party. Decided by the product owner on 2026-12-25: who uploads it (`UPLOAD-1`), how long it is kept (`UPLOAD-5`), which of its cards are dealt (`UPLOAD-9`), what is dealt while spells do not exist (`DECK-6`), the format of the file, and that it is part of the MVP (`SCOPE-2`). The deck of the server is a file with this same format (`DECK-1`), so what is said here of the file and of playing with it holds for it too.

## Choosing a deck

- **UPLOAD-1** The owner of a party that is not locked uploads a deck from the party screen (`UI-38`), and every game of that party is played with it from then on. A party whose owner chooses no deck plays with the deck of the server (`DECK-1`).
- **UPLOAD-2** The owner can change the deck of the party for another one, or go back to the deck of the server, while the party is not locked (`exception.party.locked`). When the owner of the party changes (`PARTY-7`), the party keeps its deck and the new owner can change it.
- **UPLOAD-3** The server checks the whole file before anything uses it (`FORMAT-1` to `FORMAT-10`, `FORMAT-12` and `FORMAT-13`). If something fails, it rejects the whole deck, says which cards fail and why (`CON-40`), and the party keeps the deck it had. A deck without a leader that can be dealt (`UPLOAD-9`) is rejected with the key of `DECK-4`. A user has one upload at a time (`exception.deck.upload_in_progress`). If the party locks or is removed while the file is uploaded or checked, the upload is rejected and its file is deleted.
- **UPLOAD-4** Every member sees the name of the deck of the party and how many of its cards can be dealt (`UPLOAD-9`), but not the cards nor the code of `UPLOAD-5`.

## Lifetime

- **UPLOAD-5** The server keeps an uploaded deck until it restarts (`NFR-2`), unless `UPLOAD-6` removes it. The response to the upload carries a secret code of the deck, which cannot be guessed. The browser of the person who uploaded it remembers the code, the name and the number of cards that can be dealt, with the storage of `UI-27`, and offers the deck again in any party they own, without uploading it. It remembers one deck for each name: uploading a deck with the name of a remembered one takes its place, so correcting a deck does not leave the old one in the list (decided by the product owner on 2026-12-28). Whoever has the code can use the deck, so it is a credential: it is never sent to another user nor written in the log. It does not depend on the user, because a user is deleted before the server restarts (`USER-1`).
- **UPLOAD-6** The files of all the decks, the one of the server included, which is never removed, take at most `crm.deck.storage-limit`, 2 GB by default. When a new deck does not fit, the server removes the decks that no party uses, starting with the one unused for the longest time, until it fits. If it still does not fit, the upload is rejected with `exception.deck.storage_full`. The files of a deck are written before the room is made, and count from then on even if the deck is rejected later, so the limit can be passed for a moment, by one deck for each upload in progress. Accepted by the product owner on 2026-12-28.
- **UPLOAD-7** A code of a deck that the server no longer has is rejected with `exception.deck.not_found`. The browser then forgets it, and the party keeps the deck it had.

## Privacy

- **UPLOAD-8** An uploaded deck is private. Its images are only sent to the players of a game that is played with it, with their session (`CON-39`), and never under `/resources`, which needs none (`CON-29`). The server keeps the files in a temporary folder of its own (`crm.deck.folder`), with names given by the server, and when it starts it deletes the files of decks that a previous run left there, and nothing else.

## Playing with it

- **UPLOAD-9** The server only deals the cards that it can play whole. A card is accepted, but never dealt, as long as the game lacks something it uses: a card with `abilityText` or `abilities`, a spell, a card with an infinite value (`CARD-3`) and one with true damage (`COMBAT-8`). It applies to leaders and equipment too. A category left without cards follows `DECK-3`. The server ignores the content of `abilities` without checking it: when abilities are built it checks it too, so a deck accepted before can be rejected after.
- **UPLOAD-10** The rules of the game are the same with any deck. The cards of the one of the server have neither decimals (`CARD-8`) nor several attacks per turn (`BOARD-9`, `EQUIP-9`), which an uploaded deck can bring. Its leaders have the values of every leader (`CARD-10`), so the file does not bring them.
- **UPLOAD-11** The AIs play with an uploaded deck like with the one of the server. The model receives no text of the deck, because `AI-8` sends neither names nor descriptions. Its menu offers a card as attacker while it has attacks left (`AI-9`), and its instructions say that a card can have more than one (`AI-11`).

## The file

A deck is a file with the extension `.deck`: a zip with this content and nothing else.

```
crm-game.deck
├─ deck.json       the data of every card
└─ images/1        the image of card 1: its illustration, or the whole card (FORMAT-12)
```

- **FORMAT-1** The file has `deck.json` and `images/<code>` for every card, where `<code>` is the code of the card, without extension. A missing file or any other one rejects the deck. A second file with the same name, or an entry for a folder, counts as another file. A name of the zip is only compared with the expected ones: it is never used as a path. Sounds (`sounds/<code>/…` and the field `sounds`) are part of the design of the format and are rejected until they are built.
- **FORMAT-2** The limits are the following. They are checked while the content is unpacked, without trusting the sizes that the zip declares. A `deck.json` over its maximum counts as one that cannot be read (`CON-40`).

| File | Format | Size | Maximum |
|---|---|---|---|
| `deck.json` | JSON in UTF-8 | | 10 MB |
| `images/<code>` of a basic deck (`FORMAT-12`) | WebP | 512 × 512 | 1 MB |
| `images/<code>` of a free deck (`FORMAT-12`) | WebP | 512 × 768 | 1 MB |
| The whole deck, packed or unpacked | | | 500 MB, `crm.deck.max-size` (`exception.deck.too_large`) |

- **FORMAT-3** The server checks that each image is a WebP without animation and reads its measures from its header, without decoding it. An image can have transparency, which is not checked. An image with a correct header that the browser cannot decode follows `UI-21`. The server sends every image as `image/webp`, whatever is inside.
- **FORMAT-4** `deck.json` is an object with these fields. A field that is not in this file rejects the deck, here and in a card.

| Field | Value |
|---|---|
| `formatVersion` | `1`. Any other rejects the deck |
| `name` | Text, from 1 to 40 characters |
| `mode` | Optional. `BASIC` or `FREE` (`FORMAT-12`). Without it, `BASIC` |
| `tags` | Optional. At most 100 tags, each one of 1 to 20 uppercase letters without accents, digits or `_` |
| `cards` | From 1 to 2,000 cards. At least one is a leader (`DECK-4`) |

- **FORMAT-5** A card has these fields. A field in a type that does not have it rejects the deck, so a leader with values does (`CARD-10`). The length of a text is its number of Unicode characters, so an emoji of one code point counts as one, here and in `FORMAT-4`. A text with half of a character (a lone surrogate) has a wrong value.

| Field | Leader | Warrior | Equipment | Spell | Value |
|---|---|---|---|---|---|
| `code` | yes | yes | yes | yes | Whole number from 0 to 9223372036854775807, unique in the deck |
| `type` | yes | yes | yes | yes | `LEADER`, `WARRIOR`, `EQUIPMENT` or `SPELL` |
| `rarity` | | yes | | | `COMMON`, `UNCOMMON`, `RARE`, `EPIC`, `LEGENDARY` or `MYTHIC` |
| `name` | yes | yes | yes | yes | Text, from 1 to 40 characters |
| `description` | optional | optional | optional | optional | Text, up to 200 characters |
| `tags` | optional | optional | | | Tags of the list of the deck |
| `damage`, `armor`, `health` | | yes | yes | | See `FORMAT-6` |
| `damageType` | | yes | | | `PHYSICAL`, `MAGIC` or `TRUE` |
| `armorType` | | yes | | | `PHYSICAL` or `MAGIC` |
| `attacks` | | yes | optional | | In a warrior, its attacks per turn (`BOARD-9`), a whole number from 1 to 99. In equipment, what it adds to them (`EQUIP-9`), a whole number from -99 to 99, and 0 when the field is not there |
| `automatic` | | | | yes | Whether the spell is cast on its own (`SPELL-2`) |
| `abilityText` | optional | optional | optional | yes | Text, up to 600 characters |
| `abilities` | optional | optional | optional | optional | Its content is ignored for now (`UPLOAD-9`) |
| `places` | free deck | free deck | | | Required in a free deck, and a field that does not exist in a basic one. See `FORMAT-13` |

- **FORMAT-6** A value is a number from -1,000,000 to 1,000,000, with at most 2 decimals, or `"INFINITE"`. In a warrior it is not negative, and its health is greater than 0, or 0 if its armor is greater than 0 (`CARD-9`). In a piece of equipment it is what it adds, and it can be negative (`EQUIP-1`).
- **FORMAT-7** The texts are plain text. The client never interprets them as HTML nor as a translation with parameters.
- **FORMAT-8** Everything read from the file is data. Nothing written in it chooses which class, function, file or address the server or the client uses.
- **FORMAT-9** A repeated key inside an object of `deck.json`, a number that is not finite or a nesting of more than 32 levels rejects the deck.
- **FORMAT-10** The file is a plain zip for now. **[OPEN]** How it is encrypted: it is decided at the end, and it does not change what is inside nor what is checked.

### Basic and free decks

- **FORMAT-12** `mode` says how the game draws every card of the deck, so a deck never mixes both. Decided by the product owner on 2026-12-30, in place of the special borders (`FORMAT-11`, removed), which forced every card into the same layout, with the texts and the icons of the game over the border.
  - `BASIC`, a basic deck: the image of a card is its illustration, and the game draws the rest, which is the frame of its rarity or type, its name, its icons and its values (`VIEW-73`). The deck of the server is a basic deck.
  - `FREE`, a free deck: the image of a card is the whole card, with its own frame, name, texts and icons, and the game only writes over it the values of a leader or a warrior (`VIEW-74`), because they change during the game. The values of equipment and spells do not change, so they are part of the image.
- **FORMAT-13** `places` says where the game writes the values of a leader or a warrior of a free deck. It is an object with `damage`, `armor`, `health` and `attacks`, the four of them required, also in a card without armor or with one attack per turn, because equipment can change them (`EQUIP-1`, `EQUIP-9`). A leader has them although its values are not in the file (`CARD-10`). Approved by the product owner on 2026-12-30. Each place has these fields:

| Field | Value |
|---|---|
| `x`, `y` | The center of the place, in pixels of the image from its top left corner. Whole numbers |
| `width`, `height` | The size of the place, in pixels of the image. Whole numbers from 1. The place is whole inside the image |
| `color` | The color of the number: `#` and 6 hexadecimal digits, in uppercase or lowercase |
| `outline` | Optional. The color of the outline of the number, written as `color`. Without it, the number has no outline |

The server does not check whether two places overlap, nor whether a number can be read over the image. For example, the places of a warrior:

```json
"places": {
  "damage":  { "x": 169, "y": 653, "width": 143, "height": 61, "color": "#6D0F12" },
  "armor":   { "x": 256, "y": 538, "width": 140, "height": 46, "color": "#6D0F12" },
  "health":  { "x": 343, "y": 653, "width": 143, "height": 61, "color": "#6D0F12" },
  "attacks": { "x": 110, "y": 565, "width": 110, "height": 60, "color": "#FFE6B0", "outline": "#120B08" }
}
```

## Scenarios

**A deck with a wrong card**
- Given a party that plays with the deck of the server
- When its owner uploads a deck where one card has no image
- Then the upload is rejected, the owner reads the name of that card and that its image is missing, and the party still plays with the deck of the server

**A free deck with a card without a place**
- Given a free deck with a warrior whose `places` has no `attacks`, and a leader whose image is 512 × 512
- When the owner of a party uploads it
- Then the upload is rejected, with `exception.deck.problem.missing_field` for the warrior and `exception.deck.problem.wrong_image` for the leader

**A deck without a mode**
- Given a deck without `mode`, with a warrior that has `places`
- When the owner of a party uploads it
- Then the deck is a basic one, and it is rejected with `exception.deck.problem.unknown_field` for that warrior

**The same deck in another party**
- Given a person who uploaded a deck in a party and left it
- When they create another party and choose that deck from the ones their browser remembers
- Then the party plays with it, without uploading the file again

**The server restarted**
- Given a browser that remembers a deck
- When the server has restarted and the owner chooses that deck
- Then the choice is rejected with `exception.deck.not_found`, and the browser no longer offers it

**Someone from outside**
- Given a game played with an uploaded deck
- When a user who is not a player of it requests one of its images
- Then the request is rejected

**A spell round without spells or equipment**
- Given a game played with an uploaded deck with spells and no equipment
- When round 7 starts
- Then every living player receives 1 Uncommon

**A card with an ability**
- Given a game played with an uploaded deck whose only Epic without an ability is one card
- When round 6 starts
- Then every living player receives that card, and none of the Epics with an ability

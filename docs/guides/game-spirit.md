# GAME SPIRIT

What makes Crazy Random Multiverse funny, with the examples the product owner has decided. Read it when writing a new rule or a new card, or when a rule can be closed in two ways. It is not a rule: what the game does is in `docs/specs/`, and a joke is built only once it is written there.

## The idea

The game does not tell jokes: the jokes come out of its rules. Each rule is simple and is applied to the end, also when the result is absurd or goes against the player who caused it. The fun is in finding out what two simple rules do together, and in the face of the player who did not see it coming.

## What a good joke has

- **It comes from a rule, not from an exception.** "A card dies when it loses its last health" is one line, and everything below follows from it. If the joke needs a special case for one card, it is probably not a joke of this kind.
- **It has two sides.** What helps a card also exposes it. A gift with no drawback is only a bonus, and a drawback with no gift is only a punishment.
- **The player does it to themselves.** The best mistakes are own decisions, not something the game does to someone.
- **The game does not save the player.** It lets them make a legal move that is a terrible idea.
- **It can be explained afterwards.** Whoever suffers it understands why it happened. If it looks like a bug, it is not funny.
- **It can be used on purpose.** What is an accident the first time is a trick the second time.

## Examples

Decided by the product owner on 2026-12-26. Their rules are written in `docs/specs/` by Phase 17.1 of `docs/roadmap/roadmap-archive.md`.

### The equipment that kills

A warrior has 2 health and its owner gives it a piece of equipment with +20 damage and -5 health. It becomes a terrible weapon for an instant, and dies.

- **The simple rule:** a card dies when it loses its last health, whatever took it.
- **The two sides:** the equipment is great on a healthy card and deadly on a wounded one.
- **The worst case:** it also works on the own leader, so a player can eliminate themselves with a sword.
- **No warning:** the game does not ask "are you sure?". The values were there to be read.

### The rock

A card is born with 0 health and 50 physical armor. It has no health to lose, so it lives as long as its armor does, and magic damage, which ignores physical armor, does nothing to it.

- **The simple rule:** a card that never had health dies when it loses its armor.
- **The two sides:** nothing magic can hurt it, but once its armor breaks there is nothing behind.

### The gift that makes it mortal

Somebody gives the rock a piece of equipment with +5 health. Now it has something to lose.

- **Better:** when its armor breaks it does not die, because it still has 5 health.
- **Worse:** a magic hit of 5 kills it with its 50 armor intact. Without the gift, that hit did nothing.
- **There is no way back:** a second piece of equipment with -5 health does not turn it into a rock again. It kills it.

### The vaccine

The same two pieces of equipment, in the other order. The rock receives first the one with -5 health, which does nothing to it, because it has no health to lose. Then somebody gives it the one with +5 health, and they cancel each other out: it is still a rock.

- **The simple rule:** the effects of all the equipment of a card add up.
- **The two sides:** a useless piece of equipment protects the rock from becoming mortal, but it also spoils a gift that its owner may want later.

## What is not this kind of joke

- **Healing for nothing.** A warrior with 0.5 health that receives a sword with only damage keeps 0.5. Going up to 1 would surprise the player too, but no rule explains it: it would look like a bug.
- **Hiding what happened.** The surprise is in the consequence, never in the information. The values of the cards are always seen, and so is what killed a card.

## Before closing a rule

When a rule can be closed in a safe way or in a funny way, ask the product owner, showing both with an example and with their pros and cons. These questions help to find the funny one:

1. What happens if the player does it to their own card, or to their own leader?
2. What happens if two pieces of equipment are combined, and in the other order?
3. What does the card lose when it gets better?
4. Can it be explained in one sentence to the player who has just suffered it?

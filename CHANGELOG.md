# Changelog

Newest first.

## 1.2.0 (2026-12-14), Hytale 0.8.1

- New in the effect format (1.3), from players' requests: particles can be placed on a hand, the held item or a bone. A particle entry may be an object: { "id": "FireSword", "on": "main_hand", "bone": "Handle" } sets the held weapon alight, and moves with it when the bearer swaps weapons. "on" is body (the default), main_hand or off_hand; "bone", "offset", "scale" and "color" are optional. The editor window has them under "Particles placed", and warns about a bone the player model doesn't have.
- New in the effect format (1.3): the "leech" part, lifesteal. Each time the bearer's attack damages another creature or player, it gets back a percent of the damage done (health by default, or another stat). "from" limits it to melee or to shots and throws; "max_per_hit" caps one hit. Overkill, blocked hits and an effect's own damage don't count. All leech adds up to a new server setting, the leech cap (50% of the damage by default). Leech isn't rated yet.
- Works on Hytale 0.8.1 (Update 8), as 1.1.1 did. The mod's manifest now requires CommandDeck 1.4.3 or later too, as 1.1.1's notes already said.
- For mod authors: "Making your own assets" links to guides for making your own particles, models and icons, which an effect names by id like the game's own.

## 1.1.1 (2026-12-12), Hytale 0.8.1

- Works on Hytale 0.8.1 (Update 8). This version doesn't load on 0.7.7; BuffEffects 1.1.0 stays the version for 0.7.7.
- Requires CommandDeck 1.4.3 or later, the first for 0.8.1.

## 1.1.0 (2026-12-06), Hytale 0.7.7

- New in the effect format (1.2): the "bonus" part. An effect can give its bearer a CommandDeck bonus, such as more of everything their kills and harvests drop. With "per_stack" it counts once per stack. In one stacking category only the effect that counts gives its bonus; between equally rated effects, such as two fortune potions, the larger bonus counts. It needs CommandDeck 1.4.1; on an older one the rest of the effect works. The editor window has it under "Bonuses".
- Requires CommandDeck 1.3.0 or later.
- Ratings come from CommandDeck, so every mod rates an effect the same way. They're shown in points on the shared power scale instead of steps (one step is about 97 points). Physical hits and physical damage over time rate lower than before, because the reference enemy resists some of them. Ratings are still shown only: no effect is switched off for its rating.
- The rating caps in the settings are in points too: 194 per effect and 291 in total. Values you changed are converted.
- Conditions on an effect (ends_when, message variants) can be about an NPC that carries it, not only a player.
- Fixed: removing an effect while its bearer was offline could leave them intangible or lit after a later effect of that kind ended. A maximum-health multiplier cleared by death could also stay, if another effect was kept through it.
- Fixed: the effects window could disconnect a player who opened another window right after typing in it.
- Fixed: on a server whose system language is Turkish, the effects window could save an effect's "ignore" rule misspelled.
- Fixed: stacks of one effect could count as one.
  - Regeneration and instant healing from stacks merged: three stacks of +1 a second gave +1, not +3. Two different effects with exactly the same regeneration merged too, and when one ended, the other's stopped.
  - Other parts merged when stacks were applied in quick succession, and again after a login or a respawn: three stacks of +10 maximum health gave +10. Multipliers of maximum health, stamina or mana weren't affected.

## 1.0.2 (2026-12-04), Hytale 0.7.7

- Fixed: an effect that ends by a condition (such as a holiday's spirit, which ends when the holiday does) could be refused the next time it was applied, until the server restarted. The condition is now checked afresh when the effect is applied.
- The owner of a singleplayer world counts as an operator for every /bfx command and the effects window, as with the game's own admin commands.
- A light part's radius may be 0, as almost every light in the game is: the colour carries the reach. A torch is #ba9 at radius 0.
- New in the effect format (1.1): "ends_on". An effect can end the moment its bearer attacks (["attack"]: a swing, a shot, a throw, a punch or a damaging ability such as a weapon's signature move, even one that misses; the attack itself goes ahead) or is hurt (["damaged"]). An intangible effect that ends on attack lets its bearer attack, so a ghost's first strike ends the ghost and lands. Mining, eating, blocking, abilities that deal no damage, and a signature move without the energy for it don't count as attacks. Older BuffEffects versions ignore the field, with a warning.
- The API is 1.1: the "ends_on" removal reason, and ApplyOptions.withWorldClock.
- The effect format and the API are published for mod authors in the source repository's format/ folder: every field, a JSON Schema, a minimal and a complete example, and API.md with code examples.

## 1.0.1 (2026-11-17), Hytale 0.7.7

- Fixed: a light part lit everything around the bearer to full brightness. Its colour now uses the game's own light scale (16 steps per channel), so a light reads like a torch. A colour may also be written as #RGB. For a torch-like glow use #ba9, the game's torch; brighter colours give a stronger, wider light.
- The server log names who applied an effect, and its source, when the effect ends. An effect that lasts until a time of day or for in-game days logs when it ends ("world day 2, 22:12"), and keeps that in the ledger beside the raw time.

## 1.0.0 (2026-11-08), Hytale 0.7.6

First release.
- A status-effect engine: timed or permanent effects on players and NPCs. Other mods apply, remove and cure effects through it; BuffEffects owns the timers, stacking and removal, and tells the mod when an effect ends.
- The effect format (buffeffects.effects): each mod ships its effects in a sidecar, Effects/<Group>_<Name>.effects.json, validated at load. A mistake refuses only that effect, naming the file, the effect and the field.
- Parts: stat maximums, instant heals, regeneration (broken by damage unless set otherwise), damage over time, a single hit through resistances, resistances, damage dealt, speed, movement locks, disabled actions, knockback, invulnerable, intangible (always with can't-attack), light, and messages on apply, refresh, wear-off, cure, removal, death and while active.
- Damage types: the game's own, plus shadow, holy, arcane, mind, sonic, disease and chaos, each with its own damage colour.
- Looks on Hytale: tints, particles, model effects, screen overlays, icons, sounds, animations, model changes, and a see-through look.
- The game's own effects, such as Burn, can be applied by id, and are described and rated like any other.
- Durations on run time: effects pause while a player is offline, survive a restart, and follow each effect's rule on death (clear, keep or restart).
- Reapplying: refresh, extend, stack or ignore. Stacking categories, where only the strongest counts. Cures by harmful, tag or effect.
- Caps, set by the server owner in Mod Settings Manager: resistance per damage type, invulnerable, stun and root durations with diminishing returns, and regeneration. The game's own effects applied by id pass unchanged.
- Power ratings, shown in the window and /bfx info. Information only in 1.0.
- Commands: /bfx (the window), list, info, show, apply, remove, cure, check (a dry run), help. Permissions: buffeffects.editor, apply, remove, cure, show.others, and a node per effect.
- The editor window: Effects, Editor, Active and Test tabs. Build an effect, save it to the server's default mod or as an override, test it on yourself, remove effects from the Active tab, and dry-run any effect.
- Server overrides replace or disable another mod's effect without editing it.
- For mod authors: the Java API (buffeffects.api) with apply, remove, cure, check, has, active, describe and events; callers can re-word an effect's messages per application. Every effect is registered as a Hytale effect named BFX_<mod id>_<id>, so NPC roles can name it.
- Requires Mod Settings Manager and CommandDeck 1.2.0 or later.

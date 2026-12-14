---
contract: buffeffects.effects
version: 1.3
status: stable
provider: BuffEffects
compatibility: minor-adds
---

# BuffEffects effect definitions (format 1.3)

BuffEffects is an engine for buffs, debuffs and other timed effects. **Any mod can define its own effects** by shipping one JSON file, an **effects sidecar**. With BuffEffects installed, your effects load at startup: players, quests, spells, kits and commands can apply them, and BuffEffects keeps their timers, stacks, caps and save data. Without BuffEffects installed, the file does nothing, and your mod runs as usual.

You don't need to write Java. The in-game editor (`/bfx editor`) builds effects and saves them in this same format.

## Files in this folder

| File | What it is |
| --- | --- |
| `README.md` | This document: every field, its type, default and limits. |
| `effects.schema.json` | JSON Schema (2020-12) for the format. Point your editor at it for completion and checks. |
| `minimal.effects.json` | The smallest effect that loads. |
| `example.effects.json` | A complete example: Halloween effects with stats, messages, looks, a see-through ghost and an early end. |

## Quick start

1. Copy `minimal.effects.json` into your mod at **`Effects/<Group>_<Name>.effects.json`**. On Hytale that's inside your mod's jar, beside `manifest.json`. `<Group>_<Name>` is your mod's id with `:` as `_`, so `Acme:Potions` ships `Effects/Acme_Potions.effects.json`.
2. Set `mod.id` to your mod's id, exactly as the game knows it.
3. Change the effect, and add more.
4. In your manifest, list BuffEffects as an **optional** dependency, never a required one, so your mod still loads without it. On Hytale: `"OptionalDependencies": { "Hledjolf:BuffEffects": ">=1.0.0" }`.
5. Start the server. BuffEffects logs one line per effect: loaded, or refused with the reason and a JSON Pointer to the field. `/bfx list <your mod id>` shows what loaded, and `/bfx info <effect>` shows its rating.

## The document

```json
{
  "format": "buffeffects.effects",
  "format_version": "1.0",
  "mod": { "id": "Acme:Potions", "name": "Acme Potions", "version": "1.0.0" },
  "effects": [ { "id": "swiftness", "...": "..." } ]
}
```

| Field | Type | Required | Meaning |
| --- | --- | --- | --- |
| `format` | string | yes | Always `"buffeffects.effects"`. |
| `format_version` | `"MAJOR.MINOR"` | yes | `"1.3"` (or an earlier `"1.x"`, for a file that uses nothing newer). A reader refuses a major version it doesn't know. It ignores fields from a newer minor version, with a warning. `"0.5"` reads as 1.0. |
| `mod.id` | string | yes | Your mod's id. It must be the mod that ships the file, or the whole file is refused (`mod_mismatch`). |
| `mod.name`, `mod.version` | string | no | Shown in messages and the editor. |
| `effects` | array | yes | Your effect definitions. |

**One file per mod.** Refusals are per effect: one bad effect doesn't stop the others loading, and a bad file never stops another mod's.

## Ids and references

- **An effect's `id`:** lower-case letters, digits, `_`, `.` and `-`, unique within your file.
- **Its full id is `<mod id>/<id>`:** `Acme:Potions/swiftness`. Inside your own file, use the short id. Anyone else, and you when naming another mod's effect, uses the full id.
- **The game's own content** (a stat, a damage cause or an effect only that game has) is written **`<game>:<the game's id>`**, outside a binding: `hytale:Burn`, `hytale:Immunity_Fire`. **Inside a binding** (see below), ids are the game's own, with no prefix.
- **A reference into a mod that isn't installed** makes only that reference dormant, with a log line. **A reference into an installed mod that doesn't have that id** is refused (`unknown_ref`).
- **In a CommandDeck condition**, an effect is `buffeffects:<full id>` (`buffeffects:Acme:Potions/swiftness`), or `hytale:<id>` for the game's own.

## An effect

```json
{
  "id": "spooked",
  "name": "Spooked",
  "description": "Something is watching you.",
  "harmful": true,
  "category": "Halloween",
  "duration": { "seconds": 30 },
  "reapply": "refresh",
  "parts": [ { "type": "speed", "multiplier": 0.8 } ],
  "bindings": { "hytale": { "icon": "UI/StatusEffects/Spooked.png" } }
}
```

| Field | Type | Required | Default | Meaning |
| --- | --- | --- | --- | --- |
| `id` | string | yes | | As above. |
| `name` | text | yes | | Shown everywhere the effect is. **Text** is plain text, or a lang key written `lang:<key>`. |
| `description` | text | no | | Shown in the editor and `/bfx info`. |
| `harmful` | boolean | no | `false` | A debuff. A cure for `harmful` removes it. |
| `category`, `tags` | string, string list | no | | For finding effects. Tags never grant anything. |
| `duration` | object | yes | | How long it lasts (below). |
| `reapply` | string | no | `refresh` | What happens when it's applied again (below). |
| `stacking` | object | no | | Stacks and stacking categories (below). |
| `parts` | list | yes | | What it does, in game-neutral terms (below). May be empty. |
| `bindings` | object | yes | | One entry per game the effect exists on (below). |
| `ends_when` | condition | no | | Ends the effect early when TRUE. |
| `ends_on` | string list | no | | **Since format 1.1.** Ends the effect when the bearer does one of these: `attack`, `damaged` (below). |
| `immune_if` | reference list | no | | Can't be applied while the target carries any of these. |
| `cure_tags` | string list | no | | Labels a cure can name: `["poison"]`. |
| `on_death` | string | no | `clear` | `clear`: death ends it. `keep`: it returns on respawn with the time that was left. `restart`: it returns with its full duration. |
| `caller_may_set` | object | no | duration only | What callers may change per application (below). |
| `power` | number | no | | A declared power rating, in steps (one step is about 97 points), for display. The rating BuffEffects works out itself is the one it uses. |
| `permission` | string | no | `buffeffects.apply.<mod id>.<id>` | The permission node a person needs to apply it. |

**Numbers:** at most 3 decimal places, within ±10^11. **Times** are in seconds, at most 3 decimals.

## Duration

**All times are game time.** A timed effect pauses while the game is paused, the player is logged out, or the creature's chunk is unloaded, whether the effect is good or bad.

| `duration` | Meaning |
| --- | --- |
| `{ "seconds": 30 }` | 30 seconds of play. |
| `{ "seconds": 0 }` | **Instant:** its one-time parts (`instant`, `hit`, `apply` messages, `on_apply` looks) happen, and it ends at once. Use it for bolts and instant heals. |
| `{ "infinite": true }` | Until it's removed, cured, ended by `ends_when`, or ended by death. |
| `{ "world": "dawn" }`, `"dusk"`, `"end_of_day"` | The in-game clock: it ends at that point in the world's day. Sleeping skips to it. |
| `{ "world_days": 3 }` | Three in-game days. |
| `{ "seconds": 600, "world": "dawn" }` | Whichever comes first. |

On a game with no in-game clock, a `world` duration is refused (`unsupported_part`).

## Applying again, and stacking

**`reapply`:** what happens when the target already has the effect.

| Value | Result |
| --- | --- |
| `refresh` | The timer restarts at the new duration, if that's longer than what's left. **A refresh never lowers strength:** a weaker application is refused (`weaker_than_active`). |
| `extend` | The new duration is added to what's left. A weaker application is refused, as with `refresh`. |
| `ignore` | The new application is refused (`already_active`). |
| `stack` | A new stack, with its own timer, up to `stacking.max_stacks`. Every stack counts. Past the maximum, the newest replaces the oldest. |

**`stacking`:**

```json
"stacking": { "category": "poison", "max_stacks": 3, "names": ["Queasy", "Poisoned", "Very poisoned"] }
```

| Field | Type | Meaning |
| --- | --- | --- |
| `category` | string | **Effects in one category don't add up:** only the strongest counts. The others wait, with their timers still running, and take over when it ends. Categories are shared between mods, so two mods' `poison` effects don't stack. |
| `max_stacks` | integer ≥ 1 | Required with `reapply: "stack"`, and only then. |
| `names` | text list | Optional, with `stack`: a display name per stack count, as many as `max_stacks`. Without it, the name is "<name> ×<n>". |

**Exclusive slots:** some parts can be held by only one effect at a time. A `shape` (model change) belongs to the first effect to claim it, and the others wait. A `light` goes to the largest radius; on a tie, the one applied first stays. An effect whose part is waiting is still active.

## Parts

Parts are what an effect *does*, in neutral terms that each game's adapter turns into that game's mechanics. Every part has a `type`. It may also have `required` (default `true`): if a game can't do a required part, the effect is refused on that game. With `"required": false`, the part is dropped there, the effect works without it, and the drop is logged.

### Stats and healing

| Type | Fields | Meaning |
| --- | --- | --- |
| `stat` | `stat`, `op` (`add` or `multiply`), `amount` | Changes a stat's **maximum** while active. `{ "type": "stat", "stat": "health", "op": "add", "amount": 20 }` gives 20 more maximum health. Current health doesn't go up with it. |
| `instant` | `stat`, `amount`, `unit` (`absolute` or `percent`) | Once, when applied. A positive amount heals or restores; a negative one drains. `percent` is a share of the stat's range: a full heal is `percent` 100. |
| `regen` | `stat`, `amount`, `unit`, `interval` (seconds), `breaks_on_hit` (default `true`) | Each interval while active. **The first comes one interval after it's applied:** for "heal now, then keep healing", add an `instant` too. With `breaks_on_hit: true`, damage stops the regeneration but not the rest of the effect. |

**Stats:** `health`, `stamina`, `mana`, or a game's own stat as `hytale:<stat>`.

**Several `multiply` parts on one stat add their bonuses:** ×1.5 and ×1.5 give ×2.0, not ×2.25. Additions apply first: `(base + Σ add) × (1 + Σ (multiplier − 1))`.

### Damage

| Type | Fields | Meaning |
| --- | --- | --- |
| `damage_over_time` | `cause`, `amount`, `interval` | Damage each interval while active, the first one interval after applying. Whoever applied it gets the credit for a kill. |
| `resist` | `cause`, `amount` | A fraction: `0.3` is 30% less damage of that cause, `-0.15` is 15% more, `1.0` is immunity. Above 1.0 (absorbing damage) is refused on Hytale (`absorb_not_supported`). |
| `outgoing` | `cause`, `multiplier` | Damage the bearer deals: `1.25` is 25% more, `0.75` is 25% less. |
| `hit` | `cause`, `amount` | **Damage once, when applied,** through the target's resistances, with kill credit. A bolt spell is one `hit` with `duration: { "seconds": 0 }`. A hit from another player follows the world's PvP setting. |

**Damage causes:**
- **Leaves:** `slashing`, `bludgeoning`, `crush`, `projectile`, `fire`, `ice`, `lightning`, `poison`, `earth`, `water`, `wind`, `fall`, `drowning`, `suffocation`, `environmental`, `shadow`, `holy`, `arcane`, `mind`, `sonic`, `disease`, `chaos`.
- **Parents:** `physical` (slashing, bludgeoning and crush) and `elemental` (earth, fire, ice, lightning, poison, water and wind). Naming a parent means all its leaves.

**You don't declare causes.** The list is BuffEffects', so every mod's `shadow` is the same `shadow`. Where the game lacks one (Hytale has no shadow or holy damage), BuffEffects registers it. A cause only one game has is written as a game id (`hytale:<cause>`). To propose a new neutral cause, open an issue.

### Movement and actions

| Type | Fields | Meaning |
| --- | --- | --- |
| `speed` | `multiplier` | Horizontal speed: `0.5` is half speed. |
| `lock_movement` | any of `all`, `jump`, `sprint`, `crouch`: `true` | Disables those movements. Hytale can't lock crouching, so `crouch` is refused there unless the part is `required: false`. |
| `disable_actions` | `actions`: a list of `attack`, `secondary`, `ability1`, `ability2`, `ability3`, `use`, `dodge`, `pickup` | Disables those actions. |
| `knockback` | `multiplier` | Knockback taken: `0` is none. |

### States

| Type | Fields | Meaning |
| --- | --- | --- |
| `invulnerable` | | Takes no damage. |
| `intangible` | | Passes through creatures, and isn't seen or hurt by them. It always comes with `disable_actions` for attacks and abilities, added by BuffEffects, so it's a way out of trouble, not a way to fight. With `"ends_on": ["attack"]`, attacking is allowed instead, and the first attack ends the effect. |
| `light` | `color`, `radius` (0 to 15 blocks) | The bearer glows. **The colour is also the brightness,** 16 levels per channel: `#RGB` gives each channel 0 to 15 directly, and `#RRGGBB` is converted (`#FFD966` is the same as `#FC6`). A torch is `#BA9` at radius 0. A dimmer colour is a dimmer light. |

### Bonuses

**Since format 1.2.** For effects such as a fortune potion: while the effect is active, its bearer gets a bonus that CommandDeck adds up with everyone else's.

| Type | Fields | Meaning |
| --- | --- | --- |
| `bonus` | `kind`, `value` (-10 to 10), `scope` (optional), `per_stack` (default `false`) | Adds `value` to a bonus kind. `{ "type": "bonus", "kind": "core:loot_quantity", "value": 0.25 }` gives about 25% more of everything the bearer's kills and harvests drop. A negative value is a curse. |

- **Kinds:** `core:loot_quantity` (more of each drop), `core:loot_extra_roll` (0.5 is half an extra roll of the drop list, on average), or a kind another mod registers with CommandDeck. A kind nobody has registered does nothing.
- **CommandDeck adds bonuses up, then flattens and caps them:** +25% by itself comes to about +22%, and drops are at most doubled unless the server owner allows more. Operators can see a player's bonuses with `/deck bonus <player> core:loot_quantity`.
- **Like doesn't add to like:** in one stacking `category`, only the effect that counts gives its bonus. Others wait, as for every other part, and bring nothing until it ends. Between effects that rate the same, such as two fortune potions, the larger bonus counts, and a `per_stack` bonus counts all its stacks for that. Two `bonus` parts of one kind in one effect don't add up either. Effects in different categories, or with none, add up.
- **`per_stack: true`** counts the bonus once for each stack, and needs `reapply: "stack"`. +10% per stack with `max_stacks` 3 gives +10%, +20% and +30%. Without it, three stacks give what one does.
- **`scope`** limits it to some questions: `"scope": { "source_kind": ["mob"] }` is for creatures' drops only. The loot kinds know `source_kind` (`block`, `mob`, `container`, `list`), `source`, `list`, `route` and `source_tags`, and `core:loot_quantity` also `item` and `item_tags`.
- **Strength doesn't scale it,** and it doesn't count in the effect's rating. For a stronger version, define another effect in the same category.
- **It needs CommandDeck 1.4.1.** On an older one the effect loads with the warning `bonus_unavailable`, and works without its bonus.

### Combat

**Since format 1.3.**

| Type | Fields | Meaning |
| --- | --- | --- |
| `leech` | `percent` (1 to 100), `stat` (default `health`), `from` (`melee`, `ranged` or `any`; default `any`), `max_per_hit` (optional) | **Lifesteal.** Each time the bearer's attack damages another creature or player, the bearer gets back `percent` of the damage done, in `stat`. |

```json
{ "type": "leech", "percent": 15 }
{ "type": "leech", "percent": 25, "from": "melee", "max_per_hit": 6 }
{ "type": "leech", "percent": 10, "stat": "stamina", "from": "ranged" }
```

- **The damage counted is what the target really lost:** after armour and resistances, and no more than the health it had left. Overkill leeches nothing, and so does a hit that did nothing: blocked, stopped because PvP is off, or on an invulnerable target.
- **Attacks only:** a swing, a punch, a shot, a throw, or a weapon's ability. `from: "ranged"` counts shots and throws, and `"melee"` everything else. **An effect's own damage never counts:** a `hit` part, damage over time, or the game's burning. So leech can't feed on itself.
- **`stat`** is any stat with a maximum (`health`, `stamina`, `mana`, or a game's own); the gain stops at its maximum.
- **Strength scales `percent`.** `max_per_hit` is the most this part restores from one hit, whatever the strength.
- **Leech parts add up,** across all the bearer's effects, to the **server's leech cap: 50% of the damage by default** (a setting). In one stacking `category`, an effect that's held back gives no leech, as for every other part.
- **Players and NPCs** both leech.
- **Not rated** (there's no rule for it yet): an effect that's only leech shows as unrated, with the reason `no rule for leech`, and loads as usual. The leech cap is what bounds it.

`behavior` (fear, pacify and the like) is reserved for a later version and refused for now (`not_yet`).

### Messages

A message is a part, so an effect can say things at the moments that matter.

```json
{ "type": "message", "when": "apply",  "to": "self",   "text": "You feel lighter than air." }
{ "type": "message", "when": "expire", "to": "self",   "text": "Your feet find the ground again." }
{ "type": "message", "when": "apply",  "to": "nearby", "radius": 16, "text": "{name} fades from sight." }
{ "type": "message", "when": "every",  "every": 20,    "to": "self", "pick": ["A cold breath on your neck.", "Whispers, just out of hearing."] }
```

| Field | Required | Meaning |
| --- | --- | --- |
| `when` | yes | `apply`: newly applied. `refresh`: applied again (refresh, extend or a new stack). `expire`: its time ran out. `cure`: cured. `remove`: any other ending. `death`: cleared by death. `every`: repeatedly while active. |
| `every` | with `every` | Seconds between messages. The first comes one interval after applying. |
| `to` | no (`self`) | `self` (the bearer), `actor` (whoever applied it, if a player), or `nearby` (players within `radius`). |
| `radius` | no | Blocks, for `nearby`. Default: the server's setting (24). |
| `text` or `pick` | one | One line, or a list to choose from at random (never the same twice in a row). |
| `channel` | no | `chat`. Others are reserved. |
| `sense` | no | For narration: `taste`, `smell`, `sound`, `sight`, `touch` or `feeling`. |
| `variants` | no | A list of `{ "if": <condition>, "text" or "pick" }`. The first whose condition is TRUE is used, else the part's own text. |
| `once` | no | `true`: only the first time this bearer ever gets the effect. |

- **Placeholders:** `{name}` (the bearer), `{actor}` (whoever applied it, or "something"), `{effect}` (its name), `{time}` (time left), `{stacks}`.
- **One message part per `when` and `to`:** a second is refused (`duplicate_message`).
- **An effect with no `expire` message** gets a generic wear-off line ("Spooked has worn off."), unless the server turns that off.
- **Callers can re-word messages** for one application. A spell or a quest can give your effect its own wording, without a new effect.

## Bindings: the game layer

Parts are the same on every game. **Bindings** are per game: icons, looks, models and the game's own effects, in that game's own ids.

```json
"bindings": {
  "hytale": {
    "icon": "UI/StatusEffects/Ghost.png",
    "look": {
      "while_active": { "tint_top": "#6FC4FF", "tint_bottom": "#BFE6FF", "see_through": 0.9, "animation": "FlyIdle" },
      "on_apply": { "sound": "SFX_Ghost_Whoosh" }
    }
  }
}
```

- **An effect with no binding for a game is dormant on that game:** it loads, and is refused when applied (`dormant`). `"hytale": {}` is a valid binding: the parts, with no looks.
- **Binding fields:**

| Field | Meaning |
| --- | --- |
| `icon` | The status icon. **No icon, no status icon:** the effect still works. |
| `look.while_active` | `tint_top`, `tint_bottom` (`#RRGGBB`), `particles` (a list: see **Placing particles**, below), `model_vfx`, `screen_effect`, `animation` (a looping pose), `see_through` (0 to 1: `0.9` is 90% see-through). |
| `look.on_apply`, `look.on_remove` | `animation`, `sound`, `particles` (placed the same way). |
| `shape` | Replaces the bearer's model while active (the model slot). |
| `native` | The game's own effects, applied alongside: `["Burn"]`. They're checked against the caps as part of your effect. |
| `parts` | Extra parts for this game only, such as resisting a cause only this game has. |
| `ends_when` | Replaces the effect's `ends_when` on this game. |

### Placing particles

**Since format 1.3.** Each entry in a `particles` list is either a particle system id (a string: around the whole body, as before) or an object that places it:

| Field | Meaning |
| --- | --- |
| `id` | The particle system. Required. |
| `on` | `body` (the default: the bearer's model), `main_hand` (the item it holds), or `off_hand` (the item in its other hand). |
| `bone` | Optional. A node of that model: on `body`, one of the bearer's bones (below); on a hand, a node of the item's model, such as a sword's `Handle`. |
| `offset` | Optional. `[x, y, z]` in blocks, from that node. |
| `scale` | Optional. A size multiplier: `0.5` is half size. |
| `color` | Optional. `#RRGGBB`, for particles that take a colour. |

**A flaming sword** (the game's own flame longsword uses this one), and **sparkles around both hands:**

```json
"look": { "while_active": { "particles": [
  { "id": "FireSword", "on": "main_hand", "bone": "Handle", "offset": [1, 0, 0] }
] } }
```

```json
"look": { "while_active": { "particles": [
  { "id": "GreenOrbTrail", "bone": "R-Hand" },
  { "id": "GreenOrbTrail", "bone": "L-Hand" }
] } }
```

- **The particles follow the item, not the effect:** swap weapons and the fire moves to the new one. With nothing in that hand, nothing shows, and nothing is refused.
- **The Hytale player model's bones** (0.8.1): `Pelvis`, `Belly`, `Chest`, `Head`, `Neck`, `Back-Attachment`, and on each side (`R-` and `L-`) `Shoulder`, `Arm`, `Forearm`, `Hand`, `Thigh`, `Calf` and `Foot`. A held item hangs from `R-Attachment`, and the off hand's from `L-Attachment`.
- **A bone the model doesn't have** puts the particles at the bearer's feet. It isn't refused, because models differ (an NPC has its own bones); the editor warns about a bone the player model doesn't have.
- Particles are looks: they don't count in a rating. Older BuffEffects versions refuse an effect whose `particles` has an object.

**Give every effect something to see.** An effect that's only chat messages, with no icon and no look, doesn't feel like an effect to the player: a playtester couldn't tell one was on. Give it an `icon`, a look, or both.

**Tips for Hytale:**
- **Tints must be saturated to show.** Pale tints like `#E8F4FF` don't appear in game.
- **`see_through` can't be combined with `model_vfx`.** The effect is refused (`invalid`).
- **A looping `animation`** is stopped when BuffEffects ends the effect. If something else clears every effect at once, the pose can stay until the player rejoins.
- **Asset names:** each effect becomes a Hytale `EntityEffect` named `BFX_<mod id>_<id>`, with anything other than letters, digits and `_` turned into `_`. So `Acme:Potions/swiftness` is `BFX_Acme_Potions_swiftness`. The name is stable, so **NPC roles can name it** (for example, an `EntityEffect` sensor filter that attacks only marked players). An effect with a strength range gets one asset per strength, suffixed `__s<n>`. Roles should name an effect with a fixed strength.
- **The status timer** shows against the effect's default duration, even when a caller sets another. The time itself is right.

## Ending early, immunity and cures

- **`ends_when`** is a CommandDeck condition. CommandDeck's condition documentation lists the types, and any mod can add its own. Its subject is the bearer. **TRUE ends the effect; UNKNOWN doesn't.** It's checked when the effect is applied (TRUE refuses it, `ends_when_true`), when the bearer comes back online, every 5 seconds while active, and at once where the game checks it natively. Example: ends in water: `"ends_when": { "type": "in_fluid", "fluid": ["core:water"] }`.
  - In a condition, `{self}` and `{bearer}` are the bearer, and `{caster}` is whoever applied it.
  - Without CommandDeck, the effect loads with a warning, and doesn't end early.
- **`ends_on`** (since format 1.1): `["attack"]` ends the effect when the bearer starts an attack (a swing, a shot, a throw, a punch, or an ability that can deal damage, such as a weapon's signature move), whether or not it lands. Mining, eating, placing, a shield's guard, abilities that deal no damage, and a signature move without the energy for it don't count. The effect ends first, and the attack goes ahead normally. `["damaged"]` ends it when the bearer takes damage. An older BuffEffects ignores `ends_on`, with a warning.
- **`immune_if`:** `["hytale:Immunity_Fire", "Acme:Potions/fireproof"]`. While the target carries any of them, applying this effect is refused (`immune`).
- **Cures** remove every active effect that matches: `harmful` (every harmful effect), a tag in `cure_tags`, or a named effect. What does the curing (a potion, a shrine, a quest) belongs to the mod that calls it.

## What callers may change

```json
"caller_may_set": { "duration": { "min": 5, "max": 300 }, "strength": { "min": 0.5, "max": 2.0 } }
```

- **`duration`:** a caller may ask for another duration within these bounds. The default bounds are the effect's own duration, so callers can't change it unless you allow them to.
- **`strength`:** a caller may scale every amount in `stat`, `instant`, `regen`, `damage_over_time`, `resist`, `outgoing` and `hit` by a factor within the bounds. Without `strength`, the effect has a fixed strength.
- **Outside the bounds, the application is refused** (`out_of_bounds`), never quietly clamped.
- **Nothing else** can be changed per application, apart from message wording.

## Power, caps and permissions

**Every effect is rated** when it loads, in **points** on a shared power scale (a factor of 1.25 is about 97 points), at the strongest a caller may ask for (the top of its `strength` range, at its longest duration). The rating comes from the ecosystem's combat power method. It's shown in the editor, in `/bfx info`, and in the log. Looks, icons and messages are free: an effect that's only those is **cosmetic**, and always rates 0.

- **Harmful effects are rated by what they're worth to whoever applies them,** so a debuff rates positive.
- **Caps apply to every application, from any mod.** In 1.0:
  - at most 90% resistance to any cause;
  - invulnerable at most 5 s, then 30 s before it can be applied again;
  - stuns (attacks disabled) at most 3 s, and roots (all movement locked) at most 5 s, both with diminishing returns;
  - regeneration below what the area deals.

  A capped application is refused, never trimmed, with the cap named (`capped:<cap>`). Server operators can change the caps in Mod Settings Manager, but never below the game's own limits.
- **Above the power curve:** an effect rated above the curve (194 points) is logged (`above_curve`), and stays on. A later version may switch such effects off ("excessive") until the server operator opts in to them, or to your whole mod. Keep reward effects modest, and check the log.
- **The game's own effects**, applied by their own id (`hytale:Stun`), pass the caps at their own duration. An effect of yours that includes one in `native` is capped like any other.
- **Permissions:** a person applying your effect (with `/bfx apply`, or through a gift mod) needs its `permission` node. Operators, and the owner of a singleplayer world, have every node. A mod applying it from code is limited by the caps and the power check instead.

## Server overrides

A server operator can change or switch off your effect without editing your mod, in `ecosystem/overrides/<your mod id as a folder name>/buffeffects.effects.json`:

```json
{
  "format": "buffeffects.effects", "format_version": "1.0",
  "mod": { "id": "Acme:Potions" },
  "overrides": [
    { "id": "swiftness", "disabled": true, "based_on": "1.0.0" },
    { "effect": { "id": "spooked", "...": "a complete effect" }, "based_on": "1.0.0" }
  ]
}
```

An override replaces an effect or disables it, by id. It can't add new ids under your mod's name. `based_on` records which release of your mod it was written against, and BuffEffects warns when your release has changed that effect since.

**Effects made in the editor** and not saved into a mod go into the server's own `default` mod (`ecosystem/default/buffeffects.effects.json`, ids `default/<id>`). The editor can write straight into your mod when its source folder is set up as a development folder.

## Refusals when loading

| Code | Meaning |
| --- | --- |
| `invalid` | The JSON doesn't match the format. The message gives a JSON Pointer. |
| `mod_mismatch` | `mod.id` isn't the mod that ships the file. |
| `duplicate_id` | Two effects with one id. |
| `duplicate_message` | Two `message` parts with the same `when` and `to`. |
| `unknown_ref` | Names an effect that an installed mod doesn't have. |
| `unknown_game_id` | The game has no such stat, cause or effect. |
| `unsupported_part` | A required part, or a `world` duration, that this game can't do. |
| `absorb_not_supported` | `resist` above 1.0 on a game without absorption. |
| `asset_name_clash` | Two effects map to the same game asset name. |
| `not_yet` | A reserved part (`behavior`). |
| `no_binding` (logged) | No binding for this game: dormant here. |
| `above_curve` (logged) | Above the power curve: shown only. A later version may switch it off until an operator opts in (`excessive`). |
| `bonus_unavailable` (warning) | The effect has a `bonus`, and CommandDeck is older than 1.4.1. The rest of the effect works. |
| `bonus_refused` (warning) | CommandDeck refused a bonus rule; the message says why. The rest of the effect works. |
| `based_on_changed` (warning) | An override written against an older release. |

## Versions

The format is `buffeffects.effects`, version **1.3**, stable. Changes are **minor additions only**: a new optional field, part type, damage cause or refusal code. Files written for 1.0 keep loading. Anything that would break them would be version 2.0.

- **1.0:** the format as first released.
- **1.1:** `ends_on`, and a `light` radius of 0. An older BuffEffects ignores `ends_on`, with a warning, and refuses a radius of 0.
- **1.2** (BuffEffects 1.1): the `bonus` part. An older BuffEffects refuses an effect that has one.
- **1.3** (BuffEffects 1.2): the `leech` part, and particles placed on a hand, the held item or a bone. An older BuffEffects refuses an effect that uses either.

**Reserved for later versions:** summon templates (`summons`), `behavior` parts, triggers when an effect ends or its bearer is hit, linked amounts (heal the caster a share of the damage a spell dealt; `leech` covers the bearer's own attacks), and other message channels.

## Using effects from code

Mods that apply, remove or cure effects from Java use BuffEffects' API, the `buffeffects.api` package (`core/src/main/java/buffeffects/api/` in this repository). **`API.md` in this folder** explains it: applying, removing, curing, asking, events, threads and refusal codes. Get it with `BuffEffectsApi.forCaller("<your mod id>")`, which is `null` when BuffEffects isn't installed. You don't need it to *define* effects: this sidecar is enough, and other mods (quests, spells, gift kits) can apply your effects by their full id.

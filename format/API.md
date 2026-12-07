---
contract: buffeffects.api
version: 1.1
status: stable
provider: BuffEffects
compatibility: minor-adds
---

# BuffEffects API for mod authors (1.1)

**You don't need this to make effects.** An effects sidecar (`README.md` in this folder) defines effects, and other mods can apply them by id. This document is for mods that **apply, remove, cure or watch effects from Java code**: a quest that rewards a blessing, a spell that casts a curse, a shrine that cures poison.

The API is the `buffeffects.api` package (`core/src/main/java/buffeffects/api/` in this repository). It names no game classes, so the same calls work on every Java game BuffEffects supports. Hytale is the first.

## Rules for callers

- **BuffEffects is an optional dependency.** Your mod must still load and run without it, just without effects.
- **BuffEffects owns every timer.** Don't keep your own: listen for the `REMOVED` event.
- **Effects are named by reference:** a full id, `<mod id>/<id>` (`Acme:Potions/swiftness`), or the game's own effect, `hytale:<id>` (`hytale:Burn`).
- **Targets, actors and persons are id strings.** On Hytale, that's an entity's UUID (`UUID.toString()`), a player's included.
- **Every call is logged** with the caller, the target, the effect, the result and the source.

## Setting up (Hytale)

1. **Declare BuffEffects as optional** in `manifest.json`: `"OptionalDependencies": { "Hledjolf:BuffEffects": ">=1.0.0" }`. Never under `Dependencies`.
2. **Compile against BuffEffects' jar as `compileOnly`.** Never bundle it.
3. **Keep every reference to `buffeffects.api` in one class of your own,** and only touch that class after checking that BuffEffects is loaded (or catch `NoClassDefFoundError` once, at setup).
4. **Get the API, bound to your mod:**

```java
BuffEffects bfx = BuffEffectsApi.forCaller("Acme:Quests");   // your own mod id, Group:Name
if (bfx == null) { /* BuffEffects isn't installed, or hasn't started yet: carry on without effects */ }
```

The instance knows who you are: that's how BuffEffects logs the caller, limits `remove` and `cure` to what you applied, and sends you your own refusals.

## Applying an effect

```java
ApplyResult r = bfx.apply(playerId, "Acme:Potions/swiftness",
        ApplyOptions.none().withDuration(120).withStrength(1.5).withSource("quest:lost-cat/reward"));
if (!r.applied()) log("Not applied: " + r.code() + " " + r.message());
```

**Options** (all optional):

| Option | Meaning |
| --- | --- |
| `withDuration(seconds)`, or `withInfinite()` | Must be within the effect's `caller_may_set.duration`. Outside it, the call is refused (`out_of_bounds`), never clamped. Without it, the effect's own duration, or the game's for `hytale:` effects. |
| `withStrength(factor)` | Within `caller_may_set.strength`. Default 1. |
| `withSource(id)` | **Your own id** for what caused it: a kit, a quest step, a spell, an item. Up to 120 characters. Lets you remove "everything this ring gave" later. |
| `withActor(id)` | The entity that caused it (the caster, the healer). It gets kill credit, and messages can name it. |
| `asPerson(playerId)` | Apply on behalf of a player, who then needs the effect's permission node. Without it, it's a **server call**, limited by the caps instead. |
| `suppressingOnApply()` | Skip the effect's apply looks and messages this once, when your own impact effect plays instead. |
| `withMessages(List.of(...))` | **Re-word the effect's messages** for this application: `MessageText.of("apply", "Frost creeps into your joints.")`, or silence one with `MessageText.silence("expire", "self")`. Kept with the application, so later messages use them too. |
| `withWorldClock(point)` | For effects that end on the in-game clock: another end point (`dawn`), if the effect allows it. |

**`ApplyResult`:**
- **applied:** the `applicationId` (stable for the application's life, across restarts too), the duration and strength actually used, any parts dropped on this game, and `how`: `NEW`, `REFRESHED`, `EXTENDED` or `STACKED`;
- **refused:** `applied` is `false`, with a `code` and a `message`. Nothing changes on the target.

**`check(...)`** takes the same arguments and gives the same result **without applying anything**: use it to preview a reward or a kit. The target may be `null`, to check only what doesn't depend on one.

### Refusal codes

| Code | Meaning |
| --- | --- |
| `unknown_effect` | No such effect is loaded. |
| `dormant` | The effect has no binding for this game, or needs a mod that isn't installed. |
| `disabled` | The server switched it off. |
| `excessive` | Above the power curve, and the server hasn't opted in. Not given yet: ratings are only shown. |
| `no_permission` | The `asPerson` player lacks the effect's permission node. |
| `immune` | The target carries an effect that blocks this one. |
| `ends_when_true` | The effect's own end condition is already true for this target. |
| `out_of_bounds` | Duration or strength outside what the effect allows. |
| `already_active` | The effect refuses re-application, and it's on the target already. |
| `weaker_than_active` | A stronger application of it is already active. |
| `capped:<cap>` | A cap would be broken, such as `capped:resist.fire` or `capped:flag.stun`. **Nothing is trimmed silently:** you decide what to do (report it, refund a spell). |
| `target_not_loaded` | The target isn't in a loaded world. |
| `unsupported_target` | This game can't carry effects on that kind of target. |

**Treat a code you don't know as a refusal.** New codes may be added.

## Removing and curing

```java
bfx.remove(playerId, Selector.source("item:ring-of-haste-7f3a"));   // everything your ring gave
bfx.remove(playerId, Selector.mine());                              // everything your mod gave
bfx.cure(playerId, CureRequest.tagged("poison"));                    // every effect with cure_tags "poison"
```

- **`Selector`:** one application (`application(id)`), one effect from every source (`effect(ref)`), one of your source ids (`source(id)`), or everything you applied (`mine()`). A source id is yours alone: you can't remove another mod's applications by its source.
- **`CureRequest`:** every harmful effect (`harmfulOnes()`), by tag (`tagged(...)`), or named effects (`of(...)`). With `asPerson`, the player needs the cure permission, or the cure is limited to what you applied.
- **The result** lists what was removed. Removing something already gone isn't an error: the list is just empty.

## Asking

| Call | Returns |
| --- | --- |
| `active(target)` | Every application on the target: the effect, its display name, the time left, stacks, strength, source, caller, actor, and whether it's waiting (dormant) or paused. |
| `has(target, effect, sourceId)` | `true` or `false`, or `null` when the target isn't loaded. `sourceId` may be `null`. |
| `stacks(target, effect)` | The stack count, 0 if none. |
| `describe(effect)` | The effect as loaded (after server overrides): its mod, name, harmful or not, the games it exists on, its power rating and flags, and whether it's active, dormant, excessive or disabled. `null` if not loaded. The game's own effects are described too. |
| `list(filter)` | Effect ids, by mod, category, tag, harmful, cosmetic, or "usable on this game". |

## Events

```java
String sub = bfx.subscribe(new EventFilter(null, null, Set.of("quest:lost-cat/curse")), event -> {
    if (event.type() == BfxEvent.Type.REMOVED) questStepDone(event.target(), event.detail());   // detail: the reason
});
```

| Event | When | `detail` |
| --- | --- | --- |
| `APPLIED` | Applied, refreshed, extended or stacked | `new`, `refreshed`, `extended` or `stacked` |
| `REMOVED` | Ended, for any reason | The reason, below |
| `REFUSED` | One of **your** applies was refused | The code |
| `PAUSED`, `RESUMED` | The target logged out or was unloaded, then came back | |
| `SLOT_CHANGED` | A waiting part took a freed slot, or lost one | |

**Removal reasons:** `removed` (by a caller), `cured`, `expired`, `ends_when`, `ends_on` (the bearer attacked, or was damaged), `death`, `replaced` (a stack pushed out), `disabled` (the server switched it off), `unloaded_effect` (its mod was removed), `interrupted` (a regeneration stopped by damage; the rest of the effect stays). **Treat a reason you don't know as `removed`.**

Events arrive **after** the change; a listener can't veto it. Filter by effect, target or your own source ids. `unsubscribe(sub)` stops them.

## Threads

- **Every method is safe from any thread.** Calls are short.
- **Work that touches the game is done on the target's world thread,** in order. `apply` returns once BuffEffects has recorded the application; the game shows it within a tick.
- **Events are delivered on the target's world thread.** Don't block in a listener. You may call the API from one.

## What BuffEffects keeps for you

- **Saves:** every application survives a restart, with its time left and the same `applicationId`.
- **Offline and unloaded targets:** their effects pause, and resume when they're back.
- **Death:** each effect follows its own `on_death` rule (cleared, kept, or restarted). An effect cleared by death is `REMOVED` with reason `death`.

## Versions

- `bfx.apiVersion()` gives the version, `"1.1"`. **Version 1.1 adds** the `ends_on` removal reason.
- **Changes are minor additions only:** a new option, call, event, removal reason or refusal code. Code written for 1.0 keeps working. Check `apiVersion()` before using anything newer than 1.0, and declare it in your release notes.

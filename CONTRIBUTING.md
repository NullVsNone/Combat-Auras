# Contributing

Bug reports and pull requests are welcome. Please use the issue templates; for timer problems the chat message
and what you expected matter most.

## Before opening a pull request
1. `./gradlew build` passes (Java 11).
2. New behaviour has a unit test. Trackers are tested headless through `FakeClient` (see `src/test`).
3. Each setting is in one place. Everything about a single warning (on/off, thresholds, conditions, notification, look)
   goes in the side panel's Warnings tab: a `hidden` config item with a row in `settings/WarningSettings`, and
   `WarningSettingsTest` checks that every hidden item is there. The look warnings share is the *Default* visual style.
   The settings page only holds what applies to more than one warning.
4. No reflection, threads, file or network IO in plugin code (Plugin Hub rules).
5. Update `CHANGELOG.md`. Keep `README.md` for players; technical details go in `docs/` or here.

## Adding content

Each tracked thing is defined once:

- **Spell / warning / reminder family / potion family**: an enum entry (`CombatSpell`, `StatusEffect`, `ReminderFamily`, `PotionFamily`), its config items, and one row in `settings/Bindings`. Give a spell or warning a `StyleUse` entry and a row in `settings/WarningSettings` too, so it shows in the side panel. Tests fail if any entry has no binding.
- **Potion, boost or food**: a name rule in `PotionItems` (timed potions and boosts) or `FoodCooldownTracker.classify` (eat / drink timers). `ConsumableCatalog` caches the result per item id and logs unrecognised dosed potions at debug level.
- **New behaviour**: a `@Singleton` module bound in the plugin's `configure()`, plus one line in the matching event handler. The plugin is display only: read menu clicks, but never add, reorder, deprioritize or consume menu entries.

## Threading contract

- **Client thread:** every RuneLite game event (game tick, varbits, hitsplats, menu clicks, chat) and
  overlay rendering. All tracker state is owned by this thread.
- **Swing thread:** the side panel, `ConfigChanged` and `PluginChanged`. The handler only swaps the immutable settings snapshot
  (behind a `volatile` reference) and hands everything else (cache clears, debug timers, simulated combat) to the
  client thread with `ClientThread.invokeLater`.
- **Any thread:** `PluginMessage` runs on whichever thread the sending plugin posted from. The handler only reads the
  message, then triggers it with `ClientThread.invoke`. Its format is public ([docs/PLUGIN-MESSAGES.md](docs/PLUGIN-MESSAGES.md#for-plugin-developers)):
  add optional keys if needed, but never rename or repurpose existing ones.
- **Custom messages:** the side panel edits `CustomMessages`, which saves them as JSON and publishes an immutable list
  of `MessageTrigger`s (behind a `volatile` reference) for the client thread. The JSON field names are a saved format:
  add new ones with a default, never rename or repurpose one.
- **Visual styles:** the same, with `VisualStyles` and an immutable `StyleSet`, which `SettingsSnapshot` includes. The
  default style always exists and has ID 0. The `StyleUse` names are saved too.
- **Exports:** `Sharing` reuses those two JSON formats. Its text comes from strangers, so everything read goes through
  `sanitize()`, and names through `DisplayName` (Swing draws a label starting with `<html>` as a web page).
- **Per game tick:** trackers update first, then the reminder pipeline, then the status overlay's sampled values,
  then notifications. Render code only reads what the tick produced plus time-based fades.


## After a game update
Most data comes from RuneLite's generated `gameval` constants, so renamed or removed IDs fail compilation rather
than misbehaving silently. Check in this order:
1. `./gradlew build` against the new RuneLite release; fix any missing `VarbitID` / `VarPlayerID` / `ItemID` names.
2. New potions or food: run with debug logging and look for `Unrecognised potion` lines from `ConsumableCatalog`;
   add a rule in `PotionItems` or `FoodCooldownTracker.classify`.
3. Chat-driven timers (thrall, Mark of Darkness, Ward, Shadow Veil): compare the
   message constants in the trackers with the game's wording.
4. Spell durations and cooldowns: compare with RuneLite's Timers & Buffs plugin.

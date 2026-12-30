# Changelog

All notable changes to Combat Auras. Dates are UTC.

## Unreleased

### Removed

- Everything that changed what a click does: *Recast protection* on spells, *Re-dose protection* on potions and the *Menaphite divine guard*, with their settings. The plugin now only displays things; left-clicks on spells and potions are exactly the game's own.
- The PvP freeze warning.
- The Vengeance Other tracker.
- *Apply preset*.
- The *Debug preview* checkbox in every section, and *Preview intensity*. Each warning has a *Preview* button in the side panel instead.
- *Shared screen glow*, *Shared shower icons*, *Shared spellbook glow*, *Glow spec orb* and the idle *Auto-hide* switch, which another setting already covered. Anything you had turned off stays off.

### Changed

- **Simpler settings**: the settings page went from 300 settings in 29 sections to 39 in 4. Everything about one warning is now in one place, a new *Warnings* tab in the side panel: its on/off switch, when it shows, its RuneLite notification and how it looks. The settings page keeps what applies everywhere, such as how cooldowns are drawn on items and spells. Your settings are kept.
- **Default style**: the look that warnings share (glow edges, intensity, motion, icon shower) moved from *General Display* to a *Default* style on the side panel's *Styles* tab. Everything uses it unless you pick another style. New players get it automatically, and yours starts out as you had it.
- Screen glows and showering icons fade away over 0.6 seconds when they end (re-potted, no longer idle and so on) instead of vanishing. Icons of a reminder that ends fade where they are, and the other icons no longer jump.
- New defaults tuned from play-testing: lower Low HP (15), Low Prayer (10) and Low Run (10) thresholds, Low Run on, Unpotted off, Shadow Veil on, re-dose levels of +5 (+3 Ranged), short *Warn early* leads for thrall, stamina, antifire, divine, heart and boosts, and a 2-minute combat-break re-remind. Existing users keep their own settings.
- **Boost potions → After a brew drain** (new, on the *Warnings* tab): when a brew or other drain, not decay, takes a boost below its re-dose level, choose the full reminder, the inventory outline only (default), or no reminder. The screen glow, icon shower and notification stay quiet unless you pick the full reminder. A divine potion, overload or smelling salts running out is not a drain and keeps the full reminder.
- **Inventory Items → Second heal style** (new): the Hunter meat second heal is now a thin amber outline around the meat that drains downward, instead of the small corner ring. Also available: the same outline only once the eat delay ends, or a small bar under the meat that closes in on its center.
- Inventory border default is *Breathing glow*. The *Animated border* style is removed; anyone who had it falls back to the default.
- Guthixian root has no cooldown or timer on it any more: it is a free all-in-one supply, so drink it whenever you want the boost.

### Fixed

- A custom message phrase with many `*` in it can no longer slow the game down.
- A thrall left behind (another room, or another of Ocellus's quadrants in The Fractured Archive) now counts as gone after 3 seconds: the reminder shows then, instead of waiting for its full duration to run out.
- Warnings, ready highlights and the spec orb glow no longer carry over for a moment after a world hop or switching accounts.
- The Magic tab glow outlines the Magic icon again when Interface Styles or a resource pack replaces the tab's frame.
- Spell glows match the icon size when spellbook filtering enlarges the icons.
- Changing a setting, or turning an unrelated plugin on or off, no longer restarts the glows and icon shower.
- Turning the plugin on or off resets its state on the client thread instead of the Swing thread.
- Poison and venom splats no longer set off the poison / venom aura while you are immune (Maggot King, Zulrah and the like hit with them as plain damage). They flash as normal damage instead.
- The Hunter meat second heal no longer disappears when combo eating. Each kind of food and potion now has its own pending click, so a karambwan or potion clicked on the same tick no longer overwrites the hunter meat.
- Spell timers (notably the thrall) no longer get stuck at 0.6s after teleports, instance changes or moving between areas such as Ocellus's quadrants in The Fractured Archive. A varbit still on more than 5 ticks after the countdown is now treated as stale.
- A divine potion's expiry reminder now clears when you re-pot that stat with a regular potion (for example a ranging potion after Divine ranging runs out), not only when you drink the divine again.
- The Hunter meat second heal now ends on the tick the heal lands, instead of one tick early.
- Guthixian root shows the regular eat delay. It is never used up, so the delay now starts from the click rather than from the inventory changing.
- Coarse potion timers (antifire, super antifire, overload and the like) no longer freeze for several seconds after a re-dose. The countdown follows the game's own cycle and re-syncs every time the game steps it down, matching Timers & Buffs.

### Added

- **Custom messages**: the side panel has a *Messages* tab where you can add any number of your own warnings, shown when a chat line matches your words (comma-separated, `*` wildcard) in the chat types you pick. Each has its own color, duration, heartbeat pulse, visual style and, new, an icon to shower: any item or sprite ID, with a live preview. This replaces the *Message 1-3* sections; any that were on or had words are carried over with their number and settings.
- **Export and import** custom messages and visual styles, one or several at a time, as text on your clipboard. Messages bring the styles they use. Importing shows what is in the text first, only ever adds, and skips styles you already have.
- **Messages from other plugins**: another plugin can show a custom message by posting a RuneLite `PluginMessage` (`combatauras` / `notify` with the message's `slot` number). Each message has an *Allow other plugins* switch, on by default. Works with Watchdog's *Plugin Message* action. Setup and format are in [docs/PLUGIN-MESSAGES.md](docs/PLUGIN-MESSAGES.md).
- README: a Credits section for the plugins Combat Auras learned from. It is now written for players; technical details moved to `docs/` and CONTRIBUTING.md.
- **Visual styles**: make any number of looks in the side panel's *Styles* tab, each with its own name, glow edges,
  intensity, edge depth, tint, motion and shower movement (start edge, travel distance, speed, opacity), and a
  *Preview* button. The *Warnings* tab picks one for each warning, spell and potion reminder, so for example Low HP
  can glow on every edge while Thrall glows only at the top and bottom. Custom messages can use them too. When several
  styles show at once, each edge is drawn once by the strongest style using it. Icon count and size stay shared.
  This replaces the *Visual Style 1-4* sections and the *Visual style* dropdowns; your settings are carried over.
- Everyone starts with the *Default* style and three more: Style 1 is full-screen and urgent, Style 2 top-and-bottom and
  subtle, Style 3 every edge with icons sweeping in from the right.
- Chambers of Xeric elder, twisted and kodai potions (all three strengths) as boost potions.
- Thrall reminders need the Book of the Dead in the inventory or worn.
- *Hunter meat second heal* (Food): counts down the delayed second heal on the item.
- **Item & spellbook glow strength** (General, 25 to 200%, default 100%): brightens or dims glows on inventory
  items, spell icons, the Magic tab and the spec orb. Above 100% layers the glow, and thickens box-style borders.
- **Icon opacity** for showering icons (*Shower opacity*, default 66%).
- **Pulse / Steady** glow animation for every icon aura that lacked one: spell icons and the Magic tab
  and the spec orb (Spellbook & Spec Orb), and prayer restores (Inventory Items). Inventory ready
  highlights keep their Single flash / Pulse / Solid choice.

- **Heartbeat pulse** on every lasting screen glow, not only Low Health: each spell, warning and reminder section
  has the same *Heartbeat pulse* slider (off by default; Low Health keeps 60%). With it off, spells and reminders keep
  their gentle breathing.
- **One-tick fade-in**: screen glows, icon showers and every icon glow (inventory ready highlights, prayer restores,
  spell icons, the Magic tab, the spec orb) now ease in over 600 ms instead of appearing at full strength. Hit
  flashes (damage, poison and venom ticks) stay instant.

### Changed
- Antipoison and anti-venom expiry reminders moved from Potion Reminders into the Poison and Venom sections
  (*Remind when immunity ends*, *Immunity: warn early*). They now use that section's colour, glow, shower and
  reminder duration. Your antipoison setting carries over; anti-venom has its own toggle.
- While a divine potion runs, regular potions for the same stat show the divine's remaining time (the stat drops
  straight back to base when it ends) instead of a decay estimate.
- When a divine potion ends, only its reminder shows, not the regular potion's as well. Unpotted waits while a
  re-pot reminder for that stat is on screen and only fires if you keep fighting unboosted after it.
- *Combat break re-remind* defaults to 30 s (was 120 s), so ready-spell reminders re-arm between kills and rooms.
- Sanfew serum counts as an antipoison.
- The Hunter meat eat lock is 3 ticks like other food; its 7-tick heal no longer looks like a lock or flashes ready.
- Low Health's *Heartbeat pulse* moved next to the other per-section options (same setting, same value).
- *Motion strength* now drives every animation, not only the screen glow: icon pulses, breathing and sweeping
  borders, the inventory Pulse ready animation and shower sway. At 0% they hold steady at full strength.
- The low-prayer restore highlight follows the inventory *Ready border* style and the new glow strength
  (Steady outline when the border is None).

### Removed
- The thrall *CA duration* option: the Master combat achievement tier is always read from the game.
- The Nightmare / Phosani's Nightmare parasite warning and its settings.

### Fixed

- The thrall icon shower showed the Greater Zombie (melee) icon whatever thrall you used, because all nine spellbook icons registered in turn. It now shows the thrall you last cast.

- Thrall timer: the game turns the thrall varbit on about 5 ticks after the cast message, which wiped the real timer and replaced it with a 17-tick guess (so "Warn early" fired far too soon, most noticeably with boosted Magic). The timer now waits for the varbit and re-anchors on it, and a missed cast message is estimated from boosted Magic.
- Reminders for multi-skill potions (super combat and similar) now go by the first skill that needs a dose, so a dose counts as useful after a brew drains Attack and Strength while Defence is still boosted.
- **Thralls, Mark of Darkness, Ward of Arceuus and Shadow Veil** start their real durations again. Since the game's
  August 2026 update these messages begin with a highlight code (`@mes_hl_mag@`) that broke matching.
- **Thrall warning repeating every 10 seconds**: when a thrall outlasted the plugin's estimate, the reminder and
  notification re-armed every 17 ticks. A cast message that arrives a tick before its game variable no longer
  cancels the timer, and the end of a spell no longer starts a second reminder after a warn-early one.
- **Spellbook icons** (thrall and every other tracked spell) get their timer, fill and glow again. The spells sit in
  a nested part of the spellbook, so they are now looked up directly.
- The saturated heart is read from the game, so it is right after logging in mid-cooldown or without the click.
- The spec orb glow and the debug spell grid no longer disappear when the shared "Spells" master switch is off.
- Charge's god-cape check now applies on the same tick (it lagged one tick), and resets on logout / hop.
- The screen glow no longer freezes at its last strength when only fully transparent colours are active.
- The Unpotted notification now respects the Unpotted section's Enable switch.
- Logging in during an imbued heart cooldown no longer assumes the saturated heart's length.

### Performance
- Blended glow colours no longer change every frame while low HP pulses, so the cached gradient paints stay valid
  instead of being rebuilt each frame.
- Image caches evict the least recently used entry instead of clearing everything when full.
- Applying a preset rebuilds settings once instead of once per key.

### Performance
- Image and widget caches are keyed by primitive longs (4-way set-associative, LRU within each set), so a frame's
  lookups no longer box a key per inventory item or spellbook widget (up to ~100 per frame with the spellbook open).
- Item classification is a plain array indexed by item id instead of a boxed `HashMap`.
- Cooldown timer labels are built once per remaining tick and reused, instead of a new string (and a
  `String.format` for the last ten seconds) per icon per frame. This also fixes "5,4"-style labels in locales that
  use a decimal comma.
- The Magic tab glow colour is only rebuilt when the set of ready spells changes.

### Internal
- Inventory, spellbook and damage-flash rendering read the settings snapshot instead of the config each frame.
- Inventory and spellbook icons share one glow, fill and radial routine; animation curves live in `render/Motion`.
- Removed unused code (unknown-duration cooldowns, an unused notification type and helpers) and renamed
  `ImmersiveStatusOverlay` to `StatusOverlay`.
- Renamed the Java package to `com.combatauras`, the config group to `combatauras` and the main classes to
  `CombatAurasPlugin` / `CombatAurasConfig`, before the first release so no saved settings are affected.
- Settings snapshot arrays are private behind read-only accessors.
- Swing-thread events (config and plugin changes) hand cache and tracker work to the client thread.
- Hit feedback, equipment checks and presets moved out of the plugin class into their own modules.
- CI builds the jar as well as running tests, with pinned actions, a read-only token and a timeout.

## 1.0.0 - 2026-11-21
- First Plugin Hub submission as Combat Auras (formerly Immersive Combat Overlays).

# How it works

The details behind the reminders, for anyone curious about why something did or didn't show. For setup, see the
[README](../README.md).

## Timers and tracking

- **Combat spell reminders**: Resurrect Thrall, Death Charge, Mark of Darkness, Ward of Arceuus, Shadow Veil, Corruption, Vengeance and Charge are tracked until they can be recast (the later of the buff ending and the recast cooldown), using the same game varbits and durations as RuneLite's Timers & Buffs. Cooldowns are drawn on the spellbook (Resource Pack aware), ready spells and the Magic tab glow, and reminders only appear for the spellbook you are on. Shadow Veil is reminded while pickpocketing (configurable) and Charge only while a god cape is worn.
- **Inventory cooldowns**: Imbued/Saturated Heart, Surge, divine/antifire/stamina/anti-poison/anti-venom/goading/menaphite/moonlight/prayer regeneration potions, and raid consumables.
- **Eat / drink delays**: food, combo food (karambwan, halibut, gnome food), potions, barbarian mixes and Varlamore hunter meat follow the game's separate food, combo and potion timers, so combo eats show correctly. Items are recognised from their real Eat/Drink actions (raw, burnt, noted items and furs never match), and a lock only starts once the item is actually consumed. Hunter meat also counts down its delayed second heal, as a draining outline or a small bar.
- **Expiry-only reminders with expiring-soon warnings**: Heart, potion and boost reminders fire when something you used runs out, never just because a potion is in your inventory. Every spell, the Heart, boost potions and each potion family (stamina, antifire, divine, overload / salts, surge, goading, prayer regeneration, other) has its own *Warn early* lead on the side panel's *Warnings* tab; antipoison and anti-venom expiry show as the Poison / Venom warning, with their own lead (*Early: Immunity*), so the reminder can start a few seconds before it expires.
- **Per-stat re-dose levels**: e.g. remind when Ranged drops to +7 and Defence to +5 (Preserve-aware decay estimate).

## Warnings and combat

- **Status warnings**: low HP, damage flash (scaled by % of max HP, minimum-damage threshold), low prayer, poison, venom, disease, idle, special attack ready, low run energy, unpotted-in-combat (only XP backed by a hit you dealt counts, so teleports, alchemy, lamps and utility casts never trigger it).
- **Combat detection**: combat starts from what you click (Attack, an attack spell) or hits you deal or take. Talking, trading, following, pickpocket stuns, utility spells such as Vengeance Other, and poison or venom ticks do not count.

## Drawing

- **Glow edges**: choose any combination of top, bottom, left and right screen edges; corners blend only where two enabled edges meet, and a single edge runs cleanly through the corners.
- **One look across every system**: each visual style's *Motion strength* drives its screen pulses, heartbeat and shower sway, and the *Default* style's also drives the pulsing, breathing or sweeping glows on items and spells (0 holds them steady). *Item & spellbook glow strength* (25 to 200%) brightens or dims glows on inventory items, spell icons, the Magic tab and the spec orb, and a style's *Shower opacity* (66% in *Default*) sets how solid showering icons are. Every icon aura (spell icons, the Magic tab, the spec orb, prayer restores) can pulse or stay steady. Every lasting screen glow can use Low Health's heartbeat pulse, and everything new fades in over one game tick (600 ms) instead of popping in, and fades out over the same time when it ends.
- **Lightweight**: nothing is drawn while idle, and the plugin makes no network requests.

## Known limitations

- **Combat detection is a heuristic.** Combat starts from clicks (Attack, attack spells) and hits you deal or take.
  It can miss fights started in unusual ways and ends 17 ticks (~10 s) after the last activity.
- **Some timers come from chat messages** (thrall length, Mark of Darkness, Ward of Arceuus, Shadow Veil). If you turn the plugin on mid-effect, those timers are unknown or estimated until the next cast.
  Timers backed by game variables (potions, hearts, recast cooldowns) are exact.
- **After logging in during a spell cooldown**, the game only says "on cooldown", so the full cooldown length is
  shown until it clears, as in RuneLite's Timers & Buffs.
- **Dwarf cannon XP** counts for the Unpotted alert only if the game attributes cannon hits to you.

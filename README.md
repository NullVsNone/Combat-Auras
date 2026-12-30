# Combat Auras

Combat Auras is a RuneLite plugin that makes important combat moments hard to miss. The edges of your screen glow, icons shower down, and items light up when your HP is low, your thrall runs out, your potion wears off and more. You choose what it warns you about and how loud each warning is.

It only shows things. It never changes what your clicks do.

## Screenshots

### Spell cooldowns
<img width="257" height="152" alt="Cooldowns drawn on the spellbook" src="https://github.com/user-attachments/assets/2841bcea-4e45-49e7-bab5-334d5e297b33" />

### Potion cooldown, low prayer and food delay
<img width="3783" height="2013" alt="Low prayer glow with item outlines and cooldowns" src="https://github.com/user-attachments/assets/0f2984f1-a712-4f18-a8b3-8ab76a1ed378" />

### A spell is ready
<img width="2511" height="1346" alt="Screen glow on three sides with icons rising from the bottom" src="https://github.com/user-attachments/assets/c536bcb6-d2d5-4b54-b954-80eb35fed645" />

### Several warnings at once
<img width="2208" height="1345" alt="Several warnings sharing one glow and icon shower" src="https://github.com/user-attachments/assets/861d917b-0622-4b5e-a790-1a3a61e11368" />

### A stronger style for the idle warning, without icons
<img width="2512" height="1341" alt="Strong idle glow without icons" src="https://github.com/user-attachments/assets/604848e7-0d65-4b7c-acb3-ec568e82546d" />

### Glow on every side, with icons moving right to left
<img width="2212" height="1347" alt="Glow on every side with icons moving left" src="https://github.com/user-attachments/assets/7e834ded-9bfc-48c7-aeb4-234b4d60d496" />

## Getting started

1. Turn on **Combat Auras** in RuneLite's plugin list. It works right away with its default look.
2. Click the Combat Auras button in RuneLite's sidebar (the sword).
3. On the **Warnings** tab, tick the warnings, spells and potion reminders you want.
4. Open one to choose when it shows, whether it sends a notification, and how it looks. Click *Preview* while logged in to see it.
5. To change the look of everything at once, open **Default** on the **Styles** tab.

**In short:** set up your warnings in the side panel. The plugin's settings only hold what applies everywhere, such as how cooldowns are drawn on your items and spellbook.

## What it can do

### Warn you about your character
- Low HP, big hits, low prayer and low run energy
- Poison, venom and disease
- Standing idle, special attack ready, and fighting without a potion boost

### Remind you to recast spells
- **Arceuus:** thralls, Death Charge, Mark of Darkness, Ward of Arceuus, Corruption, and Shadow Veil while you pickpocket
- **Lunar:** Vengeance
- **Standard:** Charge, while you wear a god cape

Cooldowns also show on the spellbook, and spells glow when they are ready. You are only reminded about the spellbook you are on.

### Remind you about potions
- Know when a boost, divine potion, overload, stamina, antifire, goading, prayer regeneration or heart runs out.
- Get a warning a few seconds early, with *Warn early* in the side panel.
- Choose the level that counts as "time for another dose", separately for each combat stat, under *Boost potions*.

You are only reminded about potions you have used, not every potion in your inventory.

### Show cooldowns on your items
- Hearts, surge potions, timed potions and raid supplies
- Eat and drink delays, including combo food such as karambwans
- The delayed second heal from Hunter meat

### Show your own messages
Pick words to watch for in chat, and get a glow and icons when they appear. See [Custom messages](#custom-messages).

## Make it look the way you want

Open **Default** on the side panel's **Styles** tab. Every warning uses it unless you give it another style:

| To change | Use |
| --- | --- |
| Which screen edges glow | *Glow edge: Top / Bottom / Left / Right* |
| How strong the screen glow is | *Effect intensity* and *Edge depth* |
| How much everything moves | *Motion strength* (0% keeps it still) |
| How icons fall | The *Shower* settings |

- **One warning can look different from the rest.** Change its color, glow, icons or duration on the side panel's *Warnings* tab, or give it its own [visual style](#visual-styles).
- **Glows or icons can be turned off everywhere** with the *Allow* switches in *General Display* in the plugin's settings.
- **Items, spells and the spec orb** have their own sections in the plugin's settings: *Inventory Items* and *Spells & Spec Orb*. How bright they glow is *Item & spellbook glow strength* in *General Display*.
- **Each warning can also send a RuneLite notification.** Tick *Notification* in its section on the *Warnings* tab. It uses the sound and tray options from RuneLite's own settings.

## Visual styles

A visual style is a look you can give to any warning: which edges glow, how strong the glow is, and how its icons move. Make as many as you like.

1. Open the Combat Auras button in RuneLite's sidebar and pick **Styles**.
2. Click the **+** to add a style, or open one of those you start with.
3. Change it, and click *Preview* while logged in to see it.
4. On the **Warnings** tab, open each warning, spell or potion that should use it and pick it under *Visual style*. Everything else uses *Default*.

## Custom messages

1. Open the Combat Auras button in RuneLite's sidebar, pick **Messages** and click the **+**.
2. Under *Messages*, type the words to watch for, separated by commas. They match anywhere in a chat line, and `*` stands for any text, so `need * heals` also matches "need some heals".
3. Pick the *Chat types* to watch. Hold Ctrl (Cmd on Mac) to pick more than one.
4. Click *Preview* while logged in to see it. The checkbox next to the message's name turns it on or off.

Each message has its own color, duration and style. To shower an icon, set *Shower icon* to an item or sprite and enter its ID. The [OSRS Wiki](https://oldschool.runescape.wiki) lists item IDs on each item's page.

**Using Watchdog?** Its alerts can show your custom messages too. See [Using it with Watchdog](docs/PLUGIN-MESSAGES.md#using-it-with-watchdog).

## Share messages and styles

**To share:** click *Export* at the top of the *Messages* or *Styles* tab and tick the ones you want. To share just one, open it and click *Export* there. The text is copied to your clipboard, so you can paste it to a friend or in Discord.

**To add someone else's:** copy the text they sent you, then click *Import* in either tab. You see what it contains before anything is added.

- Importing never changes or replaces what you already have.
- Messages bring along the styles they use.
- Imported messages get new slot numbers. If a Watchdog alert should show one, use its new number.

## Something not right?

- **A reminder never shows:** check that it is ticked on the side panel's *Warnings* tab, and whether *Only in combat* is on for it.
- **A spell reminder never shows:** be on that spell's spellbook, and cast it once after logging in. *Spells & Spec Orb* in the plugin's settings has *Only remind in combat* and *Only remind after cast*, which you can turn off.
- **A reminder stays too long or goes too soon:** change its *Duration* on the side panel's *Warnings* tab. 0 keeps it up for as long as it applies.
- **A timer is wrong after you turn the plugin on:** some spells can't be timed until you cast them again.
- **It thinks you are still in combat:** combat ends about 10 seconds after the last attack.
- **Icons look wrong with a resource pack:** turn Combat Auras off and on again.
- **You want to start over:** click *Reset* at the bottom of the plugin's settings. This also resets the *Warnings* tab. Your styles and custom messages are kept: delete those in the side panel, and click *Reset* in the *Default* style.

Still stuck? [Report a bug](https://github.com/NullVsNone/Combat-Auras/issues/new/choose).

## Privacy

Combat Auras makes no network requests. Your settings are saved with the rest of your RuneLite settings.

## Credits
<details>
<summary>Combat Auras brings together ideas from many plugins. Thank you to their authors!</summary>

- RuneLite core: **Timers & Buffs** (how long spells and potions last) and **Chat Notifications** (how custom messages match your words).
- **Thrall In One** by Mylosis (https://github.com/Mylosis/thrall-in-one): thrall timing.
- **Spell Reminder** by PortAGuy (https://github.com/PortAGuy/thrall-helper)
- **Arceuus Timers** by Mantic-says-hi (https://github.com/Mantic-says-hi/arceuus-timers)
- **Arceuus Buff Overlay** by jacobgantzpolyglot (https://github.com/jacobgantzpolyglot/Arceeus-CD-Timer)
- **Death Charge Reminder** by InfernoStats (https://github.com/InfernoStats/death-charge-reminder)
- **Mark of Darkness Helper** by Nick2bad4u (https://github.com/Nick2bad4u/MarkOfDarknessHelper)
- **Vengeance Helper** by Th3mike (https://github.com/Th3mike/Vengeance-Helper), **Vengeance Tracker** by Mrnice98 (https://github.com/Mrnice98/Vengeance-Tracker) and **VengeGuard** by SirTowliee (https://github.com/SirTowliee/VengeGuard)
- **Spell Cooldown** by Oveduumnakal (https://github.com/Oveduumnakal/Spell-Cooldown-Plugin)
- **Cooldown Overlays** by ggaidelevicius (https://github.com/ggaidelevicius/runelite-cd-overlay)
- **Consumable Cooldowns** by CopyPastaOSRS (https://github.com/CopyPastaOSRS/consumable-cooldowns)
- **Potion Timer Overlay** by spambunctious (https://github.com/spambunctious/potion-timer-overlay), **Potion Duration Bars** by uCult96 (https://github.com/uCult96/potion-duration-bars) and **Better Overload** by tdb48 (https://github.com/tdb48/better-timers)
- **Pot Alert** by Adpeak1996 (https://github.com/Adpeak1996/pot-alert)
- **Unpotted Reminder** by AnkouOSRS (https://github.com/AnkouOSRS/unpotted-reminder)
- **Imbued Heart Notifier** by JuliusAF (https://github.com/JuliusAF/imbued-heart-notifier) and **All in one reminders** by Ratbag24 (https://github.com/Ratbag24/Heart-reminder)
- **Menaphite Remedy Reminders** by jtclowner-plugins (https://github.com/jtclowner-plugins/menaphite-remedy-reminders)
- **Health & Status Overlays** by nanopink (https://github.com/nanopink/health-status-overlays)
  
</details>

## More information

- [What's new](CHANGELOG.md)
- [How timers and combat detection work](docs/HOW-IT-WORKS.md)
- [Triggering messages from Watchdog or your own plugin](docs/PLUGIN-MESSAGES.md)
- [Contributing](CONTRIBUTING.md)

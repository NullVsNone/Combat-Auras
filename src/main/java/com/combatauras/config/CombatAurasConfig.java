package com.combatauras.config;

import com.combatauras.model.AnimationMode;
import com.combatauras.model.BorderStyle;
import com.combatauras.model.DisplayMode;
import com.combatauras.model.DrainReminder;
import com.combatauras.model.GlowAnimation;
import com.combatauras.model.GlowColorMode;
import com.combatauras.model.HunterHealStyle;
import com.combatauras.model.ReadyStyle;
import com.combatauras.model.ReminderContext;
import com.combatauras.model.ShowerStartLocation;
import com.combatauras.model.SpellCooldownDisplayMode;
import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Notification;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

@ConfigGroup("combatauras")
public interface CombatAurasConfig extends Config
{
    // =========================================================================
    // What to warn about and when. How one warning looks is set in the side panel (see the hidden items at the end).
    // =========================================================================

    @ConfigSection(name = "General Display", description = "The look everything shares: screen glows, icon showers and how much they move. Give one warning its own look in the side panel.", position = 0)
    String generalDisplaySection = "generalDisplaySection";

    @ConfigSection(name = "Health & Prayer", description = "Low health, low prayer and damage flashes.", position = 1, closedByDefault = true)
    String healthSection = "healthSection";

    @ConfigSection(name = "Poison, Venom & Disease", description = "Warnings while you are poisoned, envenomed or diseased, and when your immunity ends.", position = 2, closedByDefault = true)
    String poisonSection = "poisonSection";

    @ConfigSection(name = "Idle, Special Attack & Run", description = "Warnings for standing idle, special attack energy and run energy.", position = 3, closedByDefault = true)
    String activitySection = "activitySection";

    @ConfigSection(name = "Combat Spells", description = "Which spells to track, and when to remind you to recast them.", position = 4, closedByDefault = true)
    String spellsSection = "spellsSection";

    @ConfigSection(name = "Boost Potions", description = "When to drink another dose of a combat boost potion (Preserve-aware).", position = 5, closedByDefault = true)
    String boostSection = "boostSection";

    @ConfigSection(name = "Hearts & Timed Potions", description = "Which hearts, potions and raid supplies to track on your items, and which to remind you about.", position = 6, closedByDefault = true)
    String potionsSection = "potionsSection";

    @ConfigSection(name = "Inventory Items", description = "How cooldowns, food delays and ready highlights are drawn on inventory items.", position = 7, closedByDefault = true)
    String inventoryStyleSection = "inventoryStyleSection";

    @ConfigSection(name = "Spellbook & Spec Orb", description = "How cooldowns and glows are drawn on the spellbook, the Magic tab and the special attack orb.", position = 8, closedByDefault = true)
    String spellbookSection = "spellbookSection";

    @ConfigSection(name = "Notifications", description = "RuneLite notifications (sound, tray, flash) for each warning.", position = 9, closedByDefault = true)
    String notificationsSection = "notificationsSection";

    @ConfigSection(name = "Testing", description = "Try things out at a bank. These switch themselves off when you restart. To see one warning, use Preview in the side panel.", position = 10, closedByDefault = true)
    String testingSection = "testingSection";

    // ---- General Display

    @ConfigItem(keyName = "allowScreenGlows", name = "Allow screen glows", description = "Master switch for every screen-edge glow and tint. Turn off to keep only icons/item highlights.", section = generalDisplaySection, position = 0)
    default boolean allowScreenGlows() { return true; }

    @ConfigItem(keyName = "allowIconShowers", name = "Allow icon showers", description = "Master switch for every showering icon. Turn off to keep only glows.", section = generalDisplaySection, position = 1)
    default boolean allowIconShowers() { return true; }

    @ConfigItem(keyName = "allowItemGlows", name = "Allow item & spellbook glows", description = "Master switch for outlines/glows on inventory items, spell icons, the Magic tab and the spec orb.", section = generalDisplaySection, position = 2)
    default boolean allowItemGlows() { return true; }

    @Range(min = 0, max = 100)
    @Units(Units.PERCENT)
    @ConfigItem(keyName = "effectIntensity", name = "Effect intensity", description = "Master opacity/intensity for screen edge glows.", section = generalDisplaySection, position = 3)
    default int effectIntensity() { return 75; }

    @Range(min = 10, max = 100)
    @Units(Units.PERCENT)
    @ConfigItem(keyName = "edgeDepth", name = "Edge depth", description = "How far inward from the screen edges the glow extends.", section = generalDisplaySection, position = 4)
    default int edgeDepth() { return 20; }

    @Range(min = 0, max = 100)
    @Units(Units.PERCENT)
    @ConfigItem(keyName = "screenTint", name = "Screen tint", description = "Subtle full-screen tint strength during active warnings.", section = generalDisplaySection, position = 5)
    default int screenTint() { return 5; }

    @Range(min = 0, max = 100)
    @Units(Units.PERCENT)
    @ConfigItem(keyName = "motionStrength", name = "Motion strength", description = "How much everything animates: screen glow pulses, the low-HP heartbeat, icon shower sway, and pulsing, breathing or sweeping item and spellbook glows. 0% holds them steady at full strength.", section = generalDisplaySection, position = 6)
    default int motionStrength() { return 65; }

    @Range(min = 25, max = 200)
    @Units(Units.PERCENT)
    @ConfigItem(keyName = "iconGlowStrength", name = "Item & spellbook glow strength", description = "Strength of glows and outlines on inventory items, spell icons, the Magic tab and the spec orb. Above 100% layers the glow for extra brightness.", section = generalDisplaySection, position = 7)
    default int iconGlowStrength() { return 100; }

    @ConfigItem(keyName = "glowTop", name = "Glow edge: Top", description = "Draw the screen glow along the top edge. Any combination works; corners blend only where two enabled edges meet.", section = generalDisplaySection, position = 8)
    default boolean glowTop() { return false; }

    @ConfigItem(keyName = "glowBottom", name = "Glow edge: Bottom", description = "Draw the screen glow along the bottom edge. Any combination works; corners blend only where two enabled edges meet.", section = generalDisplaySection, position = 9)
    default boolean glowBottom() { return true; }

    @ConfigItem(keyName = "glowLeft", name = "Glow edge: Left", description = "Draw the screen glow along the left edge. Any combination works; corners blend only where two enabled edges meet.", section = generalDisplaySection, position = 10)
    default boolean glowLeft() { return true; }

    @ConfigItem(keyName = "glowRight", name = "Glow edge: Right", description = "Draw the screen glow along the right edge. Any combination works; corners blend only where two enabled edges meet.", section = generalDisplaySection, position = 11)
    default boolean glowRight() { return true; }

    @ConfigItem(keyName = "glowColorMode", name = "Glow colour mixing", description = "When several warnings are active: blend their colours, or use the strongest warning's colour.", section = generalDisplaySection, position = 12)
    default GlowColorMode glowColorMode() { return GlowColorMode.BLEND; }

    @ConfigItem(keyName = "showerStartLocation", name = "Shower start", description = "Screen edge where showering icons spawn.", section = generalDisplaySection, position = 13)
    default ShowerStartLocation showerStartLocation() { return ShowerStartLocation.BOTTOM; }

    @Range(min = 10, max = 100)
    @Units(Units.PERCENT)
    @ConfigItem(keyName = "showerScreenPercent", name = "Shower distance", description = "Percentage of screen width/height showering icons travel.", section = generalDisplaySection, position = 14)
    default int showerScreenPercent() { return 25; }

    @Range(min = 20, max = 250)
    @Units(Units.PERCENT)
    @ConfigItem(keyName = "spellShowerSpeed", name = "Shower speed", description = "Speed multiplier for showering icons.", section = generalDisplaySection, position = 15)
    default int spellShowerSpeed() { return 100; }

    @Range(min = 10, max = 100)
    @Units(Units.PERCENT)
    @ConfigItem(keyName = "showerOpacity", name = "Shower opacity", description = "Peak opacity of showering icons.", section = generalDisplaySection, position = 16)
    default int showerOpacity() { return 66; }

    @Range(min = 1, max = 36)
    @ConfigItem(keyName = "spellShowerMaxIcons", name = "Shower max icons", description = "Maximum simultaneous showering icons across all active warnings.", section = generalDisplaySection, position = 17)
    default int spellShowerMaxIcons() { return 12; }

    @Range(min = 16, max = 48)
    @ConfigItem(keyName = "spellShowerIconSize", name = "Shower icon size (px)", description = "Rendered pixel size of showering icons.", section = generalDisplaySection, position = 18)
    default int spellShowerIconSize() { return 22; }

    // ---- Health & Prayer

    @ConfigItem(keyName = "lowHealthEnabled", name = "Low health", description = "Warn when your HP is low.", section = healthSection, position = 0)
    default boolean lowHealthEnabled() { return true; }

    @Range(min = 5, max = 95)
    @Units(Units.PERCENT)
    @ConfigItem(keyName = "lowHealthThreshold", name = "Low health: threshold", description = "HP percentage below which low-health activates.", section = healthSection, position = 1)
    default int lowHealthThreshold() { return 15; }

    @Range(min = 0, max = 100)
    @Units(Units.PERCENT)
    @ConfigItem(keyName = "lowHealthEscalation", name = "Low health: escalation", description = "Extra intensity as HP drops further below the threshold.", section = healthSection, position = 2)
    default int lowHealthEscalation() { return 60; }

    @ConfigItem(keyName = "lowPrayerEnabled", name = "Low prayer", description = "Warn when your prayer is low.", section = healthSection, position = 3)
    default boolean lowPrayerEnabled() { return true; }

    @Range(min = 5, max = 95)
    @Units(Units.PERCENT)
    @ConfigItem(keyName = "lowPrayerThreshold", name = "Low prayer: threshold", description = "Prayer percentage below which the warning activates.", section = healthSection, position = 4)
    default int lowPrayerThreshold() { return 10; }

    @Range(min = 0, max = 100)
    @Units(Units.PERCENT)
    @ConfigItem(keyName = "lowPrayerEscalation", name = "Low prayer: escalation", description = "Extra intensity as prayer drops further below the threshold.", section = healthSection, position = 5)
    default int lowPrayerEscalation() { return 60; }

    @ConfigItem(keyName = "prayerActiveOnly", name = "Low prayer: only while praying", description = "Only trigger when at least one prayer is active.", section = healthSection, position = 6)
    default boolean prayerActiveOnly() { return true; }

    @ConfigItem(keyName = "damageFeedbackEnabled", name = "Damage flash", description = "Flash when you take damage.", section = healthSection, position = 7)
    default boolean damageFeedbackEnabled() { return true; }

    @Range(min = 0, max = 99)
    @ConfigItem(keyName = "damageMinAmount", name = "Damage flash: minimum hit", description = "Only flash for hits of at least this much damage (0 = every hit).", section = healthSection, position = 8)
    default int damageMinAmount() { return 0; }

    @ConfigItem(keyName = "damageScaleWithHp", name = "Damage flash: scale by max HP", description = "Flash strength follows the hit as a share of your max HP (a 20 damage hit reads the same at 40 HP as a 50 hit at 99 HP). Off: fixed scale.", section = healthSection, position = 9)
    default boolean damageScaleWithHp() { return true; }

    // ---- Poison, Venom & Disease

    @ConfigItem(keyName = "poisonEnabled", name = "Poison", description = "Warn while you are poisoned.", section = poisonSection, position = 0)
    default boolean poisonEnabled() { return true; }

    @ConfigItem(keyName = "remindAntipoison", name = "Poison: when immunity ends", description = "Show the poison warning when antipoison, antidote or sanfew protection runs out.", section = poisonSection, position = 1)
    default boolean remindAntipoison() { return true; }

    @ConfigItem(keyName = "venomEnabled", name = "Venom", description = "Warn while you are envenomed.", section = poisonSection, position = 2)
    default boolean venomEnabled() { return true; }

    @ConfigItem(keyName = "remindAntivenom", name = "Venom: when immunity ends", description = "Show the venom warning when anti-venom protection runs out.", section = poisonSection, position = 3)
    default boolean remindAntivenom() { return true; }

    @ConfigItem(keyName = "diseaseEnabled", name = "Disease", description = "Warn while you are diseased.", section = poisonSection, position = 4)
    default boolean diseaseEnabled() { return true; }

    // ---- Idle, Special Attack & Run

    @ConfigItem(keyName = "idleEnabled", name = "Idle", description = "Warn when you stop skilling or fighting.", section = activitySection, position = 0)
    default boolean idleEnabled() { return true; }

    @ConfigItem(keyName = "idleOnlyInCombat", name = "Idle: only in combat", description = "Restrict idle warnings to combat only.", section = activitySection, position = 1)
    default boolean idleOnlyInCombat() { return false; }

    @Range(min = 1, max = 299)
    @Units(Units.SECONDS)
    @ConfigItem(keyName = "idleStartSeconds", name = "Idle: ramp start", description = "Seconds after stopping skilling/combat before the idle glow starts ramping.", section = activitySection, position = 2)
    default int idleStartSeconds() { return 5; }

    @Range(min = 2, max = 300)
    @Units(Units.SECONDS)
    @ConfigItem(keyName = "idleCriticalSeconds", name = "Idle: full strength", description = "Seconds after stopping skilling/combat to reach full idle glow.", section = activitySection, position = 3)
    default int idleCriticalSeconds() { return 8; }

    @ConfigItem(keyName = "specEnabled", name = "Special attack ready", description = "Remind when special attack energy reaches the threshold.", section = activitySection, position = 4)
    default boolean specEnabled() { return false; }

    @Range(min = 10, max = 100)
    @Units(Units.PERCENT)
    @ConfigItem(keyName = "specThresholdPercent", name = "Special attack: threshold", description = "Minimum special attack percentage to trigger.", section = activitySection, position = 5)
    default int specThresholdPercent() { return 100; }

    @ConfigItem(keyName = "specOnlyInCombat", name = "Special attack: only in combat", description = "Only trigger while in combat.", section = activitySection, position = 6)
    default boolean specOnlyInCombat() { return true; }

    @ConfigItem(keyName = "lowRunEnabled", name = "Low run energy", description = "Warn when your run energy is low.", section = activitySection, position = 7)
    default boolean lowRunEnabled() { return true; }

    @Range(min = 5, max = 95)
    @Units(Units.PERCENT)
    @ConfigItem(keyName = "lowRunThreshold", name = "Low run energy: threshold", description = "Run energy percentage below which warning activates.", section = activitySection, position = 8)
    default int lowRunThreshold() { return 10; }

    @ConfigItem(keyName = "lowRunOnlyInCombat", name = "Low run energy: only in combat", description = "Only trigger while in combat.", section = activitySection, position = 9)
    default boolean lowRunOnlyInCombat() { return false; }

    // ---- Combat Spells

    @ConfigItem(keyName = "spellsEnabled", name = "Track spells", description = "Master toggle for combat spell cooldowns, glows, and reminders.", section = spellsSection, position = 0)
    default boolean spellsEnabled() { return true; }

    @ConfigItem(keyName = "spellOnlyInCombat", name = "Only remind in combat", description = "Only show expired spell/buff reminders while in combat.", section = spellsSection, position = 1)
    default boolean spellOnlyInCombat() { return true; }

    @ConfigItem(keyName = "spellOnlyRemindAfterCast", name = "Only remind after cast", description = "Only remind when a spell expires after you cast it (prevents alerts on combat start for uncast spells).", section = spellsSection, position = 2)
    default boolean spellOnlyRemindAfterCast() { return true; }

    @Range(min = 5, max = 600)
    @Units(Units.SECONDS)
    @ConfigItem(keyName = "combatBreakReRemindSeconds", name = "Combat break re-remind", description = "After this long out of combat (counted from when combat ends, about 10 s after your last hit), re-entering combat shows ready-spell reminders again. Short enough to re-arm between boss kills or raid rooms.", section = spellsSection, position = 3)
    default int combatBreakReRemindSeconds() { return 120; }

    @ConfigItem(keyName = "spellThrallEnabled", name = "Resurrect Thrall", description = "Track Resurrect Thrall.", section = spellsSection, position = 4)
    default boolean spellThrallEnabled() { return true; }

    @ConfigItem(keyName = "thrallRemindOnCombatStart", name = "Thrall: when combat starts", description = "Remind to summon a Thrall as soon as combat starts, even before your first cast.", section = spellsSection, position = 5)
    default boolean thrallRemindOnCombatStart() { return true; }

    @ConfigItem(keyName = "spellDeathChargeEnabled", name = "Death Charge", description = "Track Death Charge recast cooldown.", section = spellsSection, position = 6)
    default boolean spellDeathChargeEnabled() { return true; }

    @ConfigItem(keyName = "spellMarkOfDarknessEnabled", name = "Mark of Darkness", description = "Track Mark of Darkness (Purging Staff aware).", section = spellsSection, position = 7)
    default boolean spellMarkOfDarknessEnabled() { return true; }

    @ConfigItem(keyName = "spellWardOfArceuusEnabled", name = "Ward of Arceuus", description = "Track Ward of Arceuus.", section = spellsSection, position = 8)
    default boolean spellWardOfArceuusEnabled() { return false; }

    @ConfigItem(keyName = "spellShadowVeilEnabled", name = "Shadow Veil", description = "Track Shadow Veil.", section = spellsSection, position = 9)
    default boolean spellShadowVeilEnabled() { return true; }

    @ConfigItem(keyName = "spellShadowVeilContext", name = "Shadow Veil: remind when", description = "Shadow Veil reduces failed-pickpocket stuns, so by default it is only reminded while pickpocketing (within ~60 s of a Pickpocket click).", section = spellsSection, position = 10)
    default ReminderContext spellShadowVeilContext() { return ReminderContext.THIEVING; }

    @ConfigItem(keyName = "spellCorruptionEnabled", name = "Corruption", description = "Track Lesser/Greater Corruption recast cooldown.", section = spellsSection, position = 11)
    default boolean spellCorruptionEnabled() { return false; }

    @ConfigItem(keyName = "spellVengeanceEnabled", name = "Vengeance", description = "Track Vengeance recast cooldown.", section = spellsSection, position = 12)
    default boolean spellVengeanceEnabled() { return true; }

    @ConfigItem(keyName = "spellVengeanceOtherEnabled", name = "Vengeance Other", description = "Track Vengeance Other recast cooldown.", section = spellsSection, position = 13)
    default boolean spellVengeanceOtherEnabled() { return false; }

    @ConfigItem(keyName = "spellChargeEnabled", name = "Charge", description = "Track Charge (God Spells) expiry.", section = spellsSection, position = 14)
    default boolean spellChargeEnabled() { return false; }

    @ConfigItem(keyName = "spellChargeNeedsGodCape", name = "Charge: only with a god cape", description = "Charge only boosts god spells cast while wearing a god cape, so only remind while one is worn.", section = spellsSection, position = 15)
    default boolean spellChargeNeedsGodCape() { return true; }

    // ---- Boost Potions

    @ConfigItem(keyName = "boostPotionsEnabled", name = "Re-dose reminders", description = "Estimate re-dose timing on combat boost potions (Preserve-aware).", section = boostSection, position = 0)
    default boolean boostPotionsEnabled() { return true; }

    @Range(min = 0, max = 30)
    @ConfigItem(keyName = "boostRedoseAttack", name = "Attack: re-dose at +", description = "Remind to re-dose when your Attack boost drops to this many levels (capped just below the potion's max boost). 0 = don't track Attack.", section = boostSection, position = 1)
    default int boostRedoseAttack() { return 5; }

    @Range(min = 0, max = 30)
    @ConfigItem(keyName = "boostRedoseStrength", name = "Strength: re-dose at +", description = "Remind to re-dose when your Strength boost drops to this many levels (capped just below the potion's max boost). 0 = don't track Strength.", section = boostSection, position = 2)
    default int boostRedoseStrength() { return 5; }

    @Range(min = 0, max = 30)
    @ConfigItem(keyName = "boostRedoseDefence", name = "Defence: re-dose at +", description = "Remind to re-dose when your Defence boost drops to this many levels (capped just below the potion's max boost). 0 = don't track Defence.", section = boostSection, position = 3)
    default int boostRedoseDefence() { return 5; }

    @Range(min = 0, max = 30)
    @ConfigItem(keyName = "boostRedoseRanged", name = "Ranged: re-dose at +", description = "Remind to re-dose when your Ranged boost drops to this many levels (capped just below the potion's max boost). 0 = don't track Ranged.", section = boostSection, position = 4)
    default int boostRedoseRanged() { return 3; }

    @Range(min = 0, max = 30)
    @ConfigItem(keyName = "boostRedoseMagic", name = "Magic: re-dose at +", description = "Remind to re-dose when your Magic boost drops to this many levels (capped just below the potion's max boost). 0 = don't track Magic.", section = boostSection, position = 5)
    default int boostRedoseMagic() { return 5; }

    @ConfigItem(keyName = "boostOnlyInCombat", name = "Only remind in combat", description = "Only show boost re-dose reminders while in combat.", section = boostSection, position = 6)
    default boolean boostOnlyInCombat() { return true; }

    @ConfigItem(keyName = "boostAfterDrain", name = "After a brew drain", description = "How the re-dose reminder shows when a brew or other drain (not decay) takes a boost below its re-dose level: the full reminder, only the outline on the potion in your inventory, or nothing.", section = boostSection, position = 7)
    default DrainReminder boostAfterDrain() { return DrainReminder.OUTLINE; }

    @ConfigItem(keyName = "unpottedEnabled", name = "Unpotted alert", description = "Warn when gaining combat XP without a stat boost (ignores alching and utility spells; supports cannon).", section = boostSection, position = 8)
    default boolean unpottedEnabled() { return false; }

    @Range(min = 0, max = 10)
    @ConfigItem(keyName = "unpottedThreshold", name = "Unpotted alert: boost threshold", description = "Trigger if boosted level is at or below real level + this value.", section = boostSection, position = 9)
    default int unpottedThreshold() { return 1; }

    // ---- Hearts & Timed Potions

    @ConfigItem(keyName = "heartsEnabled", name = "Hearts", description = "Track the Imbued/Saturated Heart cooldown and show it on the item.", section = potionsSection, position = 0)
    default boolean heartsEnabled() { return true; }

    @ConfigItem(keyName = "heartOnlyInCombat", name = "Hearts: only remind in combat", description = "Only show the Heart expiry reminder while in combat.", section = potionsSection, position = 1)
    default boolean heartOnlyInCombat() { return false; }

    @ConfigItem(keyName = "potionEffectsEnabled", name = "Potion timers", description = "Track potion effects (antifire, stamina, divine, anti-venom...) and show them on the items.", section = potionsSection, position = 2)
    default boolean potionEffectsEnabled() { return true; }

    @ConfigItem(keyName = "potionCooldownsEnabled", name = "Surge potion cooldown", description = "Show the Surge potion cooldown on the item.", section = potionsSection, position = 3)
    default boolean potionCooldownsEnabled() { return true; }

    @ConfigItem(keyName = "raidPotionsEnabled", name = "Raid supplies", description = "Overloads, Smelling salts, Liquid adrenaline, Silk dressing, Blessed crystal scarab.", section = potionsSection, position = 4)
    default boolean raidPotionsEnabled() { return true; }

    @ConfigItem(keyName = "potionRemindersEnabled", name = "Potion reminders", description = "Remind you when the potions ticked below run out. Their timers keep showing on the items either way.", section = potionsSection, position = 5)
    default boolean potionRemindersEnabled() { return true; }

    @ConfigItem(keyName = "buffOnlyInCombat", name = "Potions: only remind in combat", description = "Only show potion expiry reminders while in combat.", section = potionsSection, position = 6)
    default boolean buffOnlyInCombat() { return true; }

    @ConfigItem(keyName = "remindStamina", name = "Remind: Stamina", description = "Remind when a stamina potion effect expires.", section = potionsSection, position = 7)
    default boolean remindStamina() { return true; }

    @ConfigItem(keyName = "remindAntifire", name = "Remind: Antifire", description = "Remind when (super) antifire protection expires.", section = potionsSection, position = 8)
    default boolean remindAntifire() { return true; }

    @ConfigItem(keyName = "remindDivine", name = "Remind: Divine potions", description = "Remind when a divine potion expires.", section = potionsSection, position = 9)
    default boolean remindDivine() { return true; }

    @ConfigItem(keyName = "remindRaidBoosts", name = "Remind: Overload / smelling salts", description = "Remind when an overload or smelling salts boost expires (needs Raid supplies).", section = potionsSection, position = 10)
    default boolean remindRaidBoosts() { return true; }

    @ConfigItem(keyName = "remindSurge", name = "Remind: Surge", description = "Remind when the surge potion cooldown ends (needs Surge potion cooldown).", section = potionsSection, position = 11)
    default boolean remindSurge() { return true; }

    @ConfigItem(keyName = "remindGoading", name = "Remind: Goading", description = "Remind when the goading potion effect expires.", section = potionsSection, position = 12)
    default boolean remindGoading() { return true; }

    @ConfigItem(keyName = "remindPrayerRegeneration", name = "Remind: Prayer regeneration", description = "Remind when the prayer regeneration potion effect expires.", section = potionsSection, position = 13)
    default boolean remindPrayerRegeneration() { return true; }

    @ConfigItem(keyName = "remindOtherPotions", name = "Remind: Other potions", description = "Remind when Menaphite remedy, moonlight potions or other raid consumables expire.", section = potionsSection, position = 14)
    default boolean remindOtherPotions() { return true; }

    // ---- Inventory Items

    @ConfigItem(keyName = "displayMode", name = "Cooldown style", description = "How cooldowns are rendered over inventory items.", section = inventoryStyleSection, position = 0)
    default DisplayMode displayMode() { return DisplayMode.ITEM_FILL; }

    @Alpha
    @ConfigItem(keyName = "cooldownOverlayColor", name = "Cooldown tint", description = "Color used for inventory item cooldown fills/circles.", section = inventoryStyleSection, position = 1)
    default Color cooldownOverlayColor() { return new Color(0, 0, 0, 140); }

    @ConfigItem(keyName = "showCooldownTimer", name = "Show timer text", description = "Draw remaining seconds over inventory items on cooldown.", section = inventoryStyleSection, position = 2)
    default boolean showCooldownTimer() { return true; }

    @ConfigItem(keyName = "readyStyle", name = "Ready animation", description = "Single flash: one fade-out. Pulse: repeating. Solid: steady. None: no ready highlight.", section = inventoryStyleSection, position = 3)
    default ReadyStyle readyStyle() { return ReadyStyle.PULSE; }

    @ConfigItem(keyName = "borderStyle", name = "Ready border", description = "Outline style around inventory items whose cooldown just finished.", section = inventoryStyleSection, position = 4)
    default BorderStyle borderStyle() { return BorderStyle.BREATHING_GLOW; }

    @ConfigItem(keyName = "animationMode", name = "Ready duration", description = "Timed: highlight for the duration below after the cooldown ends. Permanent: until the item is used again.", section = inventoryStyleSection, position = 5)
    default AnimationMode animationMode() { return AnimationMode.TIMED; }

    @Range(min = 1, max = 60)
    @Units(Units.SECONDS)
    @ConfigItem(keyName = "readyDurationSeconds", name = "Timed duration", description = "How long the ready highlight lasts when Ready duration is Timed.", section = inventoryStyleSection, position = 6)
    default int readyDurationSeconds() { return 4; }

    @Alpha
    @ConfigItem(keyName = "readyColor", name = "Ready color", description = "Color used for inventory item ready flash/outline.", section = inventoryStyleSection, position = 7)
    default Color readyColor() { return new Color(0, 255, 48, 210); }

    @ConfigItem(keyName = "foodCooldownsEnabled", name = "Eat & drink delays", description = "Show 3-tick eat, combo-eat and potion locks on inventory items.", section = inventoryStyleSection, position = 8)
    default boolean foodCooldownsEnabled() { return true; }

    @ConfigItem(keyName = "hunterMeatHealRing", name = "Hunter meat second heal", description = "After eating Hunter meat, count down its delayed second heal (7 ticks) on the item. Eating more Hunter meat before it lands replaces it. The eat delay itself is the normal 3 ticks.", section = inventoryStyleSection, position = 9)
    default boolean hunterMeatHealRing() { return true; }

    @ConfigItem(keyName = "hunterHealStyle", name = "Second heal style", description = "Draining outline: a thin outline around the meat that drains downward.<br>Outline after eat delay: the same outline, only once you can eat again.<br>Shrinking bar: a small bar under the meat that closes in on its center.", section = inventoryStyleSection, position = 10)
    default HunterHealStyle hunterHealStyle() { return HunterHealStyle.OUTLINE; }

    @ConfigItem(keyName = "lowPrayerInventoryGlow", name = "Glow prayer restores", description = "Highlight prayer-restoring potions in your inventory when prayer is low.", section = inventoryStyleSection, position = 11)
    default boolean lowPrayerInventoryGlow() { return true; }

    @ConfigItem(keyName = "lowPrayerGlowAnimation", name = "Prayer restore animation", description = "Pulse: the inventory restore glow pulses (its depth follows Motion strength). Steady: constant strength.", section = inventoryStyleSection, position = 12)
    default GlowAnimation lowPrayerGlowAnimation() { return GlowAnimation.PULSE; }

    // ---- Spellbook & Spec Orb

    @ConfigItem(keyName = "spellbookTabGlow", name = "Glow Magic tab", description = "Glow the Magic spellbook book icon when any tracked spell is ready.", section = spellbookSection, position = 0)
    default boolean spellbookTabGlow() { return true; }

    @ConfigItem(keyName = "spellBorderStyle", name = "Spellbook glow style", description = "Glow style for ready spells and the Magic tab (independent of the inventory ready border).", section = spellbookSection, position = 1)
    default BorderStyle spellBorderStyle() { return BorderStyle.BREATHING_GLOW; }

    @ConfigItem(keyName = "spellGlowAnimation", name = "Spellbook glow animation", description = "Pulse: the spell and Magic tab glow pulses (its depth follows Motion strength). Steady: constant strength.", section = spellbookSection, position = 2)
    default GlowAnimation spellGlowAnimation() { return GlowAnimation.PULSE; }

    @ConfigItem(keyName = "spellCooldownDisplayMode", name = "Spell cooldown style", description = "How remaining recast time is drawn over spell widgets.", section = spellbookSection, position = 3)
    default SpellCooldownDisplayMode spellCooldownDisplayMode() { return SpellCooldownDisplayMode.FILL_AND_TEXT; }

    @Alpha
    @ConfigItem(keyName = "spellCooldownOverlayColor", name = "Spell cooldown tint", description = "Translucent tint drawn over spells while on cooldown.", section = spellbookSection, position = 4)
    default Color spellCooldownOverlayColor() { return new Color(0, 0, 0, 145); }

    @ConfigItem(keyName = "specOrbStyle", name = "Spec orb glow style", description = "Glow style around the special attack orb when it is ready. None turns it off.", section = spellbookSection, position = 5)
    default BorderStyle specOrbStyle() { return BorderStyle.SOFT_GLOW; }

    @ConfigItem(keyName = "specOrbAnimation", name = "Spec orb glow animation", description = "Pulse: the spec orb glow pulses (its depth follows Motion strength). Steady: constant strength.", section = spellbookSection, position = 6)
    default GlowAnimation specOrbAnimation() { return GlowAnimation.PULSE; }

    // ---- Notifications

    @ConfigItem(keyName = "lowHealthNotification", name = "Low health", description = "RuneLite notification (sound/tray/flash) when HP drops below the threshold.", section = notificationsSection, position = 0)
    default Notification lowHealthNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "lowPrayerNotification", name = "Low prayer", description = "RuneLite notification (sound/tray/flash) when prayer drops below the threshold.", section = notificationsSection, position = 1)
    default Notification lowPrayerNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "poisonNotification", name = "Poison", description = "RuneLite notification (sound / tray / flash) when you are poisoned.", section = notificationsSection, position = 2)
    default Notification poisonNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "venomNotification", name = "Venom", description = "RuneLite notification (sound / tray / flash) when you are envenomed.", section = notificationsSection, position = 3)
    default Notification venomNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "diseaseNotification", name = "Disease", description = "RuneLite notification (sound / tray / flash) when you are diseased.", section = notificationsSection, position = 4)
    default Notification diseaseNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "idleNotification", name = "Idle", description = "RuneLite notification (sound, tray, flash - configurable) sent once at critical idle time.", section = notificationsSection, position = 5)
    default Notification idleNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "specNotification", name = "Special attack ready", description = "RuneLite notification (sound/tray/flash) when special attack reaches the threshold.", section = notificationsSection, position = 6)
    default Notification specNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "lowRunNotification", name = "Low run energy", description = "RuneLite notification (sound / tray / flash) when run energy drops below the threshold.", section = notificationsSection, position = 7)
    default Notification lowRunNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "unpottedNotification", name = "Unpotted alert", description = "RuneLite notification (sound/tray/flash) when you are unpotted in combat.", section = notificationsSection, position = 8)
    default Notification unpottedNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "heartNotification", name = "Heart", description = "RuneLite notification (sound/tray/flash) when your Heart is ready again.", section = notificationsSection, position = 9)
    default Notification heartNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "buffNotification", name = "Potions", description = "RuneLite notification (sound/tray/flash) when a used potion buff expires.", section = notificationsSection, position = 10)
    default Notification buffNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "boostNotification", name = "Boost potions", description = "RuneLite notification (sound / tray / flash) when a boost potion is ready to re-dose.", section = notificationsSection, position = 11)
    default Notification boostNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "spellThrallNotification", name = "Resurrect Thrall", description = "RuneLite notification (sound / tray / flash) when Resurrect Thrall is ready to recast.", section = notificationsSection, position = 12)
    default Notification spellThrallNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "spellDeathChargeNotification", name = "Death Charge", description = "RuneLite notification (sound / tray / flash) when Death Charge is ready to recast.", section = notificationsSection, position = 13)
    default Notification spellDeathChargeNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "spellMarkOfDarknessNotification", name = "Mark of Darkness", description = "RuneLite notification (sound / tray / flash) when Mark of Darkness is ready to recast.", section = notificationsSection, position = 14)
    default Notification spellMarkOfDarknessNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "spellWardOfArceuusNotification", name = "Ward of Arceuus", description = "RuneLite notification (sound / tray / flash) when Ward of Arceuus is ready to recast.", section = notificationsSection, position = 15)
    default Notification spellWardOfArceuusNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "spellShadowVeilNotification", name = "Shadow Veil", description = "RuneLite notification (sound / tray / flash) when Shadow Veil is ready to recast.", section = notificationsSection, position = 16)
    default Notification spellShadowVeilNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "spellCorruptionNotification", name = "Corruption", description = "RuneLite notification (sound / tray / flash) when Corruption is ready to recast.", section = notificationsSection, position = 17)
    default Notification spellCorruptionNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "spellVengeanceNotification", name = "Vengeance", description = "RuneLite notification (sound / tray / flash) when Vengeance is ready to recast.", section = notificationsSection, position = 18)
    default Notification spellVengeanceNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "spellVengeanceOtherNotification", name = "Vengeance Other", description = "RuneLite notification (sound / tray / flash) when Vengeance Other is ready to recast.", section = notificationsSection, position = 19)
    default Notification spellVengeanceOtherNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "spellChargeNotification", name = "Charge", description = "RuneLite notification (sound / tray / flash) when Charge is ready to recast.", section = notificationsSection, position = 20)
    default Notification spellChargeNotification() { return Notification.OFF; }

    // ---- Testing

    @ConfigItem(keyName = "debugSimulateCombat", name = "Simulate in-combat", description = "Pretend you are in combat so you can safely test live reminders at a bank.", section = testingSection, position = 0)
    default boolean debugSimulateCombat() { return false; }

    @ConfigItem(keyName = "debugTriggerSpellCooldowns", name = "Test spell cooldowns (toggle)", description = "Start 9-18s test cooldowns on all enabled spells without spending runes.", section = testingSection, position = 1)
    default boolean debugTriggerSpellCooldowns() { return false; }

    @ConfigItem(keyName = "debugTriggerPotionCooldowns", name = "Test heart & potion cooldowns (toggle)", description = "Start 15s test cooldowns on hearts and potions without drinking doses.", section = testingSection, position = 2)
    default boolean debugTriggerPotionCooldowns() { return false; }

    @ConfigItem(keyName = "debugPreviewInventory", name = "Preview on inventory slots", description = "Looping countdown & ready outline on your first 4 inventory slots.", section = testingSection, position = 3)
    default boolean debugPreviewInventory() { return false; }

    @ConfigItem(keyName = "debugPreviewSpellGrid", name = "Preview spell grid", description = "Compact floating spell preview panel with looping timers & glows.", section = testingSection, position = 4)
    default boolean debugPreviewSpellGrid() { return false; }

    // =========================================================================
    // How each warning looks and how long it stays: edited in the side panel's Warnings tab (settings/WarningSettings),
    // so hidden here. Being ordinary settings, they follow the profile and Reset.
    // =========================================================================

    @ConfigItem(keyName = "healthPulseStrength", name = "", description = "", hidden = true)
    default int healthPulseStrength() { return 60; }

    @ConfigItem(keyName = "lowHealthColor", name = "", description = "", hidden = true)
    default Color lowHealthColor() { return new Color(195, 22, 26, 210); }

    @ConfigItem(keyName = "lowHealthGlow", name = "", description = "", hidden = true)
    default boolean lowHealthGlow() { return true; }

    @ConfigItem(keyName = "lowHealthShower", name = "", description = "", hidden = true)
    default boolean lowHealthShower() { return true; }

    @ConfigItem(keyName = "lowHealthDurationSeconds", name = "", description = "", hidden = true)
    default int lowHealthDurationSeconds() { return 0; }

    @ConfigItem(keyName = "damageFeedbackStrength", name = "", description = "", hidden = true)
    default int damageFeedbackStrength() { return 65; }

    @ConfigItem(keyName = "damageFeedbackDuration", name = "", description = "", hidden = true)
    default int damageFeedbackDuration() { return 600; }

    @ConfigItem(keyName = "damageFlashColor", name = "", description = "", hidden = true)
    default Color damageFlashColor() { return new Color(225, 35, 35, 200); }

    @ConfigItem(keyName = "damageGlow", name = "", description = "", hidden = true)
    default boolean damageGlow() { return true; }

    @ConfigItem(keyName = "damageShower", name = "", description = "", hidden = true)
    default boolean damageShower() { return false; }

    @ConfigItem(keyName = "lowPrayerPulse", name = "", description = "", hidden = true)
    default int lowPrayerPulse() { return 0; }

    @ConfigItem(keyName = "lowPrayerColor", name = "", description = "", hidden = true)
    default Color lowPrayerColor() { return new Color(52, 158, 224, 200); }

    @ConfigItem(keyName = "lowPrayerGlow", name = "", description = "", hidden = true)
    default boolean lowPrayerGlow() { return true; }

    @ConfigItem(keyName = "lowPrayerShower", name = "", description = "", hidden = true)
    default boolean lowPrayerShower() { return true; }

    @ConfigItem(keyName = "lowPrayerDurationSeconds", name = "", description = "", hidden = true)
    default int lowPrayerDurationSeconds() { return 0; }

    @ConfigItem(keyName = "antipoisonLeadSeconds", name = "", description = "", hidden = true)
    default int antipoisonLeadSeconds() { return 0; }

    @ConfigItem(keyName = "poisonPulse", name = "", description = "", hidden = true)
    default int poisonPulse() { return 0; }

    @ConfigItem(keyName = "poisonColor", name = "", description = "", hidden = true)
    default Color poisonColor() { return new Color(54, 178, 62, 195); }

    @ConfigItem(keyName = "poisonGlow", name = "", description = "", hidden = true)
    default boolean poisonGlow() { return true; }

    @ConfigItem(keyName = "poisonShower", name = "", description = "", hidden = true)
    default boolean poisonShower() { return true; }

    @ConfigItem(keyName = "poisonDurationSeconds", name = "", description = "", hidden = true)
    default int poisonDurationSeconds() { return 3; }

    @ConfigItem(keyName = "antivenomLeadSeconds", name = "", description = "", hidden = true)
    default int antivenomLeadSeconds() { return 0; }

    @ConfigItem(keyName = "venomPulse", name = "", description = "", hidden = true)
    default int venomPulse() { return 0; }

    @ConfigItem(keyName = "venomColor", name = "", description = "", hidden = true)
    default Color venomColor() { return new Color(24, 128, 68, 210); }

    @ConfigItem(keyName = "venomGlow", name = "", description = "", hidden = true)
    default boolean venomGlow() { return true; }

    @ConfigItem(keyName = "venomShower", name = "", description = "", hidden = true)
    default boolean venomShower() { return true; }

    @ConfigItem(keyName = "venomDurationSeconds", name = "", description = "", hidden = true)
    default int venomDurationSeconds() { return 3; }

    @ConfigItem(keyName = "diseasePulse", name = "", description = "", hidden = true)
    default int diseasePulse() { return 0; }

    @ConfigItem(keyName = "diseaseColor", name = "", description = "", hidden = true)
    default Color diseaseColor() { return new Color(186, 152, 42, 195); }

    @ConfigItem(keyName = "diseaseGlow", name = "", description = "", hidden = true)
    default boolean diseaseGlow() { return true; }

    @ConfigItem(keyName = "diseaseShower", name = "", description = "", hidden = true)
    default boolean diseaseShower() { return true; }

    @ConfigItem(keyName = "diseaseDurationSeconds", name = "", description = "", hidden = true)
    default int diseaseDurationSeconds() { return 0; }

    @ConfigItem(keyName = "idlePulse", name = "", description = "", hidden = true)
    default int idlePulse() { return 50; }

    @ConfigItem(keyName = "idleColor", name = "", description = "", hidden = true)
    default Color idleColor() { return new Color(0, 0, 0, 210); }

    @ConfigItem(keyName = "idleGlow", name = "", description = "", hidden = true)
    default boolean idleGlow() { return true; }

    @ConfigItem(keyName = "idleShower", name = "", description = "", hidden = true)
    default boolean idleShower() { return false; }

    @ConfigItem(keyName = "idleAutoHideSeconds", name = "", description = "", hidden = true)
    default int idleAutoHideSeconds() { return 0; }

    @ConfigItem(keyName = "specPulse", name = "", description = "", hidden = true)
    default int specPulse() { return 0; }

    @ConfigItem(keyName = "specColor", name = "", description = "", hidden = true)
    default Color specColor() { return new Color(45, 212, 191, 190); }

    @ConfigItem(keyName = "specGlow", name = "", description = "", hidden = true)
    default boolean specGlow() { return true; }

    @ConfigItem(keyName = "specShower", name = "", description = "", hidden = true)
    default boolean specShower() { return true; }

    @ConfigItem(keyName = "specDurationSeconds", name = "", description = "", hidden = true)
    default int specDurationSeconds() { return 0; }

    @ConfigItem(keyName = "lowRunPulse", name = "", description = "", hidden = true)
    default int lowRunPulse() { return 0; }

    @ConfigItem(keyName = "lowRunColor", name = "", description = "", hidden = true)
    default Color lowRunColor() { return new Color(234, 179, 8, 195); }

    @ConfigItem(keyName = "lowRunGlow", name = "", description = "", hidden = true)
    default boolean lowRunGlow() { return true; }

    @ConfigItem(keyName = "lowRunShower", name = "", description = "", hidden = true)
    default boolean lowRunShower() { return true; }

    @ConfigItem(keyName = "lowRunDurationSeconds", name = "", description = "", hidden = true)
    default int lowRunDurationSeconds() { return 6; }

    @ConfigItem(keyName = "unpottedPulse", name = "", description = "", hidden = true)
    default int unpottedPulse() { return 0; }

    @ConfigItem(keyName = "unpottedColor", name = "", description = "", hidden = true)
    default Color unpottedColor() { return new Color(249, 115, 22, 200); }

    @ConfigItem(keyName = "unpottedGlow", name = "", description = "", hidden = true)
    default boolean unpottedGlow() { return true; }

    @ConfigItem(keyName = "unpottedShower", name = "", description = "", hidden = true)
    default boolean unpottedShower() { return true; }

    @ConfigItem(keyName = "unpottedAlertDurationSeconds", name = "", description = "", hidden = true)
    default int unpottedAlertDurationSeconds() { return 10; }

    @ConfigItem(keyName = "heartPreRemindSeconds", name = "", description = "", hidden = true)
    default int heartPreRemindSeconds() { return 1; }

    @ConfigItem(keyName = "heartPulse", name = "", description = "", hidden = true)
    default int heartPulse() { return 0; }

    @ConfigItem(keyName = "heartReminderColor", name = "", description = "", hidden = true)
    default Color heartReminderColor() { return new Color(185, 65, 225, 200); }

    @ConfigItem(keyName = "heartScreenReminder", name = "", description = "", hidden = true)
    default boolean heartScreenReminder() { return true; }

    @ConfigItem(keyName = "heartShower", name = "", description = "", hidden = true)
    default boolean heartShower() { return true; }

    @ConfigItem(keyName = "heartDurationSeconds", name = "", description = "", hidden = true)
    default int heartDurationSeconds() { return 10; }

    @ConfigItem(keyName = "divinePreRemindSeconds", name = "", description = "", hidden = true)
    default int divinePreRemindSeconds() { return 2; }

    @ConfigItem(keyName = "buffPulse", name = "", description = "", hidden = true)
    default int buffPulse() { return 0; }

    @ConfigItem(keyName = "buffReminderColor", name = "", description = "", hidden = true)
    default Color buffReminderColor() { return new Color(65, 215, 145, 200); }

    @ConfigItem(keyName = "buffScreenReminder", name = "", description = "", hidden = true)
    default boolean buffScreenReminder() { return true; }

    @ConfigItem(keyName = "buffShower", name = "", description = "", hidden = true)
    default boolean buffShower() { return true; }

    @ConfigItem(keyName = "buffDurationSeconds", name = "", description = "", hidden = true)
    default int buffDurationSeconds() { return 12; }

    @ConfigItem(keyName = "boostPreRemindSeconds", name = "", description = "", hidden = true)
    default int boostPreRemindSeconds() { return 3; }

    @ConfigItem(keyName = "boostPulse", name = "", description = "", hidden = true)
    default int boostPulse() { return 0; }

    @ConfigItem(keyName = "boostReminderColor", name = "", description = "", hidden = true)
    default Color boostReminderColor() { return new Color(239, 68, 68, 200); }

    @ConfigItem(keyName = "boostGlow", name = "", description = "", hidden = true)
    default boolean boostGlow() { return true; }

    @ConfigItem(keyName = "boostShower", name = "", description = "", hidden = true)
    default boolean boostShower() { return true; }

    @ConfigItem(keyName = "boostDurationSeconds", name = "", description = "", hidden = true)
    default int boostDurationSeconds() { return 10; }

    @ConfigItem(keyName = "spellThrallLeadSeconds", name = "", description = "", hidden = true)
    default int spellThrallLeadSeconds() { return 3; }

    @ConfigItem(keyName = "spellThrallPulse", name = "", description = "", hidden = true)
    default int spellThrallPulse() { return 100; }

    @ConfigItem(keyName = "spellThrallColor", name = "", description = "", hidden = true)
    default Color spellThrallColor() { return new Color(138, 92, 246, 210); }

    @ConfigItem(keyName = "spellThrallGlow", name = "", description = "", hidden = true)
    default boolean spellThrallGlow() { return true; }

    @ConfigItem(keyName = "spellThrallShower", name = "", description = "", hidden = true)
    default boolean spellThrallShower() { return true; }

    @ConfigItem(keyName = "spellThrallSpellbook", name = "", description = "", hidden = true)
    default boolean spellThrallSpellbook() { return true; }

    @ConfigItem(keyName = "spellThrallDurationSeconds", name = "", description = "", hidden = true)
    default int spellThrallDurationSeconds() { return 12; }

    @ConfigItem(keyName = "spellDeathChargeLeadSeconds", name = "", description = "", hidden = true)
    default int spellDeathChargeLeadSeconds() { return 0; }

    @ConfigItem(keyName = "spellDeathChargePulse", name = "", description = "", hidden = true)
    default int spellDeathChargePulse() { return 0; }

    @ConfigItem(keyName = "spellDeathChargeColor", name = "", description = "", hidden = true)
    default Color spellDeathChargeColor() { return new Color(220, 60, 90, 210); }

    @ConfigItem(keyName = "spellDeathChargeGlow", name = "", description = "", hidden = true)
    default boolean spellDeathChargeGlow() { return true; }

    @ConfigItem(keyName = "spellDeathChargeShower", name = "", description = "", hidden = true)
    default boolean spellDeathChargeShower() { return true; }

    @ConfigItem(keyName = "spellDeathChargeSpellbook", name = "", description = "", hidden = true)
    default boolean spellDeathChargeSpellbook() { return true; }

    @ConfigItem(keyName = "spellDeathChargeDurationSeconds", name = "", description = "", hidden = true)
    default int spellDeathChargeDurationSeconds() { return 12; }

    @ConfigItem(keyName = "spellMarkOfDarknessLeadSeconds", name = "", description = "", hidden = true)
    default int spellMarkOfDarknessLeadSeconds() { return 0; }

    @ConfigItem(keyName = "spellMarkOfDarknessPulse", name = "", description = "", hidden = true)
    default int spellMarkOfDarknessPulse() { return 0; }

    @ConfigItem(keyName = "spellMarkOfDarknessColor", name = "", description = "", hidden = true)
    default Color spellMarkOfDarknessColor() { return new Color(80, 175, 255, 210); }

    @ConfigItem(keyName = "spellMarkOfDarknessGlow", name = "", description = "", hidden = true)
    default boolean spellMarkOfDarknessGlow() { return true; }

    @ConfigItem(keyName = "spellMarkOfDarknessShower", name = "", description = "", hidden = true)
    default boolean spellMarkOfDarknessShower() { return true; }

    @ConfigItem(keyName = "spellMarkOfDarknessSpellbook", name = "", description = "", hidden = true)
    default boolean spellMarkOfDarknessSpellbook() { return true; }

    @ConfigItem(keyName = "spellMarkOfDarknessDurationSeconds", name = "", description = "", hidden = true)
    default int spellMarkOfDarknessDurationSeconds() { return 12; }

    @ConfigItem(keyName = "spellWardOfArceuusLeadSeconds", name = "", description = "", hidden = true)
    default int spellWardOfArceuusLeadSeconds() { return 0; }

    @ConfigItem(keyName = "spellWardOfArceuusPulse", name = "", description = "", hidden = true)
    default int spellWardOfArceuusPulse() { return 0; }

    @ConfigItem(keyName = "spellWardOfArceuusColor", name = "", description = "", hidden = true)
    default Color spellWardOfArceuusColor() { return new Color(56, 200, 160, 210); }

    @ConfigItem(keyName = "spellWardOfArceuusGlow", name = "", description = "", hidden = true)
    default boolean spellWardOfArceuusGlow() { return true; }

    @ConfigItem(keyName = "spellWardOfArceuusShower", name = "", description = "", hidden = true)
    default boolean spellWardOfArceuusShower() { return true; }

    @ConfigItem(keyName = "spellWardOfArceuusSpellbook", name = "", description = "", hidden = true)
    default boolean spellWardOfArceuusSpellbook() { return true; }

    @ConfigItem(keyName = "spellWardOfArceuusDurationSeconds", name = "", description = "", hidden = true)
    default int spellWardOfArceuusDurationSeconds() { return 12; }

    @ConfigItem(keyName = "spellShadowVeilLeadSeconds", name = "", description = "", hidden = true)
    default int spellShadowVeilLeadSeconds() { return 0; }

    @ConfigItem(keyName = "spellShadowVeilPulse", name = "", description = "", hidden = true)
    default int spellShadowVeilPulse() { return 100; }

    @ConfigItem(keyName = "spellShadowVeilColor", name = "", description = "", hidden = true)
    default Color spellShadowVeilColor() { return new Color(140, 120, 190, 200); }

    @ConfigItem(keyName = "spellShadowVeilGlow", name = "", description = "", hidden = true)
    default boolean spellShadowVeilGlow() { return true; }

    @ConfigItem(keyName = "spellShadowVeilShower", name = "", description = "", hidden = true)
    default boolean spellShadowVeilShower() { return true; }

    @ConfigItem(keyName = "spellShadowVeilSpellbook", name = "", description = "", hidden = true)
    default boolean spellShadowVeilSpellbook() { return true; }

    @ConfigItem(keyName = "spellShadowVeilDurationSeconds", name = "", description = "", hidden = true)
    default int spellShadowVeilDurationSeconds() { return 12; }

    @ConfigItem(keyName = "spellCorruptionLeadSeconds", name = "", description = "", hidden = true)
    default int spellCorruptionLeadSeconds() { return 0; }

    @ConfigItem(keyName = "spellCorruptionPulse", name = "", description = "", hidden = true)
    default int spellCorruptionPulse() { return 0; }

    @ConfigItem(keyName = "spellCorruptionColor", name = "", description = "", hidden = true)
    default Color spellCorruptionColor() { return new Color(180, 70, 220, 200); }

    @ConfigItem(keyName = "spellCorruptionGlow", name = "", description = "", hidden = true)
    default boolean spellCorruptionGlow() { return true; }

    @ConfigItem(keyName = "spellCorruptionShower", name = "", description = "", hidden = true)
    default boolean spellCorruptionShower() { return true; }

    @ConfigItem(keyName = "spellCorruptionSpellbook", name = "", description = "", hidden = true)
    default boolean spellCorruptionSpellbook() { return true; }

    @ConfigItem(keyName = "spellCorruptionDurationSeconds", name = "", description = "", hidden = true)
    default int spellCorruptionDurationSeconds() { return 12; }

    @ConfigItem(keyName = "spellVengeanceLeadSeconds", name = "", description = "", hidden = true)
    default int spellVengeanceLeadSeconds() { return 0; }

    @ConfigItem(keyName = "spellVengeancePulse", name = "", description = "", hidden = true)
    default int spellVengeancePulse() { return 0; }

    @ConfigItem(keyName = "spellVengeanceColor", name = "", description = "", hidden = true)
    default Color spellVengeanceColor() { return new Color(245, 158, 11, 210); }

    @ConfigItem(keyName = "spellVengeanceGlow", name = "", description = "", hidden = true)
    default boolean spellVengeanceGlow() { return true; }

    @ConfigItem(keyName = "spellVengeanceShower", name = "", description = "", hidden = true)
    default boolean spellVengeanceShower() { return true; }

    @ConfigItem(keyName = "spellVengeanceSpellbook", name = "", description = "", hidden = true)
    default boolean spellVengeanceSpellbook() { return true; }

    @ConfigItem(keyName = "spellVengeanceDurationSeconds", name = "", description = "", hidden = true)
    default int spellVengeanceDurationSeconds() { return 12; }

    @ConfigItem(keyName = "spellVengeanceOtherLeadSeconds", name = "", description = "", hidden = true)
    default int spellVengeanceOtherLeadSeconds() { return 0; }

    @ConfigItem(keyName = "spellVengeanceOtherPulse", name = "", description = "", hidden = true)
    default int spellVengeanceOtherPulse() { return 0; }

    @ConfigItem(keyName = "spellVengeanceOtherColor", name = "", description = "", hidden = true)
    default Color spellVengeanceOtherColor() { return new Color(235, 190, 60, 200); }

    @ConfigItem(keyName = "spellVengeanceOtherGlow", name = "", description = "", hidden = true)
    default boolean spellVengeanceOtherGlow() { return true; }

    @ConfigItem(keyName = "spellVengeanceOtherShower", name = "", description = "", hidden = true)
    default boolean spellVengeanceOtherShower() { return true; }

    @ConfigItem(keyName = "spellVengeanceOtherSpellbook", name = "", description = "", hidden = true)
    default boolean spellVengeanceOtherSpellbook() { return true; }

    @ConfigItem(keyName = "spellVengeanceOtherDurationSeconds", name = "", description = "", hidden = true)
    default int spellVengeanceOtherDurationSeconds() { return 12; }

    @ConfigItem(keyName = "spellChargeLeadSeconds", name = "", description = "", hidden = true)
    default int spellChargeLeadSeconds() { return 0; }

    @ConfigItem(keyName = "spellChargePulse", name = "", description = "", hidden = true)
    default int spellChargePulse() { return 0; }

    @ConfigItem(keyName = "spellChargeColor", name = "", description = "", hidden = true)
    default Color spellChargeColor() { return new Color(250, 204, 21, 200); }

    @ConfigItem(keyName = "spellChargeGlow", name = "", description = "", hidden = true)
    default boolean spellChargeGlow() { return true; }

    @ConfigItem(keyName = "spellChargeShower", name = "", description = "", hidden = true)
    default boolean spellChargeShower() { return true; }

    @ConfigItem(keyName = "spellChargeSpellbook", name = "", description = "", hidden = true)
    default boolean spellChargeSpellbook() { return true; }

    @ConfigItem(keyName = "spellChargeDurationSeconds", name = "", description = "", hidden = true)
    default int spellChargeDurationSeconds() { return 12; }

    @ConfigItem(keyName = "staminaLeadSeconds", name = "", description = "", hidden = true)
    default int staminaLeadSeconds() { return 2; }

    @ConfigItem(keyName = "antifireLeadSeconds", name = "", description = "", hidden = true)
    default int antifireLeadSeconds() { return 5; }

    @ConfigItem(keyName = "raidBoostLeadSeconds", name = "", description = "", hidden = true)
    default int raidBoostLeadSeconds() { return 2; }

    @ConfigItem(keyName = "surgeLeadSeconds", name = "", description = "", hidden = true)
    default int surgeLeadSeconds() { return 0; }

    @ConfigItem(keyName = "goadingLeadSeconds", name = "", description = "", hidden = true)
    default int goadingLeadSeconds() { return 0; }

    @ConfigItem(keyName = "prayerRegenerationLeadSeconds", name = "", description = "", hidden = true)
    default int prayerRegenerationLeadSeconds() { return 2; }

    @ConfigItem(keyName = "otherPotionLeadSeconds", name = "", description = "", hidden = true)
    default int otherPotionLeadSeconds() { return 0; }

    /** Every testing switch; reset on startup so none survives a restart. */
    String[] DEBUG_KEYS = {
        "debugSimulateCombat",
        "debugTriggerSpellCooldowns",
        "debugTriggerPotionCooldowns",
        "debugPreviewInventory",
        "debugPreviewSpellGrid",
    };
}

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
    // What applies to more than one warning. Everything about a single one is set in the side panel (see the hidden
    // items at the end), and so are visual styles and custom messages.
    // =========================================================================

    @ConfigSection(name = "General Display", description = "Settings for every warning at once. Which warnings you get, their notifications and their look are in the Combat Auras side panel.", position = 0)
    String generalDisplaySection = "generalDisplaySection";

    @ConfigSection(name = "Inventory Items", description = "Which cooldowns and delays show on your items, and how they are drawn.", position = 1, closedByDefault = true)
    String inventoryStyleSection = "inventoryStyleSection";

    @ConfigSection(name = "Spells & Spec Orb", description = "When to remind you about spells, and how the spellbook, the Magic tab and the special attack orb are drawn.", position = 2, closedByDefault = true)
    String spellbookSection = "spellbookSection";

    @ConfigSection(name = "Testing", description = "Try things out at a bank. These switch themselves off when you restart. To see one warning, use Preview in the side panel.", position = 3, closedByDefault = true)
    String testingSection = "testingSection";

    // ---- General Display

    @ConfigItem(keyName = "allowScreenGlows", name = "Allow screen glows", description = "Master switch for every screen-edge glow and tint. Turn off to keep only icons/item highlights.", section = generalDisplaySection, position = 0)
    default boolean allowScreenGlows() { return true; }

    @ConfigItem(keyName = "allowIconShowers", name = "Allow icon showers", description = "Master switch for every showering icon. Turn off to keep only glows.", section = generalDisplaySection, position = 1)
    default boolean allowIconShowers() { return true; }

    @ConfigItem(keyName = "allowItemGlows", name = "Allow item & spellbook glows", description = "Master switch for outlines/glows on inventory items, spell icons, the Magic tab and the spec orb.", section = generalDisplaySection, position = 2)
    default boolean allowItemGlows() { return true; }

    @Range(min = 25, max = 200)
    @Units(Units.PERCENT)
    @ConfigItem(keyName = "iconGlowStrength", name = "Item & spellbook glow strength", description = "Strength of glows and outlines on inventory items, spell icons, the Magic tab and the spec orb. Above 100% layers the glow for extra brightness.", section = generalDisplaySection, position = 3)
    default int iconGlowStrength() { return 100; }

    @ConfigItem(keyName = "glowColorMode", name = "Glow colour mixing", description = "When several warnings are active: blend their colours, or use the strongest warning's colour.", section = generalDisplaySection, position = 4)
    default GlowColorMode glowColorMode() { return GlowColorMode.BLEND; }

    @Range(min = 1, max = 36)
    @ConfigItem(keyName = "spellShowerMaxIcons", name = "Shower max icons", description = "Maximum simultaneous showering icons across all active warnings.", section = generalDisplaySection, position = 5)
    default int spellShowerMaxIcons() { return 12; }

    @Range(min = 16, max = 48)
    @ConfigItem(keyName = "spellShowerIconSize", name = "Shower icon size (px)", description = "Rendered pixel size of showering icons.", section = generalDisplaySection, position = 6)
    default int spellShowerIconSize() { return 22; }

    // ---- Inventory Items

    @ConfigItem(keyName = "potionEffectsEnabled", name = "Potion timers", description = "Track potion effects (antifire, stamina, divine, anti-venom...) and show them on the items.", section = inventoryStyleSection, position = 0)
    default boolean potionEffectsEnabled() { return true; }

    @ConfigItem(keyName = "potionCooldownsEnabled", name = "Surge potion cooldown", description = "Show the Surge potion cooldown on the item.", section = inventoryStyleSection, position = 1)
    default boolean potionCooldownsEnabled() { return true; }

    @ConfigItem(keyName = "raidPotionsEnabled", name = "Raid supplies", description = "Show timers for overloads, smelling salts, liquid adrenaline, silk dressings and blessed crystal scarabs on the items.", section = inventoryStyleSection, position = 2)
    default boolean raidPotionsEnabled() { return true; }

    @ConfigItem(keyName = "foodCooldownsEnabled", name = "Eat & drink delays", description = "Show 3-tick eat, combo-eat and potion locks on inventory items.", section = inventoryStyleSection, position = 3)
    default boolean foodCooldownsEnabled() { return true; }

    @ConfigItem(keyName = "hunterMeatHealRing", name = "Hunter meat second heal", description = "After eating Hunter meat, count down its delayed second heal (7 ticks) on the item. Eating more Hunter meat before it lands replaces it. The eat delay itself is the normal 3 ticks.", section = inventoryStyleSection, position = 4)
    default boolean hunterMeatHealRing() { return true; }

    @ConfigItem(keyName = "hunterHealStyle", name = "Second heal style", description = "Draining outline: a thin outline around the meat that drains downward.<br>Outline after eat delay: the same outline, only once you can eat again.<br>Shrinking bar: a small bar under the meat that closes in on its center.", section = inventoryStyleSection, position = 5)
    default HunterHealStyle hunterHealStyle() { return HunterHealStyle.OUTLINE; }

    @ConfigItem(keyName = "displayMode", name = "Cooldown style", description = "How cooldowns are rendered over inventory items.", section = inventoryStyleSection, position = 6)
    default DisplayMode displayMode() { return DisplayMode.ITEM_FILL; }

    @Alpha
    @ConfigItem(keyName = "cooldownOverlayColor", name = "Cooldown tint", description = "Color used for inventory item cooldown fills/circles.", section = inventoryStyleSection, position = 7)
    default Color cooldownOverlayColor() { return new Color(0, 0, 0, 140); }

    @ConfigItem(keyName = "showCooldownTimer", name = "Show timer text", description = "Draw remaining seconds over inventory items on cooldown.", section = inventoryStyleSection, position = 8)
    default boolean showCooldownTimer() { return true; }

    @ConfigItem(keyName = "readyStyle", name = "Ready animation", description = "Single flash: one fade-out. Pulse: repeating. Solid: steady. None: no ready highlight.", section = inventoryStyleSection, position = 9)
    default ReadyStyle readyStyle() { return ReadyStyle.PULSE; }

    @ConfigItem(keyName = "borderStyle", name = "Ready border", description = "Outline style around inventory items whose cooldown just finished.", section = inventoryStyleSection, position = 10)
    default BorderStyle borderStyle() { return BorderStyle.BREATHING_GLOW; }

    @ConfigItem(keyName = "animationMode", name = "Ready duration", description = "Timed: highlight for the duration below after the cooldown ends. Permanent: until the item is used again.", section = inventoryStyleSection, position = 11)
    default AnimationMode animationMode() { return AnimationMode.TIMED; }

    @Range(min = 1, max = 60)
    @Units(Units.SECONDS)
    @ConfigItem(keyName = "readyDurationSeconds", name = "Timed duration", description = "How long the ready highlight lasts when Ready duration is Timed.", section = inventoryStyleSection, position = 12)
    default int readyDurationSeconds() { return 4; }

    @Alpha
    @ConfigItem(keyName = "readyColor", name = "Ready color", description = "Color used for inventory item ready flash/outline.", section = inventoryStyleSection, position = 13)
    default Color readyColor() { return new Color(0, 255, 48, 210); }

    @ConfigItem(keyName = "lowPrayerInventoryGlow", name = "Glow prayer restores", description = "Highlight prayer-restoring potions in your inventory when prayer is low.", section = inventoryStyleSection, position = 14)
    default boolean lowPrayerInventoryGlow() { return true; }

    @ConfigItem(keyName = "lowPrayerGlowAnimation", name = "Prayer restore animation", description = "Pulse: the inventory restore glow pulses (its depth follows the Default style's Motion strength). Steady: constant strength.", section = inventoryStyleSection, position = 15)
    default GlowAnimation lowPrayerGlowAnimation() { return GlowAnimation.PULSE; }

    // ---- Spells & Spec Orb

    @ConfigItem(keyName = "spellsEnabled", name = "Track spells", description = "Turn every spell cooldown, glow and reminder on or off at once. Each spell also has its own switch in the side panel.", section = spellbookSection, position = 0)
    default boolean spellsEnabled() { return true; }

    @ConfigItem(keyName = "spellOnlyInCombat", name = "Only remind in combat", description = "Only show expired spell/buff reminders while in combat.", section = spellbookSection, position = 1)
    default boolean spellOnlyInCombat() { return true; }

    @ConfigItem(keyName = "spellOnlyRemindAfterCast", name = "Only remind after cast", description = "Only remind when a spell expires after you cast it (prevents alerts on combat start for uncast spells).", section = spellbookSection, position = 2)
    default boolean spellOnlyRemindAfterCast() { return true; }

    @Range(min = 5, max = 600)
    @Units(Units.SECONDS)
    @ConfigItem(keyName = "combatBreakReRemindSeconds", name = "Combat break re-remind", description = "After this long out of combat (counted from when combat ends, about 10 s after your last hit), re-entering combat shows ready-spell reminders again. Short enough to re-arm between boss kills or raid rooms.", section = spellbookSection, position = 3)
    default int combatBreakReRemindSeconds() { return 120; }

    @ConfigItem(keyName = "spellCooldownDisplayMode", name = "Spell cooldown style", description = "How remaining recast time is drawn over spell widgets.", section = spellbookSection, position = 4)
    default SpellCooldownDisplayMode spellCooldownDisplayMode() { return SpellCooldownDisplayMode.FILL_AND_TEXT; }

    @Alpha
    @ConfigItem(keyName = "spellCooldownOverlayColor", name = "Spell cooldown tint", description = "Translucent tint drawn over spells while on cooldown.", section = spellbookSection, position = 5)
    default Color spellCooldownOverlayColor() { return new Color(0, 0, 0, 145); }

    @ConfigItem(keyName = "spellbookTabGlow", name = "Glow Magic tab", description = "Glow the Magic spellbook book icon when any tracked spell is ready.", section = spellbookSection, position = 6)
    default boolean spellbookTabGlow() { return true; }

    @ConfigItem(keyName = "spellBorderStyle", name = "Spellbook glow style", description = "Glow style for ready spells and the Magic tab (independent of the inventory ready border).", section = spellbookSection, position = 7)
    default BorderStyle spellBorderStyle() { return BorderStyle.BREATHING_GLOW; }

    @ConfigItem(keyName = "spellGlowAnimation", name = "Spellbook glow animation", description = "Pulse: the spell and Magic tab glow pulses (its depth follows the Default style's Motion strength). Steady: constant strength.", section = spellbookSection, position = 8)
    default GlowAnimation spellGlowAnimation() { return GlowAnimation.PULSE; }

    @ConfigItem(keyName = "specOrbStyle", name = "Spec orb glow style", description = "Glow style around the special attack orb when it is ready. None turns it off.", section = spellbookSection, position = 9)
    default BorderStyle specOrbStyle() { return BorderStyle.SOFT_GLOW; }

    @ConfigItem(keyName = "specOrbAnimation", name = "Spec orb glow animation", description = "Pulse: the spec orb glow pulses (its depth follows the Default style's Motion strength). Steady: constant strength.", section = spellbookSection, position = 10)
    default GlowAnimation specOrbAnimation() { return GlowAnimation.PULSE; }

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
    // Everything about one warning, edited in the side panel's Warnings tab (settings/WarningSettings), so hidden here.
    // Being ordinary settings, they follow the profile and Reset.
    // =========================================================================

    @ConfigItem(keyName = "lowHealthEnabled", name = "", description = "", hidden = true)
    default boolean lowHealthEnabled() { return true; }

    @ConfigItem(keyName = "lowHealthThreshold", name = "", description = "", hidden = true)
    default int lowHealthThreshold() { return 15; }

    @ConfigItem(keyName = "lowHealthEscalation", name = "", description = "", hidden = true)
    default int lowHealthEscalation() { return 60; }

    @ConfigItem(keyName = "lowPrayerEnabled", name = "", description = "", hidden = true)
    default boolean lowPrayerEnabled() { return true; }

    @ConfigItem(keyName = "lowPrayerThreshold", name = "", description = "", hidden = true)
    default int lowPrayerThreshold() { return 10; }

    @ConfigItem(keyName = "lowPrayerEscalation", name = "", description = "", hidden = true)
    default int lowPrayerEscalation() { return 60; }

    @ConfigItem(keyName = "prayerActiveOnly", name = "", description = "", hidden = true)
    default boolean prayerActiveOnly() { return true; }

    @ConfigItem(keyName = "damageFeedbackEnabled", name = "", description = "", hidden = true)
    default boolean damageFeedbackEnabled() { return true; }

    @ConfigItem(keyName = "damageMinAmount", name = "", description = "", hidden = true)
    default int damageMinAmount() { return 0; }

    @ConfigItem(keyName = "damageScaleWithHp", name = "", description = "", hidden = true)
    default boolean damageScaleWithHp() { return true; }

    @ConfigItem(keyName = "poisonEnabled", name = "", description = "", hidden = true)
    default boolean poisonEnabled() { return true; }

    @ConfigItem(keyName = "remindAntipoison", name = "", description = "", hidden = true)
    default boolean remindAntipoison() { return true; }

    @ConfigItem(keyName = "venomEnabled", name = "", description = "", hidden = true)
    default boolean venomEnabled() { return true; }

    @ConfigItem(keyName = "remindAntivenom", name = "", description = "", hidden = true)
    default boolean remindAntivenom() { return true; }

    @ConfigItem(keyName = "diseaseEnabled", name = "", description = "", hidden = true)
    default boolean diseaseEnabled() { return true; }

    @ConfigItem(keyName = "idleEnabled", name = "", description = "", hidden = true)
    default boolean idleEnabled() { return true; }

    @ConfigItem(keyName = "idleOnlyInCombat", name = "", description = "", hidden = true)
    default boolean idleOnlyInCombat() { return false; }

    @ConfigItem(keyName = "idleStartSeconds", name = "", description = "", hidden = true)
    default int idleStartSeconds() { return 5; }

    @ConfigItem(keyName = "idleCriticalSeconds", name = "", description = "", hidden = true)
    default int idleCriticalSeconds() { return 8; }

    @ConfigItem(keyName = "specEnabled", name = "", description = "", hidden = true)
    default boolean specEnabled() { return false; }

    @ConfigItem(keyName = "specThresholdPercent", name = "", description = "", hidden = true)
    default int specThresholdPercent() { return 100; }

    @ConfigItem(keyName = "specOnlyInCombat", name = "", description = "", hidden = true)
    default boolean specOnlyInCombat() { return true; }

    @ConfigItem(keyName = "lowRunEnabled", name = "", description = "", hidden = true)
    default boolean lowRunEnabled() { return true; }

    @ConfigItem(keyName = "lowRunThreshold", name = "", description = "", hidden = true)
    default int lowRunThreshold() { return 10; }

    @ConfigItem(keyName = "lowRunOnlyInCombat", name = "", description = "", hidden = true)
    default boolean lowRunOnlyInCombat() { return false; }

    @ConfigItem(keyName = "spellThrallEnabled", name = "", description = "", hidden = true)
    default boolean spellThrallEnabled() { return true; }

    @ConfigItem(keyName = "thrallRemindOnCombatStart", name = "", description = "", hidden = true)
    default boolean thrallRemindOnCombatStart() { return true; }

    @ConfigItem(keyName = "spellDeathChargeEnabled", name = "", description = "", hidden = true)
    default boolean spellDeathChargeEnabled() { return true; }

    @ConfigItem(keyName = "spellMarkOfDarknessEnabled", name = "", description = "", hidden = true)
    default boolean spellMarkOfDarknessEnabled() { return true; }

    @ConfigItem(keyName = "spellWardOfArceuusEnabled", name = "", description = "", hidden = true)
    default boolean spellWardOfArceuusEnabled() { return false; }

    @ConfigItem(keyName = "spellShadowVeilEnabled", name = "", description = "", hidden = true)
    default boolean spellShadowVeilEnabled() { return true; }

    @ConfigItem(keyName = "spellShadowVeilContext", name = "", description = "", hidden = true)
    default ReminderContext spellShadowVeilContext() { return ReminderContext.THIEVING; }

    @ConfigItem(keyName = "spellCorruptionEnabled", name = "", description = "", hidden = true)
    default boolean spellCorruptionEnabled() { return false; }

    @ConfigItem(keyName = "spellVengeanceEnabled", name = "", description = "", hidden = true)
    default boolean spellVengeanceEnabled() { return true; }

    @ConfigItem(keyName = "spellChargeEnabled", name = "", description = "", hidden = true)
    default boolean spellChargeEnabled() { return false; }

    @ConfigItem(keyName = "spellChargeNeedsGodCape", name = "", description = "", hidden = true)
    default boolean spellChargeNeedsGodCape() { return true; }

    @ConfigItem(keyName = "boostPotionsEnabled", name = "", description = "", hidden = true)
    default boolean boostPotionsEnabled() { return true; }

    @ConfigItem(keyName = "boostRedoseAttack", name = "", description = "", hidden = true)
    default int boostRedoseAttack() { return 5; }

    @ConfigItem(keyName = "boostRedoseStrength", name = "", description = "", hidden = true)
    default int boostRedoseStrength() { return 5; }

    @ConfigItem(keyName = "boostRedoseDefence", name = "", description = "", hidden = true)
    default int boostRedoseDefence() { return 5; }

    @ConfigItem(keyName = "boostRedoseRanged", name = "", description = "", hidden = true)
    default int boostRedoseRanged() { return 3; }

    @ConfigItem(keyName = "boostRedoseMagic", name = "", description = "", hidden = true)
    default int boostRedoseMagic() { return 5; }

    @ConfigItem(keyName = "boostOnlyInCombat", name = "", description = "", hidden = true)
    default boolean boostOnlyInCombat() { return true; }

    @ConfigItem(keyName = "boostAfterDrain", name = "", description = "", hidden = true)
    default DrainReminder boostAfterDrain() { return DrainReminder.OUTLINE; }

    @ConfigItem(keyName = "unpottedEnabled", name = "", description = "", hidden = true)
    default boolean unpottedEnabled() { return false; }

    @ConfigItem(keyName = "unpottedThreshold", name = "", description = "", hidden = true)
    default int unpottedThreshold() { return 1; }

    @ConfigItem(keyName = "heartsEnabled", name = "", description = "", hidden = true)
    default boolean heartsEnabled() { return true; }

    @ConfigItem(keyName = "heartOnlyInCombat", name = "", description = "", hidden = true)
    default boolean heartOnlyInCombat() { return false; }

    @ConfigItem(keyName = "potionRemindersEnabled", name = "", description = "", hidden = true)
    default boolean potionRemindersEnabled() { return true; }

    @ConfigItem(keyName = "buffOnlyInCombat", name = "", description = "", hidden = true)
    default boolean buffOnlyInCombat() { return true; }

    @ConfigItem(keyName = "remindStamina", name = "", description = "", hidden = true)
    default boolean remindStamina() { return true; }

    @ConfigItem(keyName = "remindAntifire", name = "", description = "", hidden = true)
    default boolean remindAntifire() { return true; }

    @ConfigItem(keyName = "remindDivine", name = "", description = "", hidden = true)
    default boolean remindDivine() { return true; }

    @ConfigItem(keyName = "remindRaidBoosts", name = "", description = "", hidden = true)
    default boolean remindRaidBoosts() { return true; }

    @ConfigItem(keyName = "remindSurge", name = "", description = "", hidden = true)
    default boolean remindSurge() { return true; }

    @ConfigItem(keyName = "remindGoading", name = "", description = "", hidden = true)
    default boolean remindGoading() { return true; }

    @ConfigItem(keyName = "remindPrayerRegeneration", name = "", description = "", hidden = true)
    default boolean remindPrayerRegeneration() { return true; }

    @ConfigItem(keyName = "remindOtherPotions", name = "", description = "", hidden = true)
    default boolean remindOtherPotions() { return true; }

    @ConfigItem(keyName = "lowHealthNotification", name = "", description = "", hidden = true)
    default Notification lowHealthNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "lowPrayerNotification", name = "", description = "", hidden = true)
    default Notification lowPrayerNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "poisonNotification", name = "", description = "", hidden = true)
    default Notification poisonNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "venomNotification", name = "", description = "", hidden = true)
    default Notification venomNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "diseaseNotification", name = "", description = "", hidden = true)
    default Notification diseaseNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "idleNotification", name = "", description = "", hidden = true)
    default Notification idleNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "specNotification", name = "", description = "", hidden = true)
    default Notification specNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "lowRunNotification", name = "", description = "", hidden = true)
    default Notification lowRunNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "unpottedNotification", name = "", description = "", hidden = true)
    default Notification unpottedNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "heartNotification", name = "", description = "", hidden = true)
    default Notification heartNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "buffNotification", name = "", description = "", hidden = true)
    default Notification buffNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "boostNotification", name = "", description = "", hidden = true)
    default Notification boostNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "spellThrallNotification", name = "", description = "", hidden = true)
    default Notification spellThrallNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "spellDeathChargeNotification", name = "", description = "", hidden = true)
    default Notification spellDeathChargeNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "spellMarkOfDarknessNotification", name = "", description = "", hidden = true)
    default Notification spellMarkOfDarknessNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "spellWardOfArceuusNotification", name = "", description = "", hidden = true)
    default Notification spellWardOfArceuusNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "spellShadowVeilNotification", name = "", description = "", hidden = true)
    default Notification spellShadowVeilNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "spellCorruptionNotification", name = "", description = "", hidden = true)
    default Notification spellCorruptionNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "spellVengeanceNotification", name = "", description = "", hidden = true)
    default Notification spellVengeanceNotification() { return Notification.OFF; }

    @ConfigItem(keyName = "spellChargeNotification", name = "", description = "", hidden = true)
    default Notification spellChargeNotification() { return Notification.OFF; }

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

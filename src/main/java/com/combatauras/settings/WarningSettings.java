package com.combatauras.settings;

import com.combatauras.config.CombatAurasConfig;
import com.combatauras.model.DrainReminder;
import com.combatauras.model.ReminderContext;
import com.combatauras.style.StyleUse;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.runelite.client.config.Notification;

/**
 * Everything the side panel's Warnings tab edits for one warning: whether it is on, when it shows, its notification and
 * how it looks. These are items of {@link CombatAurasConfig} that its settings page hides, so each one has a key to
 * save it under and a getter to read it with; a unit test checks that the two agree.
 */
public final class WarningSettings
{
    private static final int MAX_LEAD_SECONDS = 60;
    private static final int MAX_DURATION_SECONDS = 120;
    private static final int MAX_REDOSE_LEVEL = 30;
    private static final String ONLY_IN_COMBAT = "Only in combat";
    private static final Map<StyleUse, WarningSettings> ALL = new EnumMap<>(StyleUse.class);

    public static final class Item<T>
    {
        public final String key;
        public final String label;
        public final String description;
        /** For numbers. */
        public final int min;
        public final int max;
        /** For a pick from a list, else null. */
        public final T[] choices;
        private final Function<CombatAurasConfig, T> getter;

        private Item(String key, String label, String description, int min, int max, T[] choices, Function<CombatAurasConfig, T> getter)
        {
            this.key = key;
            this.label = label;
            this.description = description;
            this.min = min;
            this.max = max;
            this.choices = choices;
            this.getter = getter;
        }

        private Item(String key, String label, String description, Function<CombatAurasConfig, T> getter)
        {
            this(key, label, description, 0, 0, null, getter);
        }

        public T get(CombatAurasConfig config)
        {
            return getter.apply(config);
        }
    }

    public final Item<Boolean> enabled;
    /** When it shows and for how long: on/off, numbers and picks from a list. */
    public final List<Item<?>> when;
    /** Null for one that has none. */
    public final Item<Notification> notification;
    public final Item<Color> color;
    /** Screen glow and shower, then the spellbook glow for a spell. */
    public final List<Item<Boolean>> toggles;
    /** How strong its glow is. */
    public final List<Item<Integer>> strengths;
    private final Bindings.Look look;
    private final List<Item<?>> editableWhen = new ArrayList<>();
    private final List<Item<Boolean>> editableToggles = new ArrayList<>();
    private final List<Item<Integer>> editableStrengths = new ArrayList<>();

    static
    {
        warning(StyleUse.LOW_HEALTH, "Warn when your HP is low.", "lowHealthEnabled", "lowHealthColor", "lowHealthGlow", "lowHealthShower",
            "lowHealthNotification", CombatAurasConfig::lowHealthNotification)
            .number("lowHealthThreshold", "Threshold (%)", "Warn below this percentage of your HP.", 5, 95, CombatAurasConfig::lowHealthThreshold)
            .number("lowHealthEscalation", "Escalation (%)", "How much stronger it gets as your HP drops further.", 0, 100, CombatAurasConfig::lowHealthEscalation)
            .duration("lowHealthDurationSeconds").pulse("healthPulseStrength");
        warning(StyleUse.DAMAGE, "Flash when you take damage.", "damageFeedbackEnabled", "damageFlashColor", "damageGlow", "damageShower", null, null)
            .number("damageMinAmount", "Minimum hit", "Only flash for hits of at least this much damage. 0 flashes for every hit.", 0, 99, CombatAurasConfig::damageMinAmount)
            .flag("damageScaleWithHp", "Scale by max HP", "Flash strength follows the hit as a share of your max HP, so a 20 at 40 HP looks like a 50 at 99 HP. Off uses a fixed scale.", CombatAurasConfig::damageScaleWithHp)
            .strength("damageFeedbackStrength", "Strength (%)", "How strong the flash is.", 0, 100, CombatAurasConfig::damageFeedbackStrength)
            .strength("damageFeedbackDuration", "Fade time (ms)", "How long the flash takes to fade.", 100, 2000, CombatAurasConfig::damageFeedbackDuration);
        warning(StyleUse.LOW_PRAYER, "Warn when your prayer is low.", "lowPrayer", CombatAurasConfig::lowPrayerNotification)
            .number("lowPrayerThreshold", "Threshold (%)", "Warn below this percentage of your prayer.", 5, 95, CombatAurasConfig::lowPrayerThreshold)
            .number("lowPrayerEscalation", "Escalation (%)", "How much stronger it gets as your prayer drops further.", 0, 100, CombatAurasConfig::lowPrayerEscalation)
            .flag("prayerActiveOnly", "Only while praying", "Only warn while at least one prayer is on.", CombatAurasConfig::prayerActiveOnly)
            .duration("lowPrayerDurationSeconds");
        warning(StyleUse.POISON, "Warn while you are poisoned.", "poison", CombatAurasConfig::poisonNotification)
            .flag("remindAntipoison", "When immunity ends", "Also warn when antipoison, antidote or sanfew protection runs out.", CombatAurasConfig::remindAntipoison)
            .lead("antipoisonLeadSeconds", "Early: Immunity", CombatAurasConfig::antipoisonLeadSeconds)
            .duration("poisonDurationSeconds");
        warning(StyleUse.VENOM, "Warn while you are envenomed.", "venom", CombatAurasConfig::venomNotification)
            .flag("remindAntivenom", "When immunity ends", "Also warn when anti-venom protection runs out.", CombatAurasConfig::remindAntivenom)
            .lead("antivenomLeadSeconds", "Early: Immunity", CombatAurasConfig::antivenomLeadSeconds)
            .duration("venomDurationSeconds");
        warning(StyleUse.DISEASE, "Warn while you are diseased.", "disease", CombatAurasConfig::diseaseNotification)
            .duration("diseaseDurationSeconds");
        warning(StyleUse.IDLE, "Warn when you stop skilling or fighting.", "idleEnabled", "idleColor", "idleGlow", "idleShower",
            "idleNotification", CombatAurasConfig::idleNotification)
            .flag("idleOnlyInCombat", ONLY_IN_COMBAT, "Only warn while in combat.", CombatAurasConfig::idleOnlyInCombat)
            .number("idleStartSeconds", "Starts after", "Seconds after you stop before it starts to show.", 1, 299, CombatAurasConfig::idleStartSeconds)
            .number("idleCriticalSeconds", "Full after", "Seconds after you stop before it is at full strength. The notification is sent then.", 2, 300, CombatAurasConfig::idleCriticalSeconds)
            .number("idleAutoHideSeconds", "Duration", "Seconds it stays at full strength before it hides. 0 keeps it up until you do something.",
                0, MAX_DURATION_SECONDS, CombatAurasConfig::idleAutoHideSeconds)
            .pulse("idlePulse");
        warning(StyleUse.SPEC_READY, "Remind you when your special attack is ready.", "spec", CombatAurasConfig::specNotification)
            .number("specThresholdPercent", "Threshold (%)", "Remind from this much special attack energy.", 10, 100, CombatAurasConfig::specThresholdPercent)
            .flag("specOnlyInCombat", ONLY_IN_COMBAT, "Only remind while in combat.", CombatAurasConfig::specOnlyInCombat)
            .duration("specDurationSeconds");
        warning(StyleUse.LOW_RUN, "Warn when your run energy is low.", "lowRun", CombatAurasConfig::lowRunNotification)
            .number("lowRunThreshold", "Threshold (%)", "Warn below this much run energy.", 5, 95, CombatAurasConfig::lowRunThreshold)
            .flag("lowRunOnlyInCombat", ONLY_IN_COMBAT, "Only warn while in combat.", CombatAurasConfig::lowRunOnlyInCombat)
            .duration("lowRunDurationSeconds");
        warning(StyleUse.UNPOTTED, "Warn when you gain combat XP without a stat boost. Alching and utility spells don't count.",
            "unpottedEnabled", "unpottedColor", "unpottedGlow", "unpottedShower", "unpottedNotification", CombatAurasConfig::unpottedNotification)
            .number("unpottedThreshold", "Boost threshold", "Warn when your level is boosted by this much or less.", 0, 10, CombatAurasConfig::unpottedThreshold)
            .number("unpottedAlertDurationSeconds", "Duration", "Seconds it stays up unless you drink a boost.",
                3, 60, CombatAurasConfig::unpottedAlertDurationSeconds)
            .pulse("unpottedPulse");
        warning(StyleUse.HEART, "Track the Imbued and Saturated Heart: their cooldown on the item, and this reminder when it ends.",
            "heartsEnabled", "heartReminderColor", "heartScreenReminder", "heartShower", "heartNotification", CombatAurasConfig::heartNotification)
            .flag("heartOnlyInCombat", ONLY_IN_COMBAT, "Only remind while in combat.", CombatAurasConfig::heartOnlyInCombat)
            .lead("heartPreRemindSeconds", "Warn early", CombatAurasConfig::heartPreRemindSeconds)
            .duration("heartDurationSeconds").pulse("heartPulse");
        warning(StyleUse.POTIONS, "Remind you when the potions ticked here run out. Their timers show on the items either way.",
            "potionRemindersEnabled", "buffReminderColor", "buffScreenReminder", "buffShower", "buffNotification", CombatAurasConfig::buffNotification)
            .flag("buffOnlyInCombat", ONLY_IN_COMBAT, "Only remind while in combat.", CombatAurasConfig::buffOnlyInCombat)
            .flag("remindStamina", "Stamina", "Remind when a stamina potion runs out.", CombatAurasConfig::remindStamina)
            .flag("remindAntifire", "Antifire", "Remind when antifire or super antifire runs out.", CombatAurasConfig::remindAntifire)
            .flag("remindDivine", "Divine potions", "Remind when a divine potion runs out.", CombatAurasConfig::remindDivine)
            .flag("remindRaidBoosts", "Overload and salts", "Remind when an overload or smelling salts run out. Needs Raid supplies under Inventory Items in the plugin's settings.", CombatAurasConfig::remindRaidBoosts)
            .flag("remindSurge", "Surge", "Remind when the surge potion can be used again. Needs Surge potion cooldown under Inventory Items in the plugin's settings.", CombatAurasConfig::remindSurge)
            .flag("remindGoading", "Goading", "Remind when a goading potion runs out.", CombatAurasConfig::remindGoading)
            .flag("remindPrayerRegeneration", "Prayer regeneration", "Remind when a prayer regeneration potion runs out.", CombatAurasConfig::remindPrayerRegeneration)
            .flag("remindOtherPotions", "Other potions", "Remind when Menaphite remedy, moonlight potions or other raid supplies run out.", CombatAurasConfig::remindOtherPotions)
            .lead("staminaLeadSeconds", "Early: Stamina", CombatAurasConfig::staminaLeadSeconds)
            .lead("antifireLeadSeconds", "Early: Antifire", CombatAurasConfig::antifireLeadSeconds)
            .lead("divinePreRemindSeconds", "Early: Divine", CombatAurasConfig::divinePreRemindSeconds)
            .lead("raidBoostLeadSeconds", "Early: Overload", CombatAurasConfig::raidBoostLeadSeconds)
            .lead("surgeLeadSeconds", "Early: Surge", CombatAurasConfig::surgeLeadSeconds)
            .lead("goadingLeadSeconds", "Early: Goading", CombatAurasConfig::goadingLeadSeconds)
            .lead("prayerRegenerationLeadSeconds", "Early: Prayer regen", CombatAurasConfig::prayerRegenerationLeadSeconds)
            .lead("otherPotionLeadSeconds", "Early: Other", CombatAurasConfig::otherPotionLeadSeconds)
            .duration("buffDurationSeconds").pulse("buffPulse");
        warning(StyleUse.BOOSTS, "Remind you to drink another dose of a combat boost potion (Preserve-aware).",
            "boostPotionsEnabled", "boostReminderColor", "boostGlow", "boostShower", "boostNotification", CombatAurasConfig::boostNotification)
            .flag("boostOnlyInCombat", ONLY_IN_COMBAT, "Only remind while in combat.", CombatAurasConfig::boostOnlyInCombat)
            .redose("boostRedoseAttack", "Attack", CombatAurasConfig::boostRedoseAttack)
            .redose("boostRedoseStrength", "Strength", CombatAurasConfig::boostRedoseStrength)
            .redose("boostRedoseDefence", "Defence", CombatAurasConfig::boostRedoseDefence)
            .redose("boostRedoseRanged", "Ranged", CombatAurasConfig::boostRedoseRanged)
            .redose("boostRedoseMagic", "Magic", CombatAurasConfig::boostRedoseMagic)
            .choice("boostAfterDrain", "After a brew drain", "What shows when a brew or other drain (not decay) takes a boost below its re-dose level.",
                DrainReminder.values(), CombatAurasConfig::boostAfterDrain)
            .lead("boostPreRemindSeconds", "Warn early", CombatAurasConfig::boostPreRemindSeconds)
            .duration("boostDurationSeconds").pulse("boostPulse");
        spell(StyleUse.THRALL, "spellThrall")
            .flag("thrallRemindOnCombatStart", "When combat starts", "Also remind as soon as combat starts, even before your first cast.", CombatAurasConfig::thrallRemindOnCombatStart);
        spell(StyleUse.DEATH_CHARGE, "spellDeathCharge");
        spell(StyleUse.MARK_OF_DARKNESS, "spellMarkOfDarkness");
        spell(StyleUse.WARD_OF_ARCEUUS, "spellWardOfArceuus");
        spell(StyleUse.SHADOW_VEIL, "spellShadowVeil")
            .choice("spellShadowVeilContext", "Remind when", "Shadow Veil makes failed pickpockets rarer, so by default it only reminds you while you pickpocket (within about a minute of a Pickpocket click).",
                ReminderContext.values(), CombatAurasConfig::spellShadowVeilContext);
        spell(StyleUse.CORRUPTION, "spellCorruption");
        spell(StyleUse.VENGEANCE, "spellVengeance");
        spell(StyleUse.CHARGE, "spellCharge")
            .flag("spellChargeNeedsGodCape", "Only with god cape", "Only remind while you wear a god cape, since Charge does nothing without one.", CombatAurasConfig::spellChargeNeedsGodCape);
    }

    public static WarningSettings of(StyleUse use)
    {
        return ALL.get(use);
    }

    private WarningSettings(Bindings.Look look, String description, String enabled, String color, String glow, String shower,
        String notification, Function<CombatAurasConfig, Notification> notificationGetter)
    {
        this.look = look;
        this.enabled = new Item<>(enabled, "Enable", description, look.enabled::test);
        this.notification = notification == null ? null : new Item<>(notification, "Notification",
            "Also send a RuneLite notification: a sound, tray message or flash, as set up in the RuneLite settings.", notificationGetter);
        this.color = new Item<>(color, "Color", "Color of its glow, on the screen and on items or spells.", look.color);
        toggle(glow, "Screen glow", "Glow the edges of the screen.", look.glow::test);
        toggle(shower, "Shower icon", "Shower its icon across the screen.", look.shower::test);
        when = Collections.unmodifiableList(editableWhen);
        toggles = Collections.unmodifiableList(editableToggles);
        strengths = Collections.unmodifiableList(editableStrengths);
    }

    private static WarningSettings warning(StyleUse use, String description, String enabled, String color, String glow, String shower,
        String notification, Function<CombatAurasConfig, Notification> notificationGetter)
    {
        WarningSettings s = new WarningSettings(Bindings.look(use), description, enabled, color, glow, shower, notification, notificationGetter);
        ALL.put(use, s);
        return s;
    }

    /** One whose keys all start the same. */
    private static WarningSettings warning(StyleUse use, String description, String prefix, Function<CombatAurasConfig, Notification> notification)
    {
        return warning(use, description, prefix + "Enabled", prefix + "Color", prefix + "Glow", prefix + "Shower",
            prefix + "Notification", notification).pulse(prefix + "Pulse");
    }

    private static WarningSettings spell(StyleUse use, String prefix)
    {
        Bindings.Spell spell = (Bindings.Spell) Bindings.look(use);
        WarningSettings s = warning(use, "Track it: its cooldown and glow in the spellbook, and this reminder when you can cast it again.", prefix, spell.notification);
        s.toggle(prefix + "Spellbook", "Spellbook glow", "Glow the spell in your spellbook when it is ready.", spell.spellbook::test);
        return s.lead(prefix + "LeadSeconds", "Warn early", spell.leadSeconds::applyAsInt).duration(prefix + "DurationSeconds");
    }

    private void toggle(String key, String label, String description, Function<CombatAurasConfig, Boolean> getter)
    {
        editableToggles.add(new Item<>(key, label, description, getter));
    }

    private WarningSettings flag(String key, String label, String description, Function<CombatAurasConfig, Boolean> getter)
    {
        editableWhen.add(new Item<>(key, label, description, getter));
        return this;
    }

    private WarningSettings number(String key, String label, String description, int min, int max, Function<CombatAurasConfig, Integer> getter)
    {
        editableWhen.add(new Item<>(key, label, description, min, max, null, getter));
        return this;
    }

    private <T> WarningSettings choice(String key, String label, String description, T[] choices, Function<CombatAurasConfig, T> getter)
    {
        editableWhen.add(new Item<>(key, label, description, 0, 0, choices, getter));
        return this;
    }

    private WarningSettings strength(String key, String label, String description, int min, int max, Function<CombatAurasConfig, Integer> getter)
    {
        editableStrengths.add(new Item<>(key, label, description, min, max, null, getter));
        return this;
    }

    private WarningSettings pulse(String key)
    {
        return strength(key, "Heartbeat pulse", "Low-HP-style heartbeat on its screen glow, in percent. 0 keeps the normal look.",
            0, 100, look.pulse::applyAsInt);
    }

    private WarningSettings duration(String key)
    {
        return number(key, "Duration", "Seconds it stays up before it hides until the next time. 0 keeps it up for as long as it applies.",
            0, MAX_DURATION_SECONDS, look.durationSeconds::applyAsInt);
    }

    private WarningSettings lead(String key, String label, Function<CombatAurasConfig, Integer> getter)
    {
        return number(key, label, "Start this many seconds early. 0 waits until it runs out or is ready.", 0, MAX_LEAD_SECONDS, getter);
    }

    private WarningSettings redose(String key, String stat, Function<CombatAurasConfig, Integer> getter)
    {
        return number(key, "Re-dose: " + stat, "Remind when your " + stat + " boost drops to this many levels (capped just below the potion's max boost). 0 leaves " + stat + " out.",
            0, MAX_REDOSE_LEVEL, getter);
    }
}

package com.combatauras.settings;

import com.combatauras.config.CombatAurasConfig;
import com.combatauras.style.StyleUse;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * What the side panel's Warnings tab edits for one warning: how it looks, how early it starts and how long it stays.
 * These are items of {@link CombatAurasConfig} that its settings page hides, so each one has a key to save it under and
 * a getter to read it with; a unit test checks that the two agree.
 */
public final class WarningSettings
{
    private static final int MAX_LEAD_SECONDS = 60;
    private static final int MAX_DURATION_SECONDS = 120;
    private static final Map<StyleUse, WarningSettings> ALL = new EnumMap<>(StyleUse.class);

    public static final class Item<T>
    {
        public final String key;
        public final String label;
        public final String description;
        /** For numbers. */
        public final int min;
        public final int max;
        private final Function<CombatAurasConfig, T> getter;

        private Item(String key, String label, String description, int min, int max, Function<CombatAurasConfig, T> getter)
        {
            this.key = key;
            this.label = label;
            this.description = description;
            this.min = min;
            this.max = max;
            this.getter = getter;
        }

        public T get(CombatAurasConfig config)
        {
            return getter.apply(config);
        }
    }

    /** Also on the settings page. */
    public final Item<Boolean> enabled;
    public final Item<Color> color;
    /** Screen glow and shower, then the spellbook glow for a spell. */
    public final List<Item<Boolean>> toggles;
    public final List<Item<Integer>> numbers;
    private final Bindings.Look look;
    private final List<Item<Boolean>> editableToggles = new ArrayList<>();
    private final List<Item<Integer>> editableNumbers = new ArrayList<>();

    static
    {
        warning(StyleUse.LOW_HEALTH, "lowHealthEnabled", "lowHealthColor", "lowHealthGlow", "lowHealthShower")
            .pulse("healthPulseStrength").duration("lowHealthDurationSeconds");
        warning(StyleUse.DAMAGE, "damageFeedbackEnabled", "damageFlashColor", "damageGlow", "damageShower")
            .number("damageFeedbackStrength", "Strength", "How strong the flash is, in percent.", 0, 100, CombatAurasConfig::damageFeedbackStrength)
            .number("damageFeedbackDuration", "Fade time", "How long the flash takes to fade, in milliseconds.", 100, 2000, CombatAurasConfig::damageFeedbackDuration);
        warning(StyleUse.LOW_PRAYER, "lowPrayer");
        warning(StyleUse.POISON, "poison")
            .lead("antipoisonLeadSeconds", "Early: Immunity", CombatAurasConfig::antipoisonLeadSeconds);
        warning(StyleUse.VENOM, "venom")
            .lead("antivenomLeadSeconds", "Early: Immunity", CombatAurasConfig::antivenomLeadSeconds);
        warning(StyleUse.DISEASE, "disease");
        warning(StyleUse.IDLE, "idleEnabled", "idleColor", "idleGlow", "idleShower")
            .pulse("idlePulse")
            .number("idleAutoHideSeconds", "Duration", "Seconds it stays at full strength before it hides. 0 keeps it up until you do something.",
                0, MAX_DURATION_SECONDS, CombatAurasConfig::idleAutoHideSeconds);
        warning(StyleUse.SPEC_READY, "spec");
        warning(StyleUse.LOW_RUN, "lowRun");
        warning(StyleUse.UNPOTTED, "unpottedEnabled", "unpottedColor", "unpottedGlow", "unpottedShower")
            .pulse("unpottedPulse")
            .number("unpottedAlertDurationSeconds", "Duration", "Seconds it stays up unless you drink a boost.",
                3, 60, CombatAurasConfig::unpottedAlertDurationSeconds);
        warning(StyleUse.HEART, "heartsEnabled", "heartReminderColor", "heartScreenReminder", "heartShower")
            .pulse("heartPulse").duration("heartDurationSeconds")
            .lead("heartPreRemindSeconds", "Warn early", CombatAurasConfig::heartPreRemindSeconds);
        warning(StyleUse.POTIONS, "potionRemindersEnabled", "buffReminderColor", "buffScreenReminder", "buffShower")
            .pulse("buffPulse").duration("buffDurationSeconds")
            .lead("staminaLeadSeconds", "Early: Stamina", CombatAurasConfig::staminaLeadSeconds)
            .lead("antifireLeadSeconds", "Early: Antifire", CombatAurasConfig::antifireLeadSeconds)
            .lead("divinePreRemindSeconds", "Early: Divine", CombatAurasConfig::divinePreRemindSeconds)
            .lead("raidBoostLeadSeconds", "Early: Overload", CombatAurasConfig::raidBoostLeadSeconds)
            .lead("surgeLeadSeconds", "Early: Surge", CombatAurasConfig::surgeLeadSeconds)
            .lead("goadingLeadSeconds", "Early: Goading", CombatAurasConfig::goadingLeadSeconds)
            .lead("prayerRegenerationLeadSeconds", "Early: Prayer regen", CombatAurasConfig::prayerRegenerationLeadSeconds)
            .lead("otherPotionLeadSeconds", "Early: Other", CombatAurasConfig::otherPotionLeadSeconds);
        warning(StyleUse.BOOSTS, "boostPotionsEnabled", "boostReminderColor", "boostGlow", "boostShower")
            .pulse("boostPulse").duration("boostDurationSeconds")
            .lead("boostPreRemindSeconds", "Warn early", CombatAurasConfig::boostPreRemindSeconds);
        spell(StyleUse.THRALL, "spellThrall");
        spell(StyleUse.DEATH_CHARGE, "spellDeathCharge");
        spell(StyleUse.MARK_OF_DARKNESS, "spellMarkOfDarkness");
        spell(StyleUse.WARD_OF_ARCEUUS, "spellWardOfArceuus");
        spell(StyleUse.SHADOW_VEIL, "spellShadowVeil");
        spell(StyleUse.CORRUPTION, "spellCorruption");
        spell(StyleUse.VENGEANCE, "spellVengeance");
        spell(StyleUse.VENGEANCE_OTHER, "spellVengeanceOther");
        spell(StyleUse.CHARGE, "spellCharge");
    }

    public static WarningSettings of(StyleUse use)
    {
        return ALL.get(use);
    }

    private WarningSettings(Bindings.Look look, String enabled, String color, String glow, String shower)
    {
        this.look = look;
        this.enabled = new Item<>(enabled, "Enable", "Turn this warning on or off (also in the plugin's settings).", 0, 0, look.enabled::test);
        this.color = new Item<>(color, "Color", "Color of its glow, on the screen and on items or spells.", 0, 0, look.color);
        toggle(glow, "Screen glow", "Glow the edges of the screen.", look.glow::test);
        toggle(shower, "Shower icon", "Shower its icon across the screen.", look.shower::test);
        toggles = Collections.unmodifiableList(editableToggles);
        numbers = Collections.unmodifiableList(editableNumbers);
    }

    private static WarningSettings warning(StyleUse use, String enabled, String color, String glow, String shower)
    {
        WarningSettings s = new WarningSettings(Bindings.look(use), enabled, color, glow, shower);
        ALL.put(use, s);
        return s;
    }

    /** One whose keys all start the same. */
    private static WarningSettings warning(StyleUse use, String prefix)
    {
        return warning(use, prefix + "Enabled", prefix + "Color", prefix + "Glow", prefix + "Shower")
            .pulse(prefix + "Pulse").duration(prefix + "DurationSeconds");
    }

    private static void spell(StyleUse use, String prefix)
    {
        WarningSettings s = warning(use, prefix);
        Bindings.Spell spell = (Bindings.Spell) s.look;
        s.toggle(prefix + "Spellbook", "Spellbook glow", "Glow the spell in your spellbook when it is ready.", spell.spellbook::test);
        s.lead(prefix + "LeadSeconds", "Warn early", spell.leadSeconds::applyAsInt);
    }

    private void toggle(String key, String label, String description, Function<CombatAurasConfig, Boolean> getter)
    {
        editableToggles.add(new Item<>(key, label, description, 0, 0, getter));
    }

    private WarningSettings number(String key, String label, String description, int min, int max, Function<CombatAurasConfig, Integer> getter)
    {
        editableNumbers.add(new Item<>(key, label, description, min, max, getter));
        return this;
    }

    private WarningSettings pulse(String key)
    {
        return number(key, "Heartbeat pulse", "Low-HP-style heartbeat on its screen glow, in percent. 0 keeps the normal look.",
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
}

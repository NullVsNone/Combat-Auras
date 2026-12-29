package com.combatauras.style;

/**
 * What can have its own visual style: one entry per warning, spell and reminder section of the settings page. The
 * names are a saved format (see {@link VisualStyles}): never rename one.
 */
public enum StyleUse
{
    LOW_HEALTH("Low health", "lowHealth"),
    DAMAGE("Damage flash", "damage"),
    LOW_PRAYER("Low prayer", "lowPrayer"),
    POISON("Poison", "poison"),
    VENOM("Venom", "venom"),
    DISEASE("Disease", "disease"),
    IDLE("Idle warning", "idle", 1),
    SPEC_READY("Special attack", "spec"),
    LOW_RUN("Low run energy", "lowRun"),
    UNPOTTED("Unpotted alert", "unpotted"),
    HEART("Hearts", "heart"),
    POTIONS("Potions", "buff"),
    BOOSTS("Boost potions", "boost"),
    THRALL("Thrall", "spellThrall"),
    DEATH_CHARGE("Death Charge", "spellDeathCharge"),
    MARK_OF_DARKNESS("Mark of Darkness", "spellMarkOfDarkness"),
    WARD_OF_ARCEUUS("Ward of Arceuus", "spellWardOfArceuus"),
    SHADOW_VEIL("Shadow Veil", "spellShadowVeil", 3),
    CORRUPTION("Corruption", "spellCorruption"),
    VENGEANCE("Vengeance", "spellVengeance"),
    VENGEANCE_OTHER("Vengeance Other", "spellVengeanceOther"),
    CHARGE("Charge", "spellCharge");

    private final String label;
    private final String oldKeyPrefix;
    private final int starterStyle;

    StyleUse(String label, String oldKeyPrefix)
    {
        this(label, oldKeyPrefix, 0);
    }

    StyleUse(String label, String oldKeyPrefix, int starterStyle)
    {
        this.label = label;
        this.oldKeyPrefix = oldKeyPrefix;
        this.starterStyle = starterStyle;
    }

    /** The settings-page dropdown that used to hold this choice. */
    String oldKey()
    {
        return oldKeyPrefix + "VisualStyle";
    }

    /** Which of the four styles everyone starts with it uses; 0 for the shared look. */
    int starterStyle()
    {
        return starterStyle;
    }

    @Override
    public String toString()
    {
        return label;
    }
}

package com.combatauras.model;

import net.runelite.api.gameval.SpriteID;
import net.runelite.api.gameval.InterfaceID.MagicSpellbook;
import net.runelite.api.gameval.VarbitID;

/**
 * Combat spells that expire or have a recast cooldown.
 * All timers track time until the spell can be recast (next recast time), which is the
 * later of the buff ending and the recast cooldown ending.
 *
 * Varbit IDs and durations mirror RuneLite's core Timers & Buffs plugin.
 */
public enum CombatSpell
{
    RESURRECT_THRALL(
        "Resurrect Thrall",
        Spellbook.ARCEUUS,
        SpriteID.MagicNecroOn._44,
        VarbitID.ARCEUUS_RESURRECTION_ACTIVE,
        VarbitID.ARCEUUS_RESURRECTION_COOLDOWN,
        17,
        new String[]{
            "Resurrect Lesser Ghost", "Resurrect Superior Ghost", "Resurrect Greater Ghost",
            "Resurrect Lesser Skeleton", "Resurrect Superior Skeleton", "Resurrect Greater Skeleton",
            "Resurrect Lesser Zombie", "Resurrect Superior Zombie", "Resurrect Greater Zombie"
        }
    ),
    DEATH_CHARGE(
        "Death Charge",
        Spellbook.ARCEUUS,
        SpriteID.MagicNecroOn._35,
        VarbitID.ARCEUUS_DEATH_CHARGE_ACTIVE,
        VarbitID.ARCEUUS_DEATH_CHARGE_COOLDOWN,
        100,
        new String[]{"Death Charge"}
    ),
    MARK_OF_DARKNESS(
        "Mark of Darkness",
        Spellbook.ARCEUUS,
        SpriteID.MagicNecroOn._30,
        -1,
        -1,
        10,
        new String[]{"Mark of Darkness"}
    ),
    WARD_OF_ARCEUUS(
        "Ward of Arceuus",
        Spellbook.ARCEUUS,
        SpriteID.MagicNecroOn._31,
        -1,
        VarbitID.ARCEUUS_WARD_COOLDOWN,
        50,
        new String[]{"Ward of Arceuus"}
    ),
    SHADOW_VEIL(
        "Shadow Veil",
        Spellbook.ARCEUUS,
        SpriteID.MagicNecroOn._40,
        VarbitID.ARCEUUS_SHADOW_VEIL_ACTIVE,
        VarbitID.ARCEUUS_SHADOW_VEIL_COOLDOWN,
        50,
        new String[]{"Shadow Veil"}
    ),
    CORRUPTION(
        "Corruption",
        Spellbook.ARCEUUS,
        SpriteID.MagicNecroOn._32,
        -1,
        VarbitID.ARCEUUS_CORRUPTION_COOLDOWN,
        50,
        new String[]{"Lesser Corruption", "Greater Corruption"}
    ),
    VENGEANCE(
        "Vengeance",
        Spellbook.LUNAR,
        SpriteID.LunarMagicOn._21,
        -1,
        VarbitID.VENGEANCE_TIMELIMIT,
        50,
        new String[]{"Vengeance"}
    ),
    VENGEANCE_OTHER(
        "Vengeance Other",
        Spellbook.LUNAR,
        SpriteID.LunarMagicOn._18,
        -1,
        VarbitID.VENGEANCE_TIMELIMIT,
        50,
        new String[]{"Vengeance Other"}
    ),
    CHARGE(
        "Charge",
        Spellbook.STANDARD,
        SpriteID.Magicon2._3,
        -1,
        -1,
        0,
        new String[]{"Charge"}
    );

    public enum Spellbook
    {
        STANDARD(0),
        ANCIENT(1),
        LUNAR(2),
        ARCEUUS(3);

        private final int varbitValue;

        Spellbook(int varbitValue)
        {
            this.varbitValue = varbitValue;
        }

        public int getVarbitValue()
        {
            return varbitValue;
        }
    }

    private final String displayName;
    private final Spellbook spellbook;
    private final int fallbackSpriteId;
    private final int activeVarbitId;
    private final int cooldownVarbitId;
    private final int cooldownTicks;
    private final String[] widgetNames;

    CombatSpell(
        String displayName,
        Spellbook spellbook,
        int fallbackSpriteId,
        int activeVarbitId,
        int cooldownVarbitId,
        int cooldownTicks,
        String[] widgetNames
    )
    {
        this.displayName = displayName;
        this.spellbook = spellbook;
        this.fallbackSpriteId = fallbackSpriteId;
        this.activeVarbitId = activeVarbitId;
        this.cooldownVarbitId = cooldownVarbitId;
        this.cooldownTicks = cooldownTicks;
        this.widgetNames = widgetNames;
    }

    public String getDisplayName()
    {
        return displayName;
    }

    public Spellbook getSpellbook()
    {
        return spellbook;
    }

    public int getFallbackSpriteId()
    {
        return fallbackSpriteId;
    }

    /**
     * Varbit that is non-zero while the spell's buff/summon is active, or -1 if the game exposes none.
     */
    public int getActiveVarbitId()
    {
        return activeVarbitId;
    }

    /**
     * Varbit that is 1 while the spell is on its recast cooldown, or -1 if the game exposes none.
     */
    public int getCooldownVarbitId()
    {
        return cooldownVarbitId;
    }

    /**
     * Length of the recast cooldown in game ticks (0 if the spell has none).
     */
    public int getCooldownTicks()
    {
        return cooldownTicks;
    }

    /**
     * Spellbook (group 218) component ids of this spell's icon(s). Looked up directly instead of walking the
     * spellbook's widget tree: the icons sit inside a nested layer (218:3), not under the root.
     */
    public int[] getWidgetComponentIds()
    {
        return COMPONENTS[ordinal()];
    }

    private static final int[][] COMPONENTS = new int[values().length][];

    static
    {
        COMPONENTS[RESURRECT_THRALL.ordinal()] = new int[]{
            MagicSpellbook.RESURRECT_LESSER_GHOST, MagicSpellbook.RESURRECT_LESSER_SKELETON, MagicSpellbook.RESURRECT_LESSER_ZOMBIE,
            MagicSpellbook.RESURRECT_SUPERIOR_GHOST, MagicSpellbook.RESURRECT_SUPERIOR_SKELETON, MagicSpellbook.RESURRECT_SUPERIOR_ZOMBIE,
            MagicSpellbook.RESURRECT_GREATER_GHOST, MagicSpellbook.RESURRECT_GREATER_SKELETON, MagicSpellbook.RESURRECT_GREATER_ZOMBIE};
        COMPONENTS[DEATH_CHARGE.ordinal()] = new int[]{MagicSpellbook.DEATH_CHARGE};
        COMPONENTS[MARK_OF_DARKNESS.ordinal()] = new int[]{MagicSpellbook.MARK_OF_DARKNESS};
        COMPONENTS[WARD_OF_ARCEUUS.ordinal()] = new int[]{MagicSpellbook.WARD_OF_ARCEUUS};
        COMPONENTS[SHADOW_VEIL.ordinal()] = new int[]{MagicSpellbook.SHADOW_VEIL};
        COMPONENTS[CORRUPTION.ordinal()] = new int[]{MagicSpellbook.LESSER_CORRUPTION, MagicSpellbook.GREATER_CORRUPTION};
        COMPONENTS[VENGEANCE.ordinal()] = new int[]{MagicSpellbook.VENGEANCE};
        COMPONENTS[VENGEANCE_OTHER.ordinal()] = new int[]{MagicSpellbook.VENGEANCE_OTHER};
        COMPONENTS[CHARGE.ordinal()] = new int[]{MagicSpellbook.CHARGE};
    }

    public boolean matchesWidgetName(String cleanedName)
    {
        if (cleanedName == null || cleanedName.isEmpty())
        {
            return false;
        }
        for (String name : widgetNames)
        {
            if (name.equalsIgnoreCase(cleanedName))
            {
                return true;
            }
        }
        return false;
    }
}

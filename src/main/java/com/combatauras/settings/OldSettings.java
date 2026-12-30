package com.combatauras.settings;

import com.combatauras.model.BorderStyle;
import com.combatauras.model.CombatSpell;

/** Carries over switches that are gone because another setting already did the same job. Swing thread only. */
public final class OldSettings
{
    /** In the order of {@link WarningSettings#toggles}. */
    private static final String[] SHARED_SPELL_SWITCHES = {"spellScreenGlow", "spellShowerIcons", "spellGlowInSpellbook"};

    private OldSettings()
    {
    }

    /** Safe to repeat: each old key is removed once its choice is carried over. */
    public static void carryOver(ConfigStore store)
    {
        // The spells' shared switches: now only the one each spell has
        for (CombatSpell spell : CombatSpell.values())
        {
            WarningSettings s = WarningSettings.of(Bindings.SPELLS.get(spell).style());
            for (int i = 0; i < s.toggles.size(); i++)
            {
                if (isOff(store, SHARED_SPELL_SWITCHES[i]))
                {
                    store.set(s.toggles.get(i).key, false);
                }
            }
        }
        for (String key : SHARED_SPELL_SWITCHES)
        {
            store.unset(key);
        }
        if (isOff(store, "specOrbGlow"))
        {
            store.set("specOrbStyle", BorderStyle.NONE);
        }
        store.unset("specOrbGlow");
        if (isOff(store, "idleAutoHide"))
        {
            store.set("idleAutoHideSeconds", 0);
        }
        store.unset("idleAutoHide");
    }

    private static boolean isOff(ConfigStore store, String key)
    {
        return !store.get(key, boolean.class, true);
    }
}

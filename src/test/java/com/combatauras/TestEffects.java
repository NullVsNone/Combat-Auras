package com.combatauras;

import com.combatauras.model.StatusEffect;
import com.combatauras.render.ScreenEffects;
import com.combatauras.settings.SettingsSnapshot;

/** Feeds a frame of warnings to the renderer the way the screen overlay does. */
final class TestEffects
{
    private TestEffects()
    {
    }

    static void statuses(ScreenEffects effects, long now, float[] severities, int[] colors)
    {
        statuses(effects, now, severities, colors, SettingsSnapshot.of(new com.combatauras.config.CombatAurasConfig() { }));
    }

    static void statuses(ScreenEffects effects, long now, float[] severities, int[] colors, SettingsSnapshot s)
    {
        effects.begin(now);
        for (StatusEffect e : StatusEffect.values())
        {
            int i = e.ordinal();
            if (severities[i] > 0.005f)
            {
                effects.show(i, colors[i], s.statusStyle(i)).glow(true, severities[i], s.statusPulse(i), false);
            }
        }
        effects.end();
    }
}

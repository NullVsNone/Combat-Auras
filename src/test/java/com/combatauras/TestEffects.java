package com.combatauras;

import com.combatauras.config.CombatAurasConfig;
import com.combatauras.model.StatusEffect;
import com.combatauras.render.ScreenEffects;
import com.combatauras.settings.SettingsSnapshot;
import com.combatauras.style.VisualStyle;
import com.combatauras.style.VisualStyles;
import com.google.gson.Gson;
import java.util.function.Consumer;

/** Feeds a frame of warnings to the renderer the way the screen overlay does. */
final class TestEffects
{
    private TestEffects()
    {
    }

    /** For a Settings whose styles do not matter: everything uses the default style. */
    static VisualStyles noStyles()
    {
        return new VisualStyles(new FakeStorage(), new Gson());
    }

    /** Everything uses the default style, changed like this. */
    static SettingsSnapshot withDefaultStyle(CombatAurasConfig config, Consumer<VisualStyle> change)
    {
        VisualStyles styles = noStyles();
        change.accept(styles.defaultStyle());
        styles.save();
        return SettingsSnapshot.of(config, styles.compiled());
    }

    static void statuses(ScreenEffects effects, long now, float[] severities, int[] colors)
    {
        statuses(effects, now, severities, colors, SettingsSnapshot.of(new CombatAurasConfig() { }));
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

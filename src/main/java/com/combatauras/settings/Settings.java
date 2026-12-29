package com.combatauras.settings;

import com.combatauras.config.CombatAurasConfig;
import com.combatauras.style.VisualStyles;
import javax.inject.Inject;
import javax.inject.Singleton;

/**
 * Holds the current {@link SettingsSnapshot}. Rebuilt by the plugin on every change to its own config group
 * (a preset rebuilds once after all its keys are written; each build is a few hundred cached getter calls).
 */
@Singleton
public class Settings
{
    private final CombatAurasConfig config;
    private final VisualStyles styles;
    private volatile SettingsSnapshot current;

    @Inject
    public Settings(CombatAurasConfig config, VisualStyles styles)
    {
        this.config = config;
        this.styles = styles;
        refresh();
    }

    public SettingsSnapshot get()
    {
        return current;
    }

    public void refresh()
    {
        current = SettingsSnapshot.of(config, styles.compiled());
    }
}

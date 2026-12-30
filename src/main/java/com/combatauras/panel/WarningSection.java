package com.combatauras.panel;

import com.combatauras.settings.WarningSettings;
import com.combatauras.settings.WarningSettings.Item;
import com.combatauras.style.StyleUse;
import javax.swing.JCheckBox;

/** How one warning, spell or reminder looks, in the side panel. */
class WarningSection extends EditorSection
{
    private final StyleUse use;
    private boolean on;

    WarningSection(StyleUse use, WarningsPanel panel)
    {
        super(panel, use.ordinal());
        this.use = use;
        WarningSettings settings = WarningSettings.of(use);
        on = panel.get(settings.enabled);

        row("Visual style", "Which look its screen glow and icon shower use: the shared look from the plugin's settings, or a style from the Styles tab.",
            styleBox(panel.styles(), panel.styles().styleOf(use), COMBO_BOX_WIDTH, v -> panel.setStyle(use, v)));
        row(settings.color.label, settings.color.description,
            color(panel.colorPickers(), panel.get(settings.color), use.toString(), c -> panel.set(settings.color, c)));
        for (Item<Boolean> item : settings.toggles)
        {
            row(item.label, item.description, checkbox(panel.get(item), v -> panel.set(item, v)));
        }
        for (Item<Integer> item : settings.numbers)
        {
            row(item.label, item.description, spinner(panel.get(item), item.min, item.max, v -> panel.set(item, v)));
        }
        button("Preview", "Show it for a few seconds (while logged in)", () -> panel.preview(use));

        JCheckBox enabled = checkbox(on, v ->
        {
            on = v;
            panel.set(settings.enabled, v);
        });
        enabled.setToolTipText(settings.enabled.description);
        finish(enabled);
    }

    @Override
    String title()
    {
        return use.toString();
    }

    @Override
    boolean isOn()
    {
        return on;
    }
}

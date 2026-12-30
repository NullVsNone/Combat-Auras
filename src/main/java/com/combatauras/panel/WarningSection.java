package com.combatauras.panel;

import com.combatauras.settings.WarningSettings;
import com.combatauras.settings.WarningSettings.Item;
import com.combatauras.style.StyleUse;
import javax.swing.JCheckBox;
import net.runelite.client.config.Notification;

/** Everything about one warning, spell or reminder, in the side panel. */
class WarningSection extends EditorSection
{
    private final StyleUse use;
    private final WarningsPanel panel;
    private boolean on;

    WarningSection(StyleUse use, WarningsPanel panel)
    {
        super(panel, use.ordinal());
        this.use = use;
        this.panel = panel;
        WarningSettings settings = WarningSettings.of(use);
        on = panel.get(settings.enabled);

        heading("When to warn");
        settings.when.forEach(this::rowFor);
        if (settings.notification != null)
        {
            Item<Notification> item = settings.notification;
            // Only its switch, so a sound or message set up for this one is kept
            row(item.label, item.description, checkbox(panel.get(item).isEnabled(), v -> panel.set(item, panel.get(item).withEnabled(v))));
        }

        heading("How it looks");
        row("Visual style", "Which look its screen glow and icon shower use. They are on the Styles tab.",
            styleBox(panel.styles(), panel.styles().styleOf(use), COMBO_BOX_WIDTH, v -> panel.setStyle(use, v)));
        row(settings.color.label, settings.color.description,
            color(panel.colorPickers(), panel.get(settings.color), use.toString(), c -> panel.set(settings.color, c)));
        settings.toggles.forEach(this::rowFor);
        settings.strengths.forEach(this::rowFor);
        button("Preview", "Show it for a few seconds (while logged in)", () -> panel.preview(use));

        JCheckBox enabled = checkbox(on, v ->
        {
            on = v;
            panel.set(settings.enabled, v);
        });
        enabled.setToolTipText(settings.enabled.description);
        finish(enabled);
    }

    @SuppressWarnings("unchecked") // the value says which kind of item it is
    private <T> void rowFor(Item<T> item)
    {
        T value = panel.get(item);
        if (item.choices != null)
        {
            below(item.label, item.description, comboBox(item.choices, value, COMBO_BOX_WIDTH, v -> panel.set(item, v)));
        }
        else if (value instanceof Boolean)
        {
            row(item.label, item.description, checkbox((Boolean) value, v -> panel.set((Item<Boolean>) item, v)));
        }
        else
        {
            row(item.label, item.description, spinner((Integer) value, item.min, item.max, v -> panel.set((Item<Integer>) item, v)));
        }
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

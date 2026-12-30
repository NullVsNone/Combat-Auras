package com.combatauras.panel;

import com.combatauras.config.CombatAurasConfig;
import com.combatauras.overlay.WarningPreview;
import com.combatauras.settings.ConfigStore;
import com.combatauras.settings.WarningSettings;
import com.combatauras.style.StyleUse;
import com.combatauras.style.VisualStyle;
import com.combatauras.style.VisualStyles;
import java.awt.Color;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.JLabel;
import javax.swing.border.EmptyBorder;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.ui.components.colorpicker.ColorPickerManager;

/** The side panel's Warnings tab: how each warning, spell and reminder looks. Swing thread only. */
@Singleton
public class WarningsPanel extends SectionPanel
{
    private final CombatAurasConfig config;
    private final ConfigStore store;
    private final VisualStyles styles;
    private final ClientThread clientThread;
    private final WarningPreview preview;
    private final ColorPickerManager colorPickers;

    @Inject
    public WarningsPanel(CombatAurasConfig config, ConfigManager configManager, VisualStyles styles, ClientThread clientThread,
        WarningPreview preview, ColorPickerManager colorPickers)
    {
        this.config = config;
        this.store = ConfigStore.of(configManager);
        this.styles = styles;
        this.clientThread = clientThread;
        this.preview = preview;
        this.colorPickers = colorPickers;
    }

    @Override
    void build()
    {
        JLabel title = new JLabel("How each warning looks");
        title.setForeground(Color.WHITE);
        title.setBorder(new EmptyBorder(1, 0, 5, 0));
        add(title);
        for (StyleUse use : StyleUse.values())
        {
            add(new WarningSection(use, this));
        }
    }

    /** Each control saves its own setting as it changes. */
    @Override
    void save()
    {
    }

    <T> T get(WarningSettings.Item<T> item)
    {
        return item.get(config);
    }

    <T> void set(WarningSettings.Item<T> item, T value)
    {
        store.set(item.key, value);
    }

    VisualStyles styles()
    {
        return styles;
    }

    void setStyle(StyleUse use, VisualStyle style)
    {
        styles.setStyle(use, style);
        styles.save();
    }

    ColorPickerManager colorPickers()
    {
        return colorPickers;
    }

    void preview(StyleUse use)
    {
        clientThread.invokeLater(() -> preview.show(use, System.nanoTime()));
    }
}

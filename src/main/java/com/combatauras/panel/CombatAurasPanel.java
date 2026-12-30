package com.combatauras.panel;

import java.awt.BorderLayout;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.materialtabs.MaterialTab;
import net.runelite.client.ui.components.materialtabs.MaterialTabGroup;

/** The side panel: Warnings, Styles and Messages tabs. Swing thread only. */
@Singleton
public class CombatAurasPanel extends PluginPanel
{
    private final SectionPanel[] panels;

    @Inject
    public CombatAurasPanel(WarningsPanel warningsPanel, StylesPanel stylesPanel, MessagesPanel messagesPanel)
    {
        panels = new SectionPanel[]{warningsPanel, stylesPanel, messagesPanel};
        setBorder(new EmptyBorder(10, 10, 10, 10));
        setLayout(new BorderLayout());
        JPanel display = new JPanel();
        MaterialTabGroup tabs = new MaterialTabGroup(display);
        tabs.setLayout(new DynamicGridLayout(1, 3, 0, 0)); // its own layout leaves gaps that three tabs have no room for
        tabs.setBorder(new EmptyBorder(0, 0, 10, 0));
        MaterialTab warnings = new MaterialTab("Warnings", tabs, warningsPanel);
        tabs.addTab(warnings);
        tabs.addTab(new MaterialTab("Styles", tabs, stylesPanel));
        tabs.addTab(new MaterialTab("Messages", tabs, messagesPanel));
        tabs.select(warnings);
        add(tabs, BorderLayout.NORTH);
        add(display, BorderLayout.CENTER);
    }

    /** After the settings, messages or styles were replaced, not just edited here. */
    public void rebuild()
    {
        for (SectionPanel panel : panels)
        {
            panel.rebuild();
        }
    }
}

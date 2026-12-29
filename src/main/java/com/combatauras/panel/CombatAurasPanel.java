package com.combatauras.panel;

import java.awt.BorderLayout;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.materialtabs.MaterialTab;
import net.runelite.client.ui.components.materialtabs.MaterialTabGroup;

/** The side panel: a Styles tab, and a Messages tab while custom messages are on. Swing thread only. */
@Singleton
public class CombatAurasPanel extends PluginPanel
{
    private final MessagesPanel messagesPanel;
    private final StylesPanel stylesPanel;
    private final JPanel display = new JPanel();
    private final MaterialTabGroup tabs = new MaterialTabGroup(display);
    private final MaterialTab messagesTab;
    private final MaterialTab stylesTab;

    @Inject
    public CombatAurasPanel(MessagesPanel messagesPanel, StylesPanel stylesPanel)
    {
        this.messagesPanel = messagesPanel;
        this.stylesPanel = stylesPanel;
        setBorder(new EmptyBorder(10, 10, 10, 10));
        setLayout(new BorderLayout());
        messagesTab = new MaterialTab("Messages", tabs, messagesPanel);
        stylesTab = new MaterialTab("Styles", tabs, stylesPanel);
        tabs.setBorder(new EmptyBorder(0, 0, 10, 0));
        tabs.addTab(messagesTab);
        tabs.addTab(stylesTab);
        tabs.setVisible(false);
        tabs.select(stylesTab);
        add(tabs, BorderLayout.NORTH);
        add(display, BorderLayout.CENTER);
    }

    /** With only one tab left there is nothing to pick from, so the tabs go too. */
    public void setMessagesShown(boolean shown)
    {
        if (shown != tabs.isVisible())
        {
            tabs.setVisible(shown);
            tabs.select(shown ? messagesTab : stylesTab);
        }
    }

    /** After another profile's messages and styles were loaded. */
    public void rebuild()
    {
        messagesPanel.rebuild();
        stylesPanel.rebuild();
    }
}

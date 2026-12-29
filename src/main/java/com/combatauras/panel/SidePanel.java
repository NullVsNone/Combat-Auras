package com.combatauras.panel;

import javax.inject.Inject;
import javax.inject.Provider;
import javax.inject.Singleton;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.util.ImageUtil;

/** The sidebar button, there while the plugin is on. Swing thread only. */
@Singleton
public class SidePanel
{
    private final ClientToolbar toolbar;
    private final Provider<CombatAurasPanel> panelProvider;
    private CombatAurasPanel panel;
    private NavigationButton button;

    @Inject
    public SidePanel(ClientToolbar toolbar, Provider<CombatAurasPanel> panelProvider)
    {
        this.toolbar = toolbar;
        this.panelProvider = panelProvider;
    }

    public void show(boolean withMessages)
    {
        panel = panelProvider.get();
        panel.setMessagesShown(withMessages);
        button = NavigationButton.builder()
            .tooltip("Combat Auras")
            .icon(ImageUtil.loadImageResource(SidePanel.class, "icon.png"))
            .priority(8)
            .panel(panel)
            .build();
        toolbar.addNavigation(button);
    }

    public void hide()
    {
        toolbar.removeNavigation(button);
        button = null;
        panel = null;
    }

    /** @param reloaded the messages or styles were replaced, not just edited in the panel */
    public void refresh(boolean withMessages, boolean reloaded)
    {
        if (reloaded)
        {
            panel.rebuild();
        }
        panel.setMessagesShown(withMessages);
    }
}

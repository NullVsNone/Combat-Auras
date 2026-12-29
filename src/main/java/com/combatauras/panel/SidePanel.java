package com.combatauras.panel;

import com.combatauras.message.CustomMessages;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.inject.Inject;
import javax.inject.Provider;
import javax.inject.Singleton;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;

/** The sidebar button: there while custom messages are on, gone while they or the plugin are off. Swing thread only. */
@Singleton
public class SidePanel
{
    private final ClientToolbar toolbar;
    private final Provider<MessagesPanel> panelProvider;
    private final CustomMessages messages;
    private MessagesPanel panel;
    private NavigationButton button;

    @Inject
    public SidePanel(ClientToolbar toolbar, Provider<MessagesPanel> panelProvider, CustomMessages messages)
    {
        this.toolbar = toolbar;
        this.panelProvider = panelProvider;
        this.messages = messages;
    }

    public void setShown(boolean shown)
    {
        if (shown && button == null)
        {
            panel = panelProvider.get();
            panel.rebuild();
            button = NavigationButton.builder()
                .tooltip("Combat Auras messages")
                .icon(drawIcon())
                .priority(8)
                .panel(panel)
                .build();
            toolbar.addNavigation(button);
        }
        else if (!shown && button != null)
        {
            toolbar.removeNavigation(button);
            button = null;
            panel = null;
        }
    }

    /** Picks up a list saved elsewhere (another profile); our own edits are already on screen. */
    public void reload()
    {
        if (messages.load() && panel != null)
        {
            panel.rebuild();
        }
    }

    /** A speech bubble with a glowing edge. */
    static BufferedImage drawIcon()
    {
        BufferedImage image = new BufferedImage(24, 24, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int[] tailX = {6, 12, 6};
        int[] tailY = {15, 16, 22};
        g.setColor(new Color(170, 90, 255, 90));
        g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawRoundRect(3, 4, 17, 12, 7, 7);
        g.setColor(new Color(190, 120, 255));
        g.fillRoundRect(3, 4, 18, 13, 7, 7);
        g.fillPolygon(tailX, tailY, 3);
        g.setColor(Color.WHITE);
        for (int x = 7; x <= 15; x += 4)
        {
            g.fillOval(x, 9, 3, 3);
        }
        g.dispose();
        return image;
    }
}

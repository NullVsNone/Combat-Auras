package com.combatauras.panel;

import com.combatauras.message.CustomMessages;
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
    /** # outline, L light edge, P parchment, S shaded edge, r red text */
    private static final int[] ICON_COLORS = {0xFF000001, 0xFFE8DCB5, 0xFFC8B68C, 0xFF94866D, 0xFF8B1A1A};
    private static final String[] ICON = {
        "................",
        "..############..",
        ".#LLLLLLLLLLLL#.",
        "#LPPPPPPPPPPPPS#",
        "#LPPPPPPrrPPPPS#",
        "#LPPPPPPrrPPPPS#",
        "#LPPPPPPrrPPPPS#",
        "#LPPPPPPrrPPPPS#",
        "#LPPPPPPPPPPPPS#",
        "#LPPPPPPrrPPPPS#",
        "#LPPPPPPPPPPPPS#",
        ".#SSPPPSSSSSSS#.",
        "..##PPS#######..",
        "...#PS#.........",
        "...#S#..........",
        "...##...........",
    };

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

    /** Pixel-art parchment speech bubble in the game's interface colors. */
    static BufferedImage drawIcon()
    {
        BufferedImage image = new BufferedImage(ICON[0].length(), ICON.length, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < ICON.length; y++)
        {
            for (int x = 0; x < ICON[y].length(); x++)
            {
                int color = "#LPSr".indexOf(ICON[y].charAt(x));
                if (color >= 0)
                {
                    image.setRGB(x, y, ICON_COLORS[color]);
                }
            }
        }
        return image;
    }
}

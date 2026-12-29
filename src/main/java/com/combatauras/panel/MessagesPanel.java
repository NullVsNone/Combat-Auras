package com.combatauras.panel;

import com.combatauras.message.CustomMessage;
import com.combatauras.message.CustomMessages;
import com.combatauras.tracker.ChatTriggers;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.plugins.screenmarkers.ScreenMarkerPlugin;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.PluginErrorPanel;
import net.runelite.client.ui.components.colorpicker.ColorPickerManager;
import net.runelite.client.util.ImageUtil;

/**
 * Sidebar panel listing the custom messages, one collapsible section each. It is laid out like RuneLite's Screen
 * Markers panel (title, add icon, empty text) and its settings page (sections, rows), using RuneLite's own components
 * and icons so that it follows the client's theme. Swing thread only.
 */
@Singleton
public class MessagesPanel extends PluginPanel
{
    private static final ImageIcon ADD_ICON;
    private static final ImageIcon ADD_HOVER_ICON;

    static
    {
        BufferedImage add = ImageUtil.loadImageResource(ScreenMarkerPlugin.class, "add_icon.png");
        ADD_ICON = new ImageIcon(add);
        ADD_HOVER_ICON = new ImageIcon(ImageUtil.alphaOffset(add, 0.53f));
    }

    private final CustomMessages messages;
    private final ChatTriggers chatTriggers;
    private final ClientThread clientThread;
    private final IconLoader icons;
    private final ColorPickerManager colorPickers;
    /** Slots of the sections that are open, kept across rebuilds. */
    private final Set<Integer> open = new HashSet<>();

    @Inject
    public MessagesPanel(CustomMessages messages, ChatTriggers chatTriggers, ClientThread clientThread, IconLoader icons,
        ColorPickerManager colorPickers)
    {
        this.messages = messages;
        this.chatTriggers = chatTriggers;
        this.clientThread = clientThread;
        this.icons = icons;
        this.colorPickers = colorPickers;
        setBorder(new EmptyBorder(10, 10, 10, 10));
        setLayout(new DynamicGridLayout(0, 1, 0, 5));
        rebuild();
    }

    /** Shows the current list, after messages were added, deleted or loaded from another profile. */
    public void rebuild()
    {
        removeAll();
        add(header());
        if (messages.all().isEmpty())
        {
            PluginErrorPanel empty = new PluginErrorPanel();
            empty.setContent("Custom Messages", "Glow the screen when a chat<br>message matches your words.");
            add(empty);
        }
        for (CustomMessage m : messages.all())
        {
            add(new MessageSection(m, this));
        }
        revalidate();
        repaint();
    }

    private JPanel header()
    {
        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(new EmptyBorder(1, 0, 10, 0));
        JLabel title = new JLabel("Custom Messages");
        title.setForeground(Color.WHITE);
        JLabel add = new JLabel(ADD_ICON);
        add.setToolTipText("Add new message");
        add.addMouseListener(new MouseAdapter()
        {
            @Override
            public void mousePressed(MouseEvent e)
            {
                boolean first = messages.all().isEmpty();
                CustomMessage m = messages.add();
                open.add(m.slot);
                if (first)
                {
                    rebuild(); // replaces the empty text
                    return;
                }
                // Not a rebuild: that would drop text still being typed in another section
                MessagesPanel.this.add(new MessageSection(m, MessagesPanel.this));
                revalidate();
            }

            @Override
            public void mouseEntered(MouseEvent e)
            {
                add.setIcon(ADD_HOVER_ICON);
            }

            @Override
            public void mouseExited(MouseEvent e)
            {
                add.setIcon(ADD_ICON);
            }
        });
        header.add(title, BorderLayout.WEST);
        header.add(add, BorderLayout.EAST);
        return header;
    }

    // ---- what the sections need

    void save()
    {
        messages.save();
    }

    void preview(CustomMessage m)
    {
        clientThread.invokeLater(() -> chatTriggers.preview(m.slot, System.nanoTime()));
    }

    void delete(CustomMessage m)
    {
        int result = JOptionPane.showOptionDialog(this, "Are you sure you want to delete \"" + m.name + "\"?",
            "Are you sure?", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE,
            null, new String[]{"Yes", "No"}, "No");
        if (result == JOptionPane.YES_OPTION)
        {
            open.remove(m.slot);
            messages.remove(m);
            rebuild();
        }
    }

    boolean isOpen(CustomMessage m)
    {
        return open.contains(m.slot);
    }

    void setOpen(CustomMessage m, boolean isOpen)
    {
        if (isOpen)
        {
            open.add(m.slot);
        }
        else
        {
            open.remove(m.slot);
        }
    }

    IconLoader icons()
    {
        return icons;
    }

    ColorPickerManager colorPickers()
    {
        return colorPickers;
    }
}

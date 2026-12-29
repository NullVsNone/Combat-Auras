package com.combatauras.panel;

import com.combatauras.message.CustomMessage;
import com.combatauras.message.CustomMessages;
import com.combatauras.tracker.ChatTriggers;
import java.awt.BorderLayout;
import java.awt.Font;
import java.util.HashSet;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.colorpicker.ColorPickerManager;

/** Sidebar panel listing the custom messages, one collapsible card each. Swing thread only. */
@Singleton
public class MessagesPanel extends PluginPanel
{
    private final CustomMessages messages;
    private final ChatTriggers chatTriggers;
    private final ClientThread clientThread;
    private final IconLoader icons;
    private final ColorPickerManager colorPickers;
    /** Slots of the cards that are open, kept across rebuilds. */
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
        rebuild();
    }

    /** Shows the current list, after messages were added, deleted or loaded from another profile. */
    public void rebuild()
    {
        removeAll();
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(2, 0, 6, 0));
        JLabel title = new JLabel("Custom messages");
        title.setFont(FontManager.getRunescapeBoldFont());
        title.setForeground(java.awt.Color.WHITE);
        JButton add = new JButton("Add");
        add.setToolTipText("Add a message");
        add.setFocusPainted(false);
        add.addActionListener(e ->
        {
            open.add(messages.add().slot);
            rebuild();
        });
        header.add(title, BorderLayout.CENTER);
        header.add(add, BorderLayout.EAST);
        add(header);

        if (messages.all().isEmpty())
        {
            JLabel empty = new JLabel("<html><div style='width:150px'>No messages yet. Add one to glow the screen when a chat message matches your"
                + " words, or when another plugin asks for it.</div></html>");
            Font small = FontManager.getRunescapeSmallFont();
            empty.setFont(small);
            empty.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
            add(empty);
        }
        for (CustomMessage m : messages.all())
        {
            add(new MessageCard(m, this));
        }
        revalidate();
        repaint();
    }

    // ---- what the cards need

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
        int answer = JOptionPane.showConfirmDialog(this, "Delete \"" + m.name + "\"?", "Delete message",
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer == JOptionPane.OK_OPTION)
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

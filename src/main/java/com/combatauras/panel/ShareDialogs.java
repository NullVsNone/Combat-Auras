package com.combatauras.panel;

import com.combatauras.message.CustomMessage;
import com.combatauras.settings.Settings;
import com.combatauras.share.Sharing;
import com.combatauras.style.VisualStyle;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.JCheckBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/** Export and Import: the clipboard, and what the player is asked and told along the way. Swing thread only. */
@Singleton
public class ShareDialogs
{
    private static final int MAX_LISTED = 10;
    private static final int MAX_LIST_HEIGHT = 300;

    private final Sharing sharing;
    private final Settings settings;

    @Inject
    public ShareDialogs(Sharing sharing, Settings settings)
    {
        this.sharing = sharing;
        this.settings = settings;
    }

    void exportMessages(Component parent, List<CustomMessage> messages)
    {
        copy(parent, sharing.exportMessages(messages), count(messages.size(), "message"));
    }

    void exportStyles(Component parent, List<VisualStyle> styles)
    {
        copy(parent, sharing.exportStyles(styles), count(styles.size(), "style"));
    }

    private static void copy(Component parent, String text, String what)
    {
        try
        {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), null);
        }
        catch (IllegalStateException e) // another program is using it
        {
            tell(parent, "Export", "Could not reach the clipboard. Try again.");
            return;
        }
        tell(parent, "Export", "Copied " + what + " to your clipboard. Paste it anywhere to share it.");
    }

    /** Asks which ones, with all of them ticked. @return the chosen ones; empty when cancelled */
    <T> List<T> choose(Component parent, List<T> entries, List<String> names)
    {
        JPanel list = new JPanel(new GridLayout(0, 1));
        List<JCheckBox> boxes = new ArrayList<>();
        JCheckBox all = new JCheckBox("Select all", true);
        all.addActionListener(e -> boxes.forEach(b -> b.setSelected(all.isSelected())));
        list.add(all);
        for (String name : names)
        {
            JCheckBox box = new JCheckBox(name, true);
            box.addActionListener(e -> all.setSelected(boxes.stream().allMatch(JCheckBox::isSelected)));
            boxes.add(box);
            list.add(box);
        }
        JScrollPane scroll = new JScrollPane(list);
        Dimension size = scroll.getPreferredSize();
        if (size.height > MAX_LIST_HEIGHT)
        {
            scroll.setPreferredSize(new Dimension(size.width + 20, MAX_LIST_HEIGHT));
        }
        List<T> chosen = new ArrayList<>();
        if (ask(parent, "Export", scroll))
        {
            for (int i = 0; i < boxes.size(); i++)
            {
                if (boxes.get(i).isSelected())
                {
                    chosen.add(entries.get(i));
                }
            }
        }
        return chosen;
    }

    /** Adds whatever export is on the clipboard, after asking. @return whether anything was added */
    boolean importFromClipboard(Component parent)
    {
        Sharing.Import items = sharing.read(clipboardText());
        if (items == null)
        {
            tell(parent, "Import", "There is no Combat Auras export on your clipboard.\nCopy the text you were sent, then try again.");
            return false;
        }
        if (items.isEmpty())
        {
            tell(parent, "Import", "You already have everything in this export.");
            return false;
        }
        if (!ask(parent, "Import", summary(items, settings.get().customMessages)))
        {
            return false;
        }
        sharing.add(items);
        return true;
    }

    static String summary(Sharing.Import items, boolean messagesOn)
    {
        String what = Stream.of(count(items.messages.size(), "message"), count(items.styles.size(), "style"))
            .filter(s -> !s.startsWith("0 "))
            .collect(Collectors.joining(" and "));
        List<String> names = Stream.concat(items.messages.stream().map(m -> m.name), items.styles.stream().map(s -> s.name))
            .collect(Collectors.toList());
        StringBuilder text = new StringBuilder("Add " + what + "?\n");
        for (int i = 0; i < Math.min(names.size(), MAX_LISTED); i++)
        {
            text.append("\n- ").append(names.get(i));
        }
        if (names.size() > MAX_LISTED)
        {
            text.append("\n- and ").append(names.size() - MAX_LISTED).append(" more");
        }
        if (!items.messages.isEmpty() && !messagesOn)
        {
            text.append("\n\nMessages only show while \"Enable custom messages (sidepanel)\" is on in the settings.");
        }
        return text.toString();
    }

    private static String count(int n, String noun)
    {
        return n + " " + noun + (n == 1 ? "" : "s");
    }

    private static String clipboardText()
    {
        try
        {
            return (String) Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor);
        }
        catch (UnsupportedFlavorException | IOException | IllegalStateException e)
        {
            return null; // empty, an image, or in use by another program
        }
    }

    private static boolean ask(Component parent, String action, Object content)
    {
        return JOptionPane.showOptionDialog(parent, content, action, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE,
            null, new String[]{action, "Cancel"}, action) == JOptionPane.OK_OPTION;
    }

    private static void tell(Component parent, String title, String text)
    {
        JOptionPane.showMessageDialog(parent, text, title, JOptionPane.PLAIN_MESSAGE);
    }
}

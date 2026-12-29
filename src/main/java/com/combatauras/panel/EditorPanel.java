package com.combatauras.panel;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import net.runelite.client.plugins.screenmarkers.ScreenMarkerPlugin;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.components.PluginErrorPanel;
import net.runelite.client.util.ImageUtil;

/**
 * One tab of the side panel: a list the player adds to and deletes from, one collapsible section per entry. Laid out
 * like RuneLite's Screen Markers panel (title, add icon, empty text), with its icons and components. Swing thread only.
 */
abstract class EditorPanel<T> extends JPanel
{
    private static final ImageIcon ADD_ICON;
    private static final ImageIcon ADD_HOVER_ICON;

    static
    {
        BufferedImage add = ImageUtil.loadImageResource(ScreenMarkerPlugin.class, "add_icon.png");
        ADD_ICON = new ImageIcon(add);
        ADD_HOVER_ICON = new ImageIcon(ImageUtil.alphaOffset(add, 0.53f));
    }

    private final String title;
    private final String addText;
    private final String emptyText;
    /** IDs of the sections that are open, kept across rebuilds. */
    private final Set<Integer> open = new HashSet<>();

    EditorPanel(String title, String addText, String emptyText)
    {
        this.title = title;
        this.addText = addText;
        this.emptyText = emptyText;
        setLayout(new DynamicGridLayout(0, 1, 0, 5));
    }

    abstract List<T> entries();

    abstract EditorSection section(T entry);

    /** Adds a new entry and returns its ID. */
    abstract int create();

    abstract void save();

    /** For anything below the list. */
    void addFooter()
    {
    }

    /** Shows the current list. */
    void rebuild()
    {
        removeAll(); // text still being typed is saved as its field goes, before the new sections read it
        add(header());
        if (entries().isEmpty())
        {
            PluginErrorPanel empty = new PluginErrorPanel();
            empty.setContent(title, emptyText);
            add(empty);
        }
        for (T entry : entries())
        {
            add(section(entry));
        }
        addFooter();
        revalidate();
        repaint();
    }

    /** Rebuilt each time its tab comes up, since the other tab can rename, add or delete what this one lists. */
    @Override
    public void addNotify()
    {
        rebuild();
        super.addNotify();
    }

    private JPanel header()
    {
        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(new EmptyBorder(1, 0, 10, 0));
        JLabel label = new JLabel(title);
        label.setForeground(Color.WHITE);
        JLabel add = new JLabel(ADD_ICON);
        add.setToolTipText(addText);
        add.addMouseListener(new MouseAdapter()
        {
            @Override
            public void mousePressed(MouseEvent e)
            {
                open.add(create());
                rebuild();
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
        header.add(label, BorderLayout.WEST);
        header.add(add, BorderLayout.EAST);
        return header;
    }

    /** Asks first, as RuneLite's settings page does before a reset. */
    boolean confirmDelete(String name, String consequence)
    {
        int result = JOptionPane.showOptionDialog(this, "Are you sure you want to delete \"" + name + "\"?" + consequence,
            "Are you sure?", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE,
            null, new String[]{"Yes", "No"}, "No");
        return result == JOptionPane.YES_OPTION;
    }

    boolean isOpen(int id)
    {
        return open.contains(id);
    }

    void setOpen(int id, boolean isOpen)
    {
        if (isOpen)
        {
            open.add(id);
        }
        else
        {
            open.remove(id);
        }
    }
}

package com.combatauras.panel;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.stream.Collectors;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import net.runelite.client.plugins.screenmarkers.ScreenMarkerPlugin;
import net.runelite.client.ui.components.PluginErrorPanel;
import net.runelite.client.util.ImageUtil;

/**
 * One tab of the side panel: a list the player adds to and deletes from, one collapsible section per entry. Laid out
 * like RuneLite's Screen Markers panel (title, add icon, empty text), with its icons and components. Swing thread only.
 */
abstract class EditorPanel<T> extends SectionPanel
{
    private static final ImageIcon ADD_ICON;
    private static final ImageIcon ADD_HOVER_ICON;

    static
    {
        BufferedImage add = ImageUtil.loadImageResource(ScreenMarkerPlugin.class, "add_icon.png");
        ADD_ICON = new ImageIcon(add);
        ADD_HOVER_ICON = new ImageIcon(ImageUtil.alphaOffset(add, 0.53f));
    }

    final ShareDialogs share;
    private final String title;
    private final String addText;
    private final String emptyText;

    EditorPanel(ShareDialogs share, String title, String addText, String emptyText)
    {
        this.share = share;
        this.title = title;
        this.addText = addText;
        this.emptyText = emptyText;
    }

    abstract List<T> entries();

    abstract EditorSection section(T entry);

    /** One that is always there, above the list; null for none. */
    EditorSection fixedSection()
    {
        return null;
    }

    /** Adds a new entry and returns its ID. */
    abstract int create();

    abstract String nameOf(T entry);

    /** Copies them to the clipboard as text. */
    abstract void export(List<T> chosen);

    @Override
    void build()
    {
        add(header());
        add(shareButtons());
        EditorSection fixed = fixedSection();
        if (fixed != null)
        {
            add(fixed);
        }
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
                setOpen(create(), true);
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

    private JPanel shareButtons()
    {
        JButton importButton = new JButton("Import");
        importButton.setToolTipText("Add messages or styles that someone exported, from your clipboard");
        importButton.addActionListener(e ->
        {
            if (share.importFromClipboard(this))
            {
                rebuild();
            }
        });
        JButton exportButton = new JButton("Export");
        exportButton.setToolTipText("Pick which ones to copy to your clipboard, to share them");
        exportButton.setEnabled(!entries().isEmpty());
        exportButton.addActionListener(e ->
        {
            List<T> chosen = share.choose(this, entries(), entries().stream().map(this::nameOf).collect(Collectors.toList()));
            if (!chosen.isEmpty())
            {
                export(chosen);
            }
        });
        JPanel buttons = new JPanel(new GridLayout(1, 2, 5, 0));
        buttons.setBorder(new EmptyBorder(0, 0, 5, 0));
        buttons.add(importButton);
        buttons.add(exportButton);
        return buttons;
    }

    boolean confirmDelete(String name, String consequence)
    {
        return confirm("Are you sure you want to delete \"" + name + "\"?" + consequence);
    }

    /** As RuneLite's settings page asks before a reset. */
    boolean confirm(String question)
    {
        int result = JOptionPane.showOptionDialog(this, question,
            "Are you sure?", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE,
            null, new String[]{"Yes", "No"}, "No");
        return result == JOptionPane.YES_OPTION;
    }
}

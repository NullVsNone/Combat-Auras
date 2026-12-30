package com.combatauras.panel;

import java.util.HashSet;
import java.util.Set;
import javax.swing.JPanel;
import net.runelite.client.ui.DynamicGridLayout;

/** One tab of the side panel: a column of collapsible sections. Swing thread only. */
abstract class SectionPanel extends JPanel
{
    /** IDs of the sections that are open, kept across rebuilds. */
    private final Set<Integer> open = new HashSet<>();

    SectionPanel()
    {
        setLayout(new DynamicGridLayout(0, 1, 0, 5));
    }

    /** Adds everything the tab shows. */
    abstract void build();

    /** Called after every edit in a section. */
    abstract void save();

    /** Shows the current values. */
    void rebuild()
    {
        removeAll(); // text still being typed is saved as its field goes, before the new sections read it
        build();
        revalidate();
        repaint();
    }

    /** Rebuilt each time its tab comes up, since other tabs and the settings page can change what this one shows. */
    @Override
    public void addNotify()
    {
        rebuild();
        super.addNotify();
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

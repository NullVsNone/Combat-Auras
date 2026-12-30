package com.combatauras.panel;

import com.combatauras.style.VisualStyle;
import com.combatauras.style.VisualStyles;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.ItemEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.ColorJButton;
import net.runelite.client.ui.components.TitleCaseListCellRenderer;
import net.runelite.client.ui.components.colorpicker.ColorPickerManager;
import net.runelite.client.ui.components.colorpicker.RuneliteColorPicker;
import net.runelite.client.util.ColorUtil;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.SwingUtil;

/**
 * A collapsible section of the side panel, built the way RuneLite's settings page (ConfigPanel) builds one: an orange
 * header that opens and closes it, then a row per setting with the same control that page uses for that kind of value.
 * Every change is saved as it is made.
 */
abstract class EditorSection extends JPanel
{
    /** As on the settings page; most numbers here are small, and that leaves room for their labels. */
    private static final int SPINNER_COLUMNS = 6;
    private static final int SMALL_SPINNER_COLUMNS = 4;
    private static final int COMBO_BOX_HEIGHT = 22;
    /** Leaves room for the row's label; a longer choice shows in full in the open list and the tooltip. */
    static final int COMBO_BOX_WIDTH = 130;
    private static final ImageIcon EXPAND_ICON;
    private static final ImageIcon RETRACT_ICON;

    static
    {
        BufferedImage arrow = ImageUtil.loadImageResource(PluginPanel.class, "/util/arrow_right.png");
        arrow = ImageUtil.luminanceOffset(arrow, -121);
        EXPAND_ICON = new ImageIcon(arrow);
        RETRACT_ICON = new ImageIcon(ImageUtil.rotateImage(arrow, Math.PI / 2));
    }

    private final SectionPanel panel;
    private final int id;
    private final TitleCaseListCellRenderer renderer = new TitleCaseListCellRenderer();
    private final JButton toggle = new JButton();
    private final JLabel name = new JLabel();
    private final JPanel contents = new JPanel(new DynamicGridLayout(0, 1, 0, 5));

    /** @param id what the panel remembers this section being open by */
    EditorSection(SectionPanel panel, int id)
    {
        this.panel = panel;
        this.id = id;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        contents.setBorder(new CompoundBorder(
            new MatteBorder(0, 0, 1, 0, ColorScheme.MEDIUM_GRAY_COLOR),
            new EmptyBorder(PluginPanel.BORDER_OFFSET, 0, PluginPanel.BORDER_OFFSET, 0)));
        setOpen(panel.isOpen(id));
    }

    /** Puts the section together once its rows are in. @param control right-hand side of the header, or null */
    void finish(JComponent control)
    {
        add(header(control));
        add(contents);
        refreshName();
    }

    abstract String title();

    /** Off entries show their name in gray. */
    boolean isOn()
    {
        return true;
    }

    private JPanel header(JComponent control)
    {
        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(new CompoundBorder(
            new MatteBorder(0, 0, 1, 0, ColorScheme.MEDIUM_GRAY_COLOR),
            new EmptyBorder(0, 0, 3, 1)));
        toggle.setPreferredSize(new Dimension(18, 0));
        toggle.setBorder(new EmptyBorder(0, 0, 0, 5));
        SwingUtil.removeButtonDecorations(toggle);
        toggle.addActionListener(e -> setOpen(!contents.isVisible()));
        header.add(toggle, BorderLayout.WEST);

        name.setFont(FontManager.getRunescapeBoldFont());
        MouseAdapter click = new MouseAdapter()
        {
            @Override
            public void mouseClicked(MouseEvent e)
            {
                setOpen(!contents.isVisible());
            }
        };
        name.addMouseListener(click);
        header.addMouseListener(click);
        header.add(name, BorderLayout.CENTER);

        if (control != null)
        {
            header.add(control, BorderLayout.EAST);
        }
        return header;
    }

    private void setOpen(boolean open)
    {
        contents.setVisible(open);
        toggle.setIcon(open ? RETRACT_ICON : EXPAND_ICON);
        toggle.setToolTipText(open ? "Retract" : "Expand");
        panel.setOpen(id, open);
        panel.revalidate();
    }

    private void refreshName()
    {
        name.setText(title());
        name.setForeground(isOn() ? ColorScheme.BRAND_ORANGE : ColorScheme.LIGHT_GRAY_COLOR);
    }

    /** Call after every edit. */
    void changed()
    {
        panel.save();
        refreshName();
    }

    void button(String text, String tooltip, Runnable action)
    {
        JButton button = new JButton(text);
        button.setToolTipText(tooltip);
        button.addActionListener(e -> action.run());
        contents.add(button);
    }

    /** Names the rows that follow it. */
    void heading(String text)
    {
        JLabel heading = new JLabel(text);
        heading.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
        contents.add(heading);
    }

    // ---- rows and controls, as on RuneLite's settings page

    /** Label on the left, control on the right. */
    JPanel row(String text, String description, JComponent control)
    {
        return row(text, description, control, BorderLayout.EAST);
    }

    /** Label on top, control under it. */
    void below(String text, String description, JComponent control)
    {
        row(text, description, control, BorderLayout.SOUTH);
    }

    private JPanel row(String text, String description, JComponent control, String side)
    {
        JPanel row = new JPanel(new BorderLayout());
        JLabel label = new JLabel(text);
        label.setForeground(Color.WHITE);
        label.setToolTipText("<html>" + text + ":<br>" + description + "</html>");
        row.add(label, BorderLayout.CENTER);
        row.add(control, side);
        contents.add(row);
        return row;
    }

    JCheckBox checkbox(boolean on, Consumer<Boolean> set)
    {
        JCheckBox checkbox = new JCheckBox();
        checkbox.setSelected(on);
        checkbox.addActionListener(e ->
        {
            set.accept(checkbox.isSelected());
            changed();
        });
        return checkbox;
    }

    JSpinner spinner(int value, int min, int max, Consumer<Integer> set)
    {
        JSpinner spinner = new JSpinner(new SpinnerNumberModel(value, min, max, 1));
        JSpinner.NumberEditor editor = new JSpinner.NumberEditor(spinner, "0"); // no thousands separators in IDs
        editor.getTextField().setColumns(max > 9999 ? SPINNER_COLUMNS : SMALL_SPINNER_COLUMNS);
        spinner.setEditor(editor);
        spinner.addChangeListener(e ->
        {
            set.accept((Integer) spinner.getValue());
            changed();
        });
        return spinner;
    }

    /** @param title what the color picker calls it */
    ColorJButton color(ColorPickerManager pickers, Color current, String title, Consumer<Color> set)
    {
        ColorJButton button = new ColorJButton(hex(current), current);
        button.setFocusable(false);
        button.addMouseListener(new MouseAdapter()
        {
            @Override
            public void mouseClicked(MouseEvent e)
            {
                RuneliteColorPicker picker = pickers.create(EditorSection.this, button.getColor(), title, false);
                picker.setLocationRelativeTo(button);
                picker.setOnColorChange(c ->
                {
                    button.setColor(c);
                    button.setText(hex(c));
                });
                picker.setOnClose(c ->
                {
                    set.accept(c);
                    changed();
                });
                picker.setVisible(true);
            }
        });
        return button;
    }

    private static String hex(Color color)
    {
        return "#" + ColorUtil.colorToAlphaHexCode(color).toUpperCase();
    }

    <T> JComboBox<T> comboBox(T[] values, T selected, int width, Consumer<T> set)
    {
        JComboBox<T> box = new JComboBox<>(values);
        box.setRenderer(renderer);
        box.setPreferredSize(new Dimension(width, COMBO_BOX_HEIGHT));
        box.setSelectedItem(selected);
        box.setToolTipText(selected.toString());
        box.addItemListener(e ->
        {
            if (e.getStateChange() == ItemEvent.SELECTED)
            {
                T value = values[box.getSelectedIndex()];
                box.setToolTipText(value.toString());
                set.accept(value);
                changed();
            }
        });
        return box;
    }

    /** Every visual style there is, after the default one. */
    JComboBox<VisualStyle> styleBox(VisualStyles styles, VisualStyle selected, int width, Consumer<VisualStyle> set)
    {
        List<VisualStyle> values = new ArrayList<>(styles.all());
        values.add(0, styles.defaultStyle());
        return comboBox(values.toArray(new VisualStyle[0]), selected, width, set);
    }

    /** Pick any number of them. */
    <T extends Enum<T>> JList<T> multiSelect(T[] values, Set<T> selected, Consumer<Set<T>> set)
    {
        JList<T> list = new JList<>(values);
        list.setCellRenderer(renderer);
        list.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        list.setSelectedIndices(selected.stream().mapToInt(Enum::ordinal).toArray());
        Set<T> last = new HashSet<>(selected);
        list.addListSelectionListener(e ->
        {
            Set<T> chosen = new HashSet<>(list.getSelectedValuesList());
            if (!e.getValueIsAdjusting() && !chosen.equals(last))
            {
                last.clear();
                last.addAll(chosen);
                set.accept(chosen);
                changed();
            }
        });
        return list;
    }

    interface TextChange
    {
        void accept(JTextArea area, String text);
    }

    /** Hands over the text when the field loses focus or goes away, or Enter is pressed, if it changed. */
    static JTextArea textArea(String text, TextChange set)
    {
        Runnable[] commit = new Runnable[1];
        JTextArea area = new JTextArea(text)
        {
            @Override
            public void removeNotify()
            {
                commit[0].run(); // focusLost would only come after whatever replaces this field was built
                super.removeNotify();
            }
        };
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        String[] last = {text};
        commit[0] = () ->
        {
            if (!area.getText().equals(last[0]))
            {
                set.accept(area, area.getText().replace('\n', ' ')); // pasted line breaks
                last[0] = area.getText();
            }
        };
        area.addFocusListener(new FocusAdapter()
        {
            @Override
            public void focusLost(FocusEvent e)
            {
                commit[0].run();
            }
        });
        area.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "commit");
        area.getActionMap().put("commit", new AbstractAction()
        {
            @Override
            public void actionPerformed(ActionEvent e)
            {
                commit[0].run();
            }
        });
        return area;
    }
}

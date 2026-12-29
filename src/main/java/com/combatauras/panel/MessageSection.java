package com.combatauras.panel;

import com.combatauras.message.CustomMessage;
import com.combatauras.message.IconType;
import com.combatauras.model.MessageSource;
import com.combatauras.model.VisualStyle;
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
import java.util.HashSet;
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
import javax.swing.SwingConstants;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.ColorJButton;
import net.runelite.client.ui.components.TitleCaseListCellRenderer;
import net.runelite.client.ui.components.colorpicker.RuneliteColorPicker;
import net.runelite.client.util.ColorUtil;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.SwingUtil;

/**
 * One custom message, built the way RuneLite's settings page (ConfigPanel) builds a section: an orange header that
 * opens and closes it, then a row per setting with the same control that page uses for that kind of value. Every change
 * is saved as it is made.
 */
class MessageSection extends JPanel
{
    private static final int SPINNER_COLUMNS = 6;
    /** Leaves room for the row's label; a longer choice shows in full in the open list and the tooltip. */
    private static final Dimension COMBO_BOX_SIZE = new Dimension(130, 22);
    private static final ImageIcon EXPAND_ICON;
    private static final ImageIcon RETRACT_ICON;

    static
    {
        BufferedImage arrow = ImageUtil.loadImageResource(PluginPanel.class, "/util/arrow_right.png");
        arrow = ImageUtil.luminanceOffset(arrow, -121);
        EXPAND_ICON = new ImageIcon(arrow);
        RETRACT_ICON = new ImageIcon(ImageUtil.rotateImage(arrow, Math.PI / 2));
    }

    private final CustomMessage message;
    private final MessagesPanel panel;
    private final TitleCaseListCellRenderer enumRenderer = new TitleCaseListCellRenderer();
    private final JButton toggle = new JButton();
    private final JLabel name = new JLabel();
    private final JPanel contents = new JPanel(new DynamicGridLayout(0, 1, 0, 5));
    private final JLabel iconPreview = new JLabel();
    private JPanel iconPreviewRow;

    MessageSection(CustomMessage message, MessagesPanel panel)
    {
        this.message = message;
        this.panel = panel;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        add(header());
        contents.setBorder(new CompoundBorder(
            new MatteBorder(0, 0, 1, 0, ColorScheme.MEDIUM_GRAY_COLOR),
            new EmptyBorder(PluginPanel.BORDER_OFFSET, 0, PluginPanel.BORDER_OFFSET, 0)));
        fillContents();
        add(contents);
        setOpen(panel.isOpen(message));
        refreshName();
    }

    private JPanel header()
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

        JCheckBox enabled = checkbox(message.enabled, on -> message.enabled = on);
        enabled.setToolTipText("Enable this message");
        header.add(enabled, BorderLayout.EAST);
        return header;
    }

    private void setOpen(boolean open)
    {
        contents.setVisible(open);
        toggle.setIcon(open ? RETRACT_ICON : EXPAND_ICON);
        toggle.setToolTipText(open ? "Retract" : "Expand");
        panel.setOpen(message, open);
        panel.revalidate();
    }

    private void refreshName()
    {
        name.setText(message.name);
        name.setForeground(message.enabled ? ColorScheme.BRAND_ORANGE : ColorScheme.LIGHT_GRAY_COLOR);
    }

    private void changed()
    {
        panel.save();
        refreshName();
    }

    private void fillContents()
    {
        below("Name", "What to call this message.", textArea(message.name, (area, text) ->
        {
            message.name = text;
            changed();
            area.setText(message.name); // a blank name falls back to "Message N"
        }));
        below("Messages", "Phrases to watch for, separated by commas. Case-insensitive, matched anywhere in the line;"
            + " * matches any text (e.g. need heals, *stack*).", textArea(message.phrases, (area, text) ->
        {
            message.phrases = text;
            changed();
        }));
        row("Chat types", "Which chat channels can trigger this message. Ctrl/Shift-click to pick several.", sources());
        row("Allow other plugins", "Let your other plugins (such as Watchdog) trigger this message, with or without phrases.",
            checkbox(message.fromPlugins, on -> message.fromPlugins = on));
        row("Slot number", "The number another plugin sends to trigger this message.", new JLabel(String.valueOf(message.slot)));
        row("Color", "Color of this message's screen glow.", color());
        row("Screen glow", "Show the screen-edge glow.", checkbox(message.glow, on -> message.glow = on));
        row("Heartbeat pulse", "Low-HP-style heartbeat on this screen glow, in percent. 0 keeps it steady.",
            spinner(message.pulse, 0, 100, v -> message.pulse = v));
        row("Duration", "Seconds it stays up after it last triggered.",
            spinner(message.durationSeconds, 1, CustomMessage.MAX_DURATION_SECONDS, v -> message.durationSeconds = v));
        row("Visual style", "Which look this message uses: the shared settings, or one of the Visual Style 1-4 sections.",
            comboBox(VisualStyle.values(), message.style, v -> message.style = v));

        row("Shower icon", "Shower an item or a game sprite down the screen (needs Allow icon showers).",
            comboBox(IconType.values(), message.iconType, v ->
            {
                message.iconType = v;
                refreshIcon();
            }));
        row("Icon ID", "The item or sprite ID. The OSRS Wiki lists item IDs on each item's page.",
            spinner(message.iconId, 0, Integer.MAX_VALUE, v ->
            {
                message.iconId = v;
                refreshIcon();
            }));
        iconPreview.setHorizontalTextPosition(SwingConstants.LEFT);
        iconPreviewRow = row("Icon", "The icon this ID stands for.", iconPreview);
        refreshIcon();

        JButton preview = new JButton("Preview");
        preview.setToolTipText("Show it now (while logged in)");
        preview.addActionListener(e -> panel.preview(message));
        contents.add(preview);
        JButton delete = new JButton("Delete");
        delete.addActionListener(e -> panel.delete(message));
        contents.add(delete);
    }

    private void refreshIcon()
    {
        IconType type = message.iconType;
        int id = message.iconId;
        iconPreviewRow.setVisible(type != IconType.NONE);
        if (type == IconType.NONE)
        {
            return;
        }
        panel.icons().load(type, id, (image, text) ->
        {
            if (message.iconType == type && message.iconId == id) // not changed again meanwhile
            {
                iconPreview.setIcon(image == null ? null : new ImageIcon(image));
                iconPreview.setText(image == null ? text : null);
                iconPreview.setToolTipText(text);
            }
        });
    }

    // ---- rows and controls, as on RuneLite's settings page

    /** Label on the left, control on the right. */
    private JPanel row(String text, String description, JComponent control)
    {
        return row(text, description, control, BorderLayout.EAST);
    }

    /** Label on top, control under it. */
    private void below(String text, String description, JComponent control)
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

    private JCheckBox checkbox(boolean on, Consumer<Boolean> set)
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

    private JSpinner spinner(int value, int min, int max, Consumer<Integer> set)
    {
        JSpinner spinner = new JSpinner(new SpinnerNumberModel(value, min, max, 1));
        JSpinner.NumberEditor editor = new JSpinner.NumberEditor(spinner, "0"); // no thousands separators in IDs
        editor.getTextField().setColumns(SPINNER_COLUMNS);
        spinner.setEditor(editor);
        spinner.addChangeListener(e ->
        {
            set.accept((Integer) spinner.getValue());
            changed();
        });
        return spinner;
    }

    private <T extends Enum<T>> JComboBox<T> comboBox(T[] values, T selected, Consumer<T> set)
    {
        JComboBox<T> box = new JComboBox<>(values);
        box.setRenderer(enumRenderer);
        box.setPreferredSize(COMBO_BOX_SIZE);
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

    private JList<MessageSource> sources()
    {
        MessageSource[] all = MessageSource.values();
        JList<MessageSource> list = new JList<>(all);
        list.setCellRenderer(enumRenderer);
        list.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        list.setSelectedIndices(message.sources.stream().mapToInt(Enum::ordinal).toArray());
        list.addListSelectionListener(e ->
        {
            Set<MessageSource> chosen = new HashSet<>(list.getSelectedValuesList());
            if (!e.getValueIsAdjusting() && !chosen.equals(message.sources))
            {
                message.sources = chosen;
                changed();
            }
        });
        return list;
    }

    private ColorJButton color()
    {
        Color current = new Color(message.color, true);
        ColorJButton button = new ColorJButton(hex(current), current);
        button.setFocusable(false);
        button.addMouseListener(new MouseAdapter()
        {
            @Override
            public void mouseClicked(MouseEvent e)
            {
                RuneliteColorPicker picker = panel.colorPickers().create(MessageSection.this, button.getColor(), message.name, false);
                picker.setLocationRelativeTo(button);
                picker.setOnColorChange(c ->
                {
                    button.setColor(c);
                    button.setText(hex(c));
                    message.color = c.getRGB();
                });
                picker.setOnClose(c -> changed());
                picker.setVisible(true);
            }
        });
        return button;
    }

    private static String hex(Color color)
    {
        return "#" + ColorUtil.colorToAlphaHexCode(color).toUpperCase();
    }

    private interface TextChange
    {
        void accept(JTextArea area, String text);
    }

    /** Hands over the text when the field loses focus or Enter is pressed, if it changed. */
    private static JTextArea textArea(String text, TextChange set)
    {
        JTextArea area = new JTextArea(text);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        String[] last = {text};
        Runnable commit = () ->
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
                commit.run();
            }
        });
        area.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "commit");
        area.getActionMap().put("commit", new AbstractAction()
        {
            @Override
            public void actionPerformed(ActionEvent e)
            {
                commit.run();
            }
        });
        return area;
    }
}

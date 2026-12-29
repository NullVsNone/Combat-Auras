package com.combatauras.panel;

import com.combatauras.message.CustomMessage;
import com.combatauras.message.IconType;
import com.combatauras.model.MessageSource;
import com.combatauras.model.VisualStyle;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.EmptyBorder;
import javax.swing.text.JTextComponent;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.components.colorpicker.RuneliteColorPicker;

/** One custom message: a header that opens and closes it, and its settings. Every change is saved as it is made. */
class MessageCard extends JPanel
{
    private final CustomMessage message;
    private final MessagesPanel panel;
    private final JLabel title = new JLabel();
    private final JPanel body = new JPanel(new GridBagLayout());
    private final JLabel iconPreview = new JLabel();
    private int row;

    MessageCard(CustomMessage message, MessagesPanel panel)
    {
        super(new BorderLayout());
        this.message = message;
        this.panel = panel;
        setBackground(ColorScheme.DARKER_GRAY_COLOR);

        add(header(), BorderLayout.NORTH);
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(2, 6, 6, 6));
        fillBody();
        add(body, BorderLayout.CENTER);
        body.setVisible(panel.isOpen(message));
        refreshHeader();
    }

    private JPanel header()
    {
        JPanel header = new JPanel(new BorderLayout(4, 0));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(4, 4, 4, 6));
        JCheckBox enabled = new JCheckBox("", message.enabled);
        enabled.setOpaque(false);
        enabled.setToolTipText("Turn this message on or off");
        enabled.addActionListener(e ->
        {
            message.enabled = enabled.isSelected();
            changed();
        });
        title.setFont(FontManager.getRunescapeSmallFont());
        title.setIconTextGap(6);
        title.setHorizontalTextPosition(JLabel.LEFT);
        title.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        title.setToolTipText("Open or close");
        MouseAdapter toggle = new MouseAdapter()
        {
            @Override
            public void mousePressed(MouseEvent e)
            {
                body.setVisible(!body.isVisible());
                panel.setOpen(message, body.isVisible());
                refreshHeader();
                panel.revalidate();
            }
        };
        title.addMouseListener(toggle);
        header.add(enabled, BorderLayout.WEST);
        header.add(title, BorderLayout.CENTER);
        JLabel arrow = new JLabel(new Arrow(body));
        arrow.setCursor(title.getCursor());
        arrow.addMouseListener(toggle);
        header.add(arrow, BorderLayout.EAST);
        return header;
    }

    private void refreshHeader()
    {
        title.setText(message.name);
        title.setForeground(message.enabled ? Color.WHITE : ColorScheme.LIGHT_GRAY_COLOR);
        setBorder(BorderFactory.createMatteBorder(0, 3, 0, 0, new Color(message.color)));
        repaint();
    }

    private void changed()
    {
        panel.save();
        refreshHeader();
    }

    private void fillBody()
    {
        JTextField name = new JTextField(message.name);
        onCommit(name, text ->
        {
            message.name = text;
            changed();
            name.setText(message.name); // a blank name falls back to "Message N"
        });
        field("Name", name, null);

        JTextArea phrases = new JTextArea(message.phrases, 3, 1);
        phrases.setLineWrap(true);
        phrases.setWrapStyleWord(true);
        phrases.setBackground(ColorScheme.DARK_GRAY_COLOR);
        phrases.setBorder(new EmptyBorder(3, 4, 3, 4));
        onCommit(phrases, text ->
        {
            message.phrases = text;
            changed();
        });
        wide(label("Words to watch for"));
        phrases.setToolTipText("<html>Separate several with commas. Upper or lower case does not matter, and they match"
            + " anywhere in the line.<br>* matches any text, e.g. need heals, *stack*</html>");
        wide(phrases);

        field("Chat types", sources(), "Which chat channels to look in");

        JCheckBox plugins = check("Other plugins can trigger it", message.fromPlugins, on -> message.fromPlugins = on);
        plugins.setToolTipText("Let another plugin (such as Watchdog) show this by sending Combat Auras slot " + message.slot);
        wide(plugins);
        field("Slot number", label(String.valueOf(message.slot)), "What another plugin sends to trigger this message");

        field("Color", color(), null);
        wide(check("Screen glow", message.glow, on -> message.glow = on));
        field("Visual style", combo(VisualStyle.values(), message.style, v -> message.style = v),
            "The shared look, or one of the Visual Style 1-4 sections in the plugin's settings");
        field("Heartbeat %", spinner(message.pulse, 0, 100, 5, v -> message.pulse = v), "0 keeps the glow steady");
        field("Seconds", spinner(message.durationSeconds, 1, CustomMessage.MAX_DURATION_SECONDS, 1,
            v -> message.durationSeconds = v), "How long it stays up after it last triggered");

        JSpinner id = spinner(message.iconId, 0, Integer.MAX_VALUE, 1, v ->
        {
            message.iconId = v;
            refreshIcon();
        });
        id.setEnabled(message.iconType != IconType.NONE);
        field("Icon", combo(IconType.values(), message.iconType, v ->
        {
            message.iconType = v;
            id.setEnabled(v != IconType.NONE);
            refreshIcon();
        }), "Icon that showers down the screen (needs Allow icon showers)");
        field("Icon ID", id, "The OSRS Wiki lists item IDs on each item's page, under Advanced data");
        iconPreview.setFont(FontManager.getRunescapeSmallFont());
        iconPreview.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
        wide(iconPreview);
        refreshIcon();

        JPanel buttons = new JPanel(new GridLayout(1, 2, 6, 0));
        buttons.setOpaque(false);
        buttons.setBorder(new EmptyBorder(4, 0, 0, 0));
        JButton preview = button("Preview", e -> panel.preview(message));
        preview.setToolTipText("Show it now (while logged in)");
        buttons.add(preview);
        buttons.add(button("Delete", e -> panel.delete(message)));
        wide(buttons);
    }

    private void refreshIcon()
    {
        IconType type = message.iconType;
        int id = message.iconId;
        iconPreview.setVisible(type != IconType.NONE);
        if (type == IconType.NONE)
        {
            return;
        }
        panel.icons().load(type, id, (image, text) ->
        {
            if (message.iconType == type && message.iconId == id) // not changed again meanwhile
            {
                iconPreview.setIcon(image == null ? null : new ImageIcon(image));
                iconPreview.setText(text);
            }
        });
    }

    // ---- controls

    /** A button listing the chosen channels; it opens a checklist that stays up while several are ticked. */
    private JButton sources()
    {
        JButton button = button(sourceText(), null);
        JPopupMenu menu = new JPopupMenu();
        for (MessageSource source : MessageSource.values())
        {
            JCheckBox box = new JCheckBox(source.toString(), message.sources.contains(source));
            box.addActionListener(e ->
            {
                if (box.isSelected())
                {
                    message.sources.add(source);
                }
                else
                {
                    message.sources.remove(source);
                }
                changed();
                button.setText(sourceText());
            });
            menu.add(box);
        }
        button.addActionListener(e -> menu.show(button, 0, button.getHeight()));
        return button;
    }

    private String sourceText()
    {
        if (message.sources.isEmpty())
        {
            return "None";
        }
        return message.sources.size() > 1 ? message.sources.size() + " chosen"
            : message.sources.stream().map(MessageSource::toString).collect(Collectors.joining());
    }

    private JButton color()
    {
        JButton button = button(" ", null);
        button.setBackground(new Color(message.color));
        button.setToolTipText("Pick a color and how strong it is");
        button.addActionListener(e ->
        {
            RuneliteColorPicker picker = panel.colorPickers().create(this, new Color(message.color, true), message.name, false);
            picker.setLocationRelativeTo(button);
            picker.setOnColorChange(c ->
            {
                message.color = c.getRGB();
                button.setBackground(new Color(message.color));
                refreshHeader();
            });
            picker.setOnClose(c -> changed());
            picker.setVisible(true);
        });
        return button;
    }

    private JCheckBox check(String text, boolean on, Consumer<Boolean> set)
    {
        JCheckBox box = new JCheckBox(text, on);
        box.setOpaque(false);
        box.setFont(FontManager.getRunescapeSmallFont());
        box.setMargin(new Insets(0, 0, 0, 0));
        box.addActionListener(e ->
        {
            set.accept(box.isSelected());
            changed();
        });
        return box;
    }

    private <T> JComboBox<T> combo(T[] values, T selected, Consumer<T> set)
    {
        JComboBox<T> box = new JComboBox<>(values);
        box.setSelectedItem(selected);
        box.setFont(FontManager.getRunescapeSmallFont());
        box.addActionListener(e ->
        {
            set.accept(values[box.getSelectedIndex()]);
            changed();
        });
        return box;
    }

    private JSpinner spinner(int value, int min, int max, int step, Consumer<Integer> set)
    {
        JSpinner spinner = new JSpinner(new SpinnerNumberModel(value, min, max, step));
        spinner.setEditor(new JSpinner.NumberEditor(spinner, "0")); // no thousands separators in IDs
        spinner.addChangeListener(e ->
        {
            set.accept((Integer) spinner.getValue());
            changed();
        });
        return spinner;
    }

    private static JButton button(String text, java.awt.event.ActionListener action)
    {
        JButton button = new JButton(text);
        button.setFont(FontManager.getRunescapeSmallFont());
        button.setMargin(new Insets(2, 4, 2, 4));
        button.setFocusPainted(false);
        if (action != null)
        {
            button.addActionListener(action);
        }
        return button;
    }

    private static JLabel label(String text)
    {
        JLabel label = new JLabel(text);
        label.setFont(FontManager.getRunescapeSmallFont());
        label.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
        return label;
    }

    /** Hands over the text when Enter is pressed or the field loses focus, if it changed. */
    private static void onCommit(JTextComponent field, Consumer<String> set)
    {
        String[] last = {field.getText()};
        Runnable commit = () ->
        {
            if (!field.getText().equals(last[0]))
            {
                set.accept(field.getText());
                last[0] = field.getText();
            }
        };
        field.addFocusListener(new FocusAdapter()
        {
            @Override
            public void focusLost(FocusEvent e)
            {
                commit.run();
            }
        });
        field.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "commit");
        field.getActionMap().put("commit", new AbstractAction()
        {
            @Override
            public void actionPerformed(ActionEvent e)
            {
                commit.run();
            }
        });
    }

    // ---- layout: label on the left, control filling the rest

    private void field(String text, JComponent control, String tooltip)
    {
        JLabel label = label(text);
        if (tooltip != null)
        {
            label.setToolTipText(tooltip);
            control.setToolTipText(tooltip);
        }
        body.add(label, at(0, 1, 0));
        // Wide contents (a long style name) must not push the card past the sidebar
        control.setPreferredSize(new Dimension(10, control.getPreferredSize().height));
        body.add(control, at(1, 1, 1));
        row++;
    }

    private void wide(JComponent control)
    {
        body.add(control, at(0, 2, 1));
        row++;
    }

    private GridBagConstraints at(int column, int span, double weight)
    {
        return new GridBagConstraints(column, row, span, 1, weight, 0, GridBagConstraints.WEST,
            GridBagConstraints.HORIZONTAL, new Insets(2, column == 0 ? 0 : 6, 2, 0), 0, 0);
    }

    /** Points down while the card is open, right while it is closed. */
    private static final class Arrow implements Icon
    {
        private final Component body;

        private Arrow(Component body)
        {
            this.body = body;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y)
        {
            g.setColor(ColorScheme.LIGHT_GRAY_COLOR);
            if (body.isVisible())
            {
                g.fillPolygon(new int[]{x, x + 8, x + 4}, new int[]{y + 2, y + 2, y + 7}, 3);
            }
            else
            {
                g.fillPolygon(new int[]{x + 2, x + 7, x + 2}, new int[]{y, y + 4, y + 8}, 3);
            }
        }

        @Override
        public int getIconWidth()
        {
            return 9;
        }

        @Override
        public int getIconHeight()
        {
            return 9;
        }
    }
}

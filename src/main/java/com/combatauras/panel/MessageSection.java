package com.combatauras.panel;

import com.combatauras.message.CustomMessage;
import com.combatauras.message.IconType;
import com.combatauras.model.MessageSource;
import com.combatauras.style.VisualStyles;
import java.awt.Color;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import javax.swing.ImageIcon;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import net.runelite.client.ui.components.ColorJButton;
import net.runelite.client.ui.components.colorpicker.RuneliteColorPicker;
import net.runelite.client.util.ColorUtil;

/** One custom message in the side panel. */
class MessageSection extends EditorSection
{
    private final CustomMessage message;
    private final MessagesPanel panel;
    private final JLabel iconPreview = new JLabel();
    private JPanel iconPreviewRow;

    MessageSection(CustomMessage message, MessagesPanel panel, VisualStyles styles)
    {
        super(panel, message.slot);
        this.message = message;
        this.panel = panel;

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
        row("Chat types", "Which chat channels can trigger this message. Ctrl/Shift-click to pick several.", multiSelect(MessageSource.values(), message.sources, v -> message.sources = v));
        row("Allow other plugins", "Let your other plugins (such as Watchdog) trigger this message, with or without phrases.",
            checkbox(message.fromPlugins, on -> message.fromPlugins = on));
        row("Slot number", "The number another plugin sends to trigger this message.", new JLabel(String.valueOf(message.slot)));
        row("Color", "Color of this message's screen glow.", color());
        row("Screen glow", "Show the screen-edge glow.", checkbox(message.glow, on -> message.glow = on));
        row("Heartbeat pulse", "Low-HP-style heartbeat on this screen glow, in percent. 0 keeps it steady.",
            spinner(message.pulse, 0, 100, v -> message.pulse = v));
        row("Duration", "Seconds it stays up after it last triggered.",
            spinner(message.durationSeconds, 1, CustomMessage.MAX_DURATION_SECONDS, v -> message.durationSeconds = v));
        row("Visual style", "Which look this message uses: the shared settings, or a style from the Styles tab.",
            styleBox(styles, styles.find(message.styleId), COMBO_BOX_WIDTH, v -> message.styleId = v.id));

        row("Shower icon", "Shower an item or a game sprite down the screen (needs Allow icon showers).",
            comboBox(IconType.values(), message.iconType, COMBO_BOX_WIDTH, v ->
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

        button("Preview", "Show it now (while logged in)", () -> panel.preview(message));
        button("Export", "Copy this message to your clipboard, to share it", () -> panel.export(List.of(message)));
        button("Delete", null, () -> panel.delete(message));

        JCheckBox enabled = checkbox(message.enabled, on -> message.enabled = on);
        enabled.setToolTipText("Enable this message");
        finish(enabled);
    }

    @Override
    String title()
    {
        return message.name;
    }

    @Override
    boolean isOn()
    {
        return message.enabled;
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
}

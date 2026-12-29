package com.combatauras.panel;

import com.combatauras.message.CustomMessage;
import com.combatauras.message.CustomMessages;
import com.combatauras.style.VisualStyles;
import com.combatauras.tracker.ChatTriggers;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.ui.components.colorpicker.ColorPickerManager;

/** The side panel's Messages tab. Swing thread only. */
@Singleton
public class MessagesPanel extends EditorPanel<CustomMessage>
{
    private final CustomMessages messages;
    private final VisualStyles styles;
    private final ChatTriggers chatTriggers;
    private final ClientThread clientThread;
    private final IconLoader icons;
    private final ColorPickerManager colorPickers;

    @Inject
    public MessagesPanel(CustomMessages messages, VisualStyles styles, ChatTriggers chatTriggers, ClientThread clientThread,
        IconLoader icons, ColorPickerManager colorPickers)
    {
        super("Custom Messages", "Add new message", "Glow the screen when a chat<br>message matches your words.");
        this.messages = messages;
        this.styles = styles;
        this.chatTriggers = chatTriggers;
        this.clientThread = clientThread;
        this.icons = icons;
        this.colorPickers = colorPickers;
    }

    @Override
    List<CustomMessage> entries()
    {
        return messages.all();
    }

    @Override
    EditorSection section(CustomMessage message)
    {
        return new MessageSection(message, this, styles);
    }

    @Override
    int create()
    {
        return messages.add().slot;
    }

    @Override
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
        if (confirmDelete(m.name, ""))
        {
            setOpen(m.slot, false);
            messages.remove(m);
            rebuild();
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

package com.combatauras.panel;

import com.combatauras.message.CustomMessages;
import com.combatauras.overlay.StatusOverlay;
import com.combatauras.style.VisualStyle;
import com.combatauras.style.VisualStyles;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Provider;
import javax.inject.Singleton;
import net.runelite.client.callback.ClientThread;

/** The side panel's Styles tab: every visual style, then which one each warning uses. Swing thread only. */
@Singleton
public class StylesPanel extends EditorPanel<VisualStyle>
{
    private final VisualStyles styles;
    private final CustomMessages messages;
    private final ClientThread clientThread;
    private final Provider<StatusOverlay> overlay;

    @Inject
    public StylesPanel(VisualStyles styles, CustomMessages messages, ClientThread clientThread, Provider<StatusOverlay> overlay,
        ShareDialogs share)
    {
        super(share, "Visual Styles", "Add new style", "Give a warning its own glow<br>and icon shower.");
        this.styles = styles;
        this.messages = messages;
        this.clientThread = clientThread;
        this.overlay = overlay;
        setOpen(StyleUsesSection.ID, true);
    }

    @Override
    List<VisualStyle> entries()
    {
        return styles.all();
    }

    @Override
    EditorSection section(VisualStyle style)
    {
        return new StyleSection(style, this);
    }

    @Override
    void addFooter()
    {
        add(new StyleUsesSection(this, styles));
    }

    @Override
    int create()
    {
        return styles.add().id;
    }

    @Override
    void save()
    {
        styles.save();
        repaint(); // the lists of styles below show a new name
    }

    @Override
    String nameOf(VisualStyle style)
    {
        return style.name;
    }

    @Override
    void export(List<VisualStyle> chosen)
    {
        share.exportStyles(this, chosen);
    }

    void preview(VisualStyle style)
    {
        clientThread.invokeLater(() -> overlay.get().previewStyle(style.id, System.nanoTime()));
    }

    void delete(VisualStyle style)
    {
        if (confirmDelete(style.name, "\nWhatever uses it goes back to the shared look."))
        {
            setOpen(style.id, false);
            styles.remove(style);
            if (messages.clearStyle(style.id))
            {
                messages.save();
            }
            rebuild();
        }
    }
}

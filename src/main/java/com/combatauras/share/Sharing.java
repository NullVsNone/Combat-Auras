package com.combatauras.share;

import com.combatauras.message.CustomMessage;
import com.combatauras.message.CustomMessages;
import com.combatauras.settings.DisplayName;
import com.combatauras.style.VisualStyle;
import com.combatauras.style.VisualStyles;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import javax.inject.Inject;
import javax.inject.Singleton;

/**
 * Turns custom messages and visual styles into text that players can send each other, and back. Importing only ever
 * adds: nothing already there is changed or replaced. The text comes from strangers, so {@link #read} treats it as
 * untrusted. Swing thread only.
 */
@Singleton
public class Sharing
{
    static final int MAX_LENGTH = 200_000;
    static final int MAX_NAME_LENGTH = 60;
    private static final String IMPORTED = " (imported)";
    private static final int FORMAT = 1;

    /** The shared text, as JSON. Entries have their saved format, so the same rule holds: never rename a field. */
    private static final class Shared
    {
        /** Marks the text as ours. */
        int combatAuras;
        List<CustomMessage> messages = new ArrayList<>();
        /** Those shared, and those the messages use. */
        List<VisualStyle> styles = new ArrayList<>();
    }

    /** What an import would add. */
    public static final class Import
    {
        public final List<CustomMessage> messages = new ArrayList<>();
        /** Leaves out styles the player already has. */
        public final List<VisualStyle> styles = new ArrayList<>();
        /** Style ID in the text to the style it stands for: one from {@link #styles}, or the player's own copy. */
        private final Map<Integer, VisualStyle> byOldId = new HashMap<>();

        public boolean isEmpty()
        {
            return messages.isEmpty() && styles.isEmpty();
        }
    }

    private final CustomMessages messages;
    private final VisualStyles styles;
    private final Gson gson;

    @Inject
    public Sharing(CustomMessages messages, VisualStyles styles, Gson gson)
    {
        this.messages = messages;
        this.styles = styles;
        this.gson = gson;
    }

    /** With the styles they use, so they look the same for whoever imports them. */
    public String exportMessages(List<CustomMessage> chosen)
    {
        return write(chosen, styles.all().stream()
            .filter(s -> chosen.stream().anyMatch(m -> m.styleId == s.id))
            .collect(Collectors.toList()));
    }

    public String exportStyles(List<VisualStyle> chosen)
    {
        return write(Collections.emptyList(), chosen);
    }

    private String write(List<CustomMessage> messages, List<VisualStyle> styles)
    {
        Shared shared = new Shared();
        shared.combatAuras = FORMAT;
        shared.messages.addAll(messages);
        shared.styles.addAll(styles);
        return gson.toJson(shared);
    }

    /** @return what the text would add, or null when it is not a Combat Auras export */
    public Import read(String text)
    {
        if (text == null || text.length() > MAX_LENGTH || !text.trim().startsWith("{"))
        {
            return null;
        }
        Shared shared;
        try
        {
            shared = gson.fromJson(text, Shared.class);
        }
        catch (JsonParseException e)
        {
            return null;
        }
        if (shared == null || shared.combatAuras < 1)
        {
            return null;
        }
        Import out = new Import();
        if (shared.styles != null)
        {
            for (VisualStyle s : shared.styles)
            {
                if (s != null)
                {
                    s.name = shorten(s.name);
                    s.sanitize();
                    readStyle(s, out);
                }
            }
        }
        if (shared.messages != null)
        {
            for (CustomMessage m : shared.messages)
            {
                if (m != null)
                {
                    m.name = shorten(m.name);
                    out.messages.add(m.sanitize());
                }
            }
        }
        return out;
    }

    private void readStyle(VisualStyle s, Import out)
    {
        List<VisualStyle> existing = new ArrayList<>(styles.all());
        existing.add(styles.defaultStyle());
        for (VisualStyle own : existing)
        {
            if ((own.name.equals(s.name) || own.name.equals(s.name + IMPORTED)) && look(own).equals(look(s)))
            {
                out.byOldId.put(s.id, own);
                return;
            }
        }
        out.byOldId.put(s.id, s);
        if (existing.stream().anyMatch(own -> own.name.equals(s.name)))
        {
            s.name += IMPORTED; // everyone starts with a Style 1, so tell theirs from yours
        }
        out.styles.add(s);
    }

    /** Everything about a style but what it is called. */
    private JsonObject look(VisualStyle s)
    {
        JsonObject json = gson.toJsonTree(s).getAsJsonObject();
        json.remove("id");
        json.remove("name");
        return json;
    }

    private static String shorten(String name)
    {
        String clean = DisplayName.clean(name, "");
        return clean.length() > MAX_NAME_LENGTH ? clean.substring(0, MAX_NAME_LENGTH) : clean;
    }

    /** Messages get new slot numbers, so other plugins' alerts keep pointing at the player's own ones. */
    public void add(Import items)
    {
        if (!items.styles.isEmpty())
        {
            styles.addAll(items.styles);
        }
        if (!items.messages.isEmpty())
        {
            for (CustomMessage m : items.messages)
            {
                m.styleId = items.byOldId.getOrDefault(m.styleId, styles.defaultStyle()).id;
            }
            messages.addAll(items.messages);
        }
    }
}

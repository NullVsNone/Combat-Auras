package com.combatauras.message;

import com.combatauras.model.MessageSource;
import com.combatauras.settings.ConfigStore;
import com.combatauras.settings.Settings;
import com.combatauras.style.VisualStyles;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.client.config.ConfigManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The player's custom messages: edited by the side panel on the Swing thread, saved as JSON under one config key (so
 * they follow the RuneLite profile), and read by the client thread through {@link #triggers()}. Everything else here is
 * for the Swing thread only.
 */
@Singleton
public class CustomMessages
{
    public static final String KEY = "customMessages";
    private static final Logger log = LoggerFactory.getLogger(CustomMessages.class);
    private static final int[] OLD_COLORS = {0xC800FF0A, 0xC8A855F7, 0xC8FACC15};

    private final ConfigStore storage;
    private final Settings settings;
    private final Gson gson;

    private String savedJson;
    private List<CustomMessage> messages = new ArrayList<>();
    private volatile List<MessageTrigger> triggers = Collections.emptyList();

    @Inject
    public CustomMessages(ConfigManager configManager, Settings settings, Gson gson)
    {
        this(ConfigStore.of(configManager), settings, gson);
    }

    public CustomMessages(ConfigStore storage, Settings settings, Gson gson)
    {
        this.storage = storage;
        this.settings = settings;
        this.gson = gson;
    }

    /** Every message, for the panel to edit in place and then {@link #save}. */
    public List<CustomMessage> all()
    {
        return messages;
    }

    /** What to listen for and show; empty while custom messages are switched off. Any thread. */
    public List<MessageTrigger> triggers()
    {
        return settings.get().customMessages ? triggers : Collections.emptyList();
    }

    public CustomMessage add()
    {
        CustomMessage m = new CustomMessage();
        m.slot = nextSlot(messages);
        messages.add(m.sanitize());
        save();
        return m;
    }

    /** Adds messages made elsewhere, each under a new slot number. */
    public void addAll(List<CustomMessage> added)
    {
        for (CustomMessage m : added)
        {
            m.slot = nextSlot(messages);
            messages.add(m);
        }
        save();
    }

    public void remove(CustomMessage m)
    {
        messages.remove(m);
        save();
    }

    /** Puts messages that use a deleted style back on the shared look. @return whether any did */
    public boolean clearStyle(int styleId)
    {
        boolean any = false;
        for (CustomMessage m : messages)
        {
            if (m.styleId == styleId)
            {
                m.styleId = 0;
                any = true;
            }
        }
        return any;
    }

    public void save()
    {
        messages.forEach(CustomMessage::sanitize);
        savedJson = gson.toJson(messages);
        compile();
        storage.set(KEY, savedJson);
    }

    /**
     * Picks up the saved list after startup, a profile switch or an edit made elsewhere.
     *
     * @return whether it differs from what the panel already shows
     */
    public boolean load()
    {
        String json = storage.get(KEY, String.class);
        if (json == null)
        {
            messages = migrateSections();
            if (!messages.isEmpty())
            {
                boolean anyOn = messages.stream().anyMatch(m -> m.enabled);
                save();
                if (anyOn)
                {
                    storage.set("customMessagesPanel", true);
                }
            }
            else
            {
                savedJson = null;
                compile();
            }
            return true;
        }
        if (json.equals(savedJson))
        {
            return false;
        }
        messages = parse(json);
        savedJson = json;
        compile();
        return true;
    }

    private void compile()
    {
        triggers = Collections.unmodifiableList(messages.stream().map(MessageTrigger::new).collect(Collectors.toList()));
    }

    private List<CustomMessage> parse(String json)
    {
        List<CustomMessage> out = new ArrayList<>();
        try
        {
            CustomMessage[] saved = gson.fromJson(json, CustomMessage[].class);
            for (CustomMessage m : saved == null ? new CustomMessage[0] : saved)
            {
                if (m == null)
                {
                    continue;
                }
                int slot = m.slot;
                if (slot < 1 || out.stream().anyMatch(o -> o.slot == slot))
                {
                    m.slot = nextSlot(out);
                }
                out.add(m.sanitize());
            }
        }
        catch (JsonParseException e)
        {
            log.warn("Could not read the saved custom messages", e);
        }
        return out;
    }

    /** One past the highest, so a deleted message's number is not handed to a different one behind another plugin's back. */
    private static int nextSlot(List<CustomMessage> list)
    {
        return list.stream().mapToInt(m -> m.slot).max().orElse(0) + 1;
    }

    /** The Message 1-3 config sections this list replaced: carries over each one that was on or had phrases. */
    private List<CustomMessage> migrateSections()
    {
        List<CustomMessage> out = new ArrayList<>();
        for (int n = 1; n <= OLD_COLORS.length; n++)
        {
            String key = "message" + n;
            boolean enabled = storage.get(key + "Enabled", boolean.class, false);
            String phrases = storage.get(key + "Text", String.class, "");
            if (!enabled && phrases.trim().isEmpty())
            {
                continue;
            }
            CustomMessage m = new CustomMessage();
            m.slot = n;
            m.enabled = enabled;
            m.phrases = phrases;
            if (n == 1)
            {
                m.sources = EnumSet.of(MessageSource.PUBLIC, MessageSource.FRIENDS_CHAT);
            }
            MessageSource[] sources = gson.fromJson(storage.get(key + "Sources", String.class, "null"), MessageSource[].class);
            if (sources != null)
            {
                m.sources = new HashSet<>(Arrays.asList(sources));
            }
            m.fromPlugins = storage.get(key + "FromPlugins", boolean.class, true);
            m.color = storage.get(key + "Color", Color.class, new Color(OLD_COLORS[n - 1], true)).getRGB();
            m.glow = storage.get(key + "Glow", boolean.class, true);
            m.pulse = storage.get(key + "Pulse", int.class, 0);
            m.durationSeconds = storage.get(key + "DurationSeconds", int.class, 5);
            m.styleId = VisualStyles.oldStyleId(storage.get(key + "VisualStyle", String.class));
            out.add(m.sanitize());
        }
        return out;
    }
}

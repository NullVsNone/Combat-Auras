package com.combatauras.message;

import com.combatauras.model.MessageSource;
import com.combatauras.model.VisualStyle;
import com.combatauras.settings.Settings;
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
    static final String GROUP = "combatauras";
    private static final Logger log = LoggerFactory.getLogger(CustomMessages.class);
    private static final int[] OLD_COLORS = {0xC800FF0A, 0xC8A855F7, 0xC8FACC15};

    /** The part of RuneLite's config this uses, within the plugin's own group. */
    public interface Storage
    {
        /** The saved value, or null when there is none. */
        <T> T get(String key, Class<T> type);

        <T> void set(String key, T value);
    }

    private final Storage storage;
    private final Settings settings;
    private final Gson gson;

    private String savedJson;
    private List<CustomMessage> messages = new ArrayList<>();
    private volatile List<MessageTrigger> triggers = Collections.emptyList();

    @Inject
    public CustomMessages(ConfigManager configManager, Settings settings, Gson gson)
    {
        this(new Storage()
        {
            @Override
            public <T> T get(String key, Class<T> type)
            {
                return configManager.getConfiguration(GROUP, key, type);
            }

            @Override
            public <T> void set(String key, T value)
            {
                configManager.setConfiguration(GROUP, key, value);
            }
        }, settings, gson);
    }

    public CustomMessages(Storage storage, Settings settings, Gson gson)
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

    public void remove(CustomMessage m)
    {
        messages.remove(m);
        save();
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
            boolean enabled = old(key + "Enabled", boolean.class, false);
            String phrases = old(key + "Text", String.class, "");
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
            MessageSource[] sources = gson.fromJson(old(key + "Sources", String.class, "null"), MessageSource[].class);
            if (sources != null)
            {
                m.sources = new HashSet<>(Arrays.asList(sources));
            }
            m.fromPlugins = old(key + "FromPlugins", boolean.class, true);
            m.color = old(key + "Color", Color.class, new Color(OLD_COLORS[n - 1], true)).getRGB();
            m.glow = old(key + "Glow", boolean.class, true);
            m.pulse = old(key + "Pulse", int.class, 0);
            m.durationSeconds = old(key + "DurationSeconds", int.class, 5);
            m.style = old(key + "VisualStyle", VisualStyle.class, VisualStyle.GLOBAL);
            out.add(m.sanitize());
        }
        return out;
    }

    private <T> T old(String key, Class<T> type, T fallback)
    {
        T value = storage.get(key, type);
        return value == null ? fallback : value;
    }
}

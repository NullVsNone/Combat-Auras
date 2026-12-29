package com.combatauras.tracker;

import com.combatauras.message.MessageTrigger;
import com.combatauras.model.MessageSource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import javax.inject.Singleton;
import net.runelite.api.ChatMessageType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Which custom messages are showing: a chat line matching one of a message's phrases lights it for its duration.
 * Phrases are comma-separated, case-insensitive, match anywhere in the line, and {@code *} matches any text (like
 * RuneLite's Chat Notifications). Client thread only, except {@link #requestedSlot}.
 *
 * <p>Other plugins can light the same messages with a RuneLite {@code PluginMessage}; the format is a public API,
 * documented in docs/PLUGIN-MESSAGES.md, so keep it backwards compatible.
 */
@Singleton
public class ChatTriggers
{
    static final String PLUGIN_NAMESPACE = "combatauras";
    static final String PLUGIN_NOTIFY = "notify";
    static final String PLUGIN_SLOT = "slot";
    private static final Logger log = LoggerFactory.getLogger(ChatTriggers.class);
    private static final Pattern[] NONE = new Pattern[0];

    /** When each message (by slot number) last triggered. */
    private final Map<Integer, Long> lastMatchNanos = new HashMap<>();
    private int previewSlot;

    public void reset()
    {
        lastMatchNanos.clear();
        previewSlot = 0;
    }

    /** @param message chat text with tags and macros already removed ({@link ChatText#clean}) */
    public void onChatMessage(ChatMessageType type, String message, List<MessageTrigger> triggers, long nowNanos)
    {
        MessageSource source = MessageSource.of(type);
        if (source == null || message == null || message.isEmpty())
        {
            return;
        }
        for (MessageTrigger t : triggers)
        {
            if (t.enabled && t.matches(source, message))
            {
                lastMatchNanos.put(t.slot, nowNanos);
            }
        }
    }

    /**
     * The message number another plugin asks for, or -1 if it is not for us or not valid. Touches no state: plugin
     * messages arrive on whichever thread the sender posted from.
     */
    public static int requestedSlot(String namespace, String name, Map<String, Object> data)
    {
        if (!PLUGIN_NAMESPACE.equals(namespace) || !PLUGIN_NOTIFY.equals(name))
        {
            return -1;
        }
        Object slot = data == null ? null : data.get(PLUGIN_SLOT);
        // Any number type: a sender that builds its data from JSON (Watchdog) has 1.0 rather than 1
        double number = slot instanceof Number ? ((Number) slot).doubleValue() : 0;
        if (number >= 1 && number <= Integer.MAX_VALUE && number == Math.rint(number))
        {
            return (int) number;
        }
        log.debug("Ignored plugin message: \"{}\" must be a whole number of at least 1, got {}", PLUGIN_SLOT, slot);
        return -1;
    }

    /** Lights a message for another plugin, if it exists, is on and allows it. */
    public void onPluginRequest(int slot, List<MessageTrigger> triggers, long nowNanos)
    {
        for (MessageTrigger t : triggers)
        {
            if (t.slot == slot && t.enabled && t.fromPlugins)
            {
                lastMatchNanos.put(slot, nowNanos);
            }
        }
    }

    /** The side panel's Preview button: shows a message for its duration, even one that is switched off. */
    public void preview(int slot, long nowNanos)
    {
        previewSlot = slot;
        lastMatchNanos.put(slot, nowNanos);
    }

    public boolean isPreviewing(MessageTrigger t)
    {
        return t.slot == previewSlot && lastMatchNanos.containsKey(t.slot);
    }

    /** Whether a message is up: within its duration since it last triggered. */
    public boolean isShowing(MessageTrigger t, long nowNanos)
    {
        Long since = lastMatchNanos.get(t.slot);
        if (since == null)
        {
            return false;
        }
        if (nowNanos - since >= t.durationNanos || (!t.enabled && t.slot != previewSlot))
        {
            lastMatchNanos.remove(t.slot);
            if (t.slot == previewSlot)
            {
                previewSlot = 0;
            }
            return false;
        }
        return true;
    }

    public static boolean matches(Pattern[] patterns, String message)
    {
        for (Pattern p : patterns)
        {
            if (p.matcher(message).find())
            {
                return true;
            }
        }
        return false;
    }

    /** Parses a comma-separated phrase list; blank entries are skipped. */
    public static Pattern[] compile(String phrases)
    {
        if (phrases == null || phrases.trim().isEmpty())
        {
            return NONE;
        }
        List<Pattern> out = new ArrayList<>();
        for (String raw : phrases.split(","))
        {
            String phrase = raw.trim();
            if (phrase.isEmpty() || phrase.replace("*", "").trim().isEmpty())
            {
                continue; // "*" alone would match every line
            }
            StringBuilder regex = new StringBuilder();
            String[] parts = phrase.split("\\*", -1);
            for (int i = 0; i < parts.length; i++)
            {
                // Each part settles for its first match: enough to tell whether the line matches, and without going
                // back over it for every *, which could freeze the game on a phrase with many of them
                String part = Pattern.quote(parts[i]);
                regex.append(i == 0 ? part : "(?>.*?" + part + ")");
            }
            out.add(Pattern.compile(regex.toString(), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
        }
        return out.toArray(NONE);
    }

    /** Test hook. */
    public static boolean matchesForTest(String phrases, String message)
    {
        return matches(compile(phrases), message);
    }
}

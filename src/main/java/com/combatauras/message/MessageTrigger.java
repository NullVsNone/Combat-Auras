package com.combatauras.message;

import com.combatauras.model.MessageSource;
import com.combatauras.tracker.ChatTriggers;
import java.util.regex.Pattern;

/** A {@link CustomMessage} prepared for the client thread: immutable, with its phrases compiled. */
public final class MessageTrigger
{
    public final int slot;
    public final boolean enabled;
    public final boolean fromPlugins;
    public final int color;
    public final boolean glow;
    /** Heartbeat strength 0..1. */
    public final float pulse;
    /** VisualStyle ordinal. */
    public final int style;
    public final long durationNanos;
    /** 0 for none; at most one of the two is set. */
    public final int spriteId;
    public final int itemId;
    private final Pattern[] patterns;
    private final int sourceMask;

    public MessageTrigger(CustomMessage m)
    {
        slot = m.slot;
        enabled = m.enabled;
        fromPlugins = m.fromPlugins;
        color = m.color;
        glow = m.glow;
        pulse = m.pulse / 100f;
        style = m.style.ordinal();
        durationNanos = m.durationSeconds * 1_000_000_000L;
        spriteId = m.iconType == IconType.SPRITE ? m.iconId : 0;
        itemId = m.iconType == IconType.ITEM ? m.iconId : 0;
        patterns = ChatTriggers.compile(m.phrases);
        int mask = 0;
        for (MessageSource source : m.sources)
        {
            mask |= source.bit();
        }
        sourceMask = mask;
    }

    public boolean matches(MessageSource source, String message)
    {
        return (sourceMask & source.bit()) != 0 && ChatTriggers.matches(patterns, message);
    }
}

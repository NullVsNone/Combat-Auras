package com.combatauras.message;

import com.combatauras.model.MessageSource;
import com.combatauras.settings.DisplayName;
import com.combatauras.style.VisualStyles;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * One custom message as the side panel edits it. Saved as JSON in the plugin's config, so field names are part of the
 * saved format: add new ones with a default, and never rename or repurpose one.
 */
public final class CustomMessage
{
    public static final int MAX_DURATION_SECONDS = 600;
    static final int DEFAULT_COLOR = 0xC800FF0A;

    /** Number other plugins use to trigger it; fixed for the message's lifetime. */
    public int slot;
    public String name = "";
    public boolean enabled = true;
    /** Comma-separated; see {@link com.combatauras.tracker.ChatTriggers#compile}. */
    public String phrases = "";
    public Set<MessageSource> sources = EnumSet.of(MessageSource.GAME);
    public boolean fromPlugins = true;
    /** ARGB. */
    public int color = DEFAULT_COLOR;
    public boolean glow = true;
    /** Heartbeat strength in percent; 0 is steady. */
    public int pulse;
    /** The visual style it uses; 0 for the default one. */
    public int styleId;
    /** What an earlier version saved instead of {@link #styleId}. */
    private String style;
    public int durationSeconds = 5;
    public IconType iconType = IconType.NONE;
    public int iconId;

    /** Replaces anything missing or out of range (hand-edited or newer JSON) with a usable value. */
    public CustomMessage sanitize()
    {
        EnumSet<MessageSource> known = EnumSet.noneOf(MessageSource.class);
        if (sources != null)
        {
            sources.stream().filter(Objects::nonNull).forEach(known::add);
        }
        sources = known;
        name = DisplayName.clean(name, "Message " + slot);
        phrases = phrases == null ? "" : phrases;
        pulse = Math.max(0, Math.min(100, pulse));
        durationSeconds = Math.max(1, Math.min(MAX_DURATION_SECONDS, durationSeconds));
        if (style != null)
        {
            styleId = VisualStyles.oldStyleId(style);
            style = null;
        }
        iconType = iconType == null ? IconType.NONE : iconType;
        iconId = Math.max(0, iconId);
        return this;
    }
}

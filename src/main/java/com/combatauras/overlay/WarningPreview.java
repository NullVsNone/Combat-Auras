package com.combatauras.overlay;

import com.combatauras.style.StyleUse;
import javax.inject.Singleton;

/** The side panel's Preview button on a warning: shows it for a few seconds, even one that is off. Client thread only. */
@Singleton
public class WarningPreview
{
    static final long PREVIEW_NANOS = 5_000_000_000L;

    private StyleUse shown;
    private long until;

    public void show(StyleUse use, long nowNanos)
    {
        shown = use;
        until = nowNanos + PREVIEW_NANOS;
    }

    public void reset()
    {
        shown = null;
    }

    /** What is being previewed, or null. */
    public StyleUse current(long nowNanos)
    {
        if (shown != null && nowNanos - until >= 0)
        {
            shown = null;
        }
        return shown;
    }
}

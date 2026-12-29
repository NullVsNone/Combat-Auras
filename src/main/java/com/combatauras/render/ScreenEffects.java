package com.combatauras.render;

import java.util.ArrayList;
import java.util.List;

/**
 * Everything currently on screen (glows and showering icons), one entry per warning, spell, reminder item or custom
 * message. Each frame the overlay calls {@link #begin}, {@link #show} for whatever is live, then {@link #end}.
 * An entry eases in over one game tick when it first shows, and eases out over the same time once it is no longer
 * shown, keeping its last look while it does. One that comes back part way through turns around from where it is.
 * <p>
 * Entries are pooled, so steady frames allocate nothing. Client thread only.
 */
public final class ScreenEffects
{
    /** How long an effect takes to fade in, and to fade away: one game tick. */
    public static final long FADE_NANOS = Motion.FADE_IN_NANOS;

    /** Never a real effect's key. */
    static final long NO_KEY = -1L;

    public static final class Effect
    {
        private long key;
        private boolean shown;
        /** 0..1, linear in time; {@link #fade} eases it. */
        private float level;
        float strength;
        int argb;
        float pulse;
        boolean breathing;
        int style;
        boolean glow;
        int spriteId;
        int itemId;

        /** 0..1 opacity from fading in or out. */
        public float fade()
        {
            return level * level * (3f - 2f * level);
        }

        long key()
        {
            return key;
        }

        /** No longer live, and fading away. */
        public boolean isLeaving()
        {
            return !shown;
        }

        boolean hasIcon()
        {
            return spriteId > 0 || itemId > 0;
        }

        /** Glow strength 0..1, and how it moves: a heartbeat (0..1), else a gentle breath, else steady. */
        public Effect glow(boolean on, float strength, float pulse, boolean breathing)
        {
            this.glow = on;
            this.strength = strength;
            this.pulse = pulse;
            this.breathing = breathing;
            return this;
        }

        /** Icon for the shower: a sprite, else an item; 0 or less for none. */
        public Effect icon(int spriteId, int itemId)
        {
            this.spriteId = spriteId;
            this.itemId = itemId;
            return this;
        }

        /** Skips the fade-in (hit flashes). */
        public Effect instant()
        {
            this.level = 1f;
            return this;
        }
    }

    private final List<Effect> active = new ArrayList<>();
    private final List<Effect> pool = new ArrayList<>();
    private long lastFrameNanos;
    private float step;

    public void begin(long nowNanos)
    {
        step = lastFrameNanos == 0L ? 0f : Math.max(0L, nowNanos - lastFrameNanos) / (float) FADE_NANOS;
        lastFrameNanos = nowNanos;
        for (int i = 0; i < active.size(); i++)
        {
            active.get(i).shown = false;
        }
    }

    /**
     * Marks an effect live this frame, creating it if it is new.
     *
     * @param key   unique per source, stable while it shows
     * @param style index of its look (SettingsSnapshot.profile)
     */
    public Effect show(long key, int argb, int style)
    {
        Effect e = find(key);
        if (e == null)
        {
            e = pool.isEmpty() ? new Effect() : pool.remove(pool.size() - 1);
            e.key = key;
            e.level = -step; // stays at 0 for its first frame
            active.add(e);
        }
        e.shown = true;
        e.argb = argb;
        e.style = style;
        e.glow = false;
        e.spriteId = 0;
        e.itemId = 0;
        return e;
    }

    /** Moves every fade along and drops what has finished fading away. */
    public void end()
    {
        int kept = 0;
        for (int i = 0; i < active.size(); i++)
        {
            Effect e = active.get(i);
            e.level = Math.max(0f, Math.min(1f, e.level + (e.shown ? step : -step)));
            if (e.shown || e.level > 0f)
            {
                active.set(kept++, e);
            }
            else
            {
                pool.add(e);
            }
        }
        while (active.size() > kept)
        {
            active.remove(active.size() - 1);
        }
    }

    public int size()
    {
        return active.size();
    }

    public Effect get(int i)
    {
        return active.get(i);
    }

    public Effect find(long key)
    {
        for (int i = 0; i < active.size(); i++)
        {
            if (active.get(i).key == key)
            {
                return active.get(i);
            }
        }
        return null;
    }

    /** Drops everything at once (logout, hop). */
    public void clear()
    {
        pool.addAll(active);
        active.clear();
        lastFrameNanos = 0L;
    }
}

package com.combatauras.style;

import com.combatauras.model.ShowerStartLocation;
import com.combatauras.settings.DisplayName;
import com.combatauras.settings.VisualProfile;

/**
 * One look for screen glows and icon showers, as the side panel edits it and as it is saved (JSON, so the field names
 * are a format: add new ones with a default, never rename one). Swing thread only; the client thread reads a
 * {@link StyleSet}.
 */
public class VisualStyle
{
    /** Stands for the settings page's own look (General Display and Icon Shower); never saved. */
    public static final VisualStyle SHARED = shared();

    /** What warnings and messages refer to it by; 1 or higher. */
    public int id;
    public String name;
    public boolean top = true;
    public boolean bottom = true;
    public boolean left = true;
    public boolean right = true;
    /** The rest are percentages. */
    public int intensity = 75;
    public int depth = 20;
    public int tint = 5;
    public int motion = 65;
    public ShowerStartLocation showerStart = ShowerStartLocation.BOTTOM;
    public int showerDistance = 33;
    public int showerSpeed = 100;
    public int showerOpacity = 66;

    private static VisualStyle shared()
    {
        VisualStyle s = new VisualStyle();
        s.name = "Shared";
        return s;
    }

    /** Replaces anything missing or out of range (hand-edited or newer JSON) with a usable value. */
    public VisualStyle sanitize()
    {
        name = DisplayName.clean(name, "Style " + id);
        intensity = clamp(intensity, 0, 100);
        depth = clamp(depth, 10, 100);
        tint = clamp(tint, 0, 100);
        motion = clamp(motion, 0, 100);
        showerStart = showerStart == null ? ShowerStartLocation.BOTTOM : showerStart;
        showerDistance = clamp(showerDistance, 10, 100);
        showerSpeed = clamp(showerSpeed, 20, 250);
        showerOpacity = clamp(showerOpacity, 10, 100);
        return this;
    }

    VisualProfile profile()
    {
        return new VisualProfile(top, bottom, left, right, intensity, depth, tint, motion, showerStart, showerDistance,
            showerSpeed, showerOpacity);
    }

    private static int clamp(int value, int min, int max)
    {
        return Math.max(min, Math.min(max, value));
    }

    @Override
    public String toString()
    {
        return name;
    }
}

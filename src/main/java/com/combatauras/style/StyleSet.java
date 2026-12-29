package com.combatauras.style;

import com.combatauras.settings.VisualProfile;
import java.util.List;
import java.util.Map;

/** Every visual style and what uses it, prepared for the client thread: immutable, and indexed by plain ints. */
public final class StyleSet
{
    /** Index of the look shared by everything without a style of its own. */
    public static final int SHARED = 0;
    public static final StyleSet EMPTY = new StyleSet(List.of(), Map.of());

    private final int[] ids;
    private final VisualProfile[] profiles;
    private final int[] useIndex = new int[StyleUse.values().length];

    StyleSet(List<VisualStyle> styles, Map<String, Integer> uses)
    {
        ids = new int[styles.size()];
        profiles = new VisualProfile[styles.size()];
        for (int i = 0; i < ids.length; i++)
        {
            ids[i] = styles.get(i).id;
            profiles[i] = styles.get(i).profile();
        }
        for (StyleUse use : StyleUse.values())
        {
            useIndex[use.ordinal()] = indexOf(uses.getOrDefault(use.name(), SHARED));
        }
    }

    public int size()
    {
        return ids.length;
    }

    /** @param index 1 to {@link #size}; {@link #SHARED} is not one of these */
    public VisualProfile profile(int index)
    {
        return profiles[index - 1];
    }

    /** Index of the style with this ID, or {@link #SHARED} when there is none (it was deleted). */
    public int indexOf(int id)
    {
        for (int i = 0; i < ids.length; i++)
        {
            if (ids[i] == id)
            {
                return i + 1;
            }
        }
        return SHARED;
    }

    public int indexOf(StyleUse use)
    {
        return useIndex[use.ordinal()];
    }
}

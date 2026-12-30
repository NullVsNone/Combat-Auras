package com.combatauras.style;

import com.combatauras.settings.VisualProfile;
import java.util.List;
import java.util.Map;

/** Every visual style and what uses it, prepared for the client thread: immutable, and indexed by plain ints. */
public final class StyleSet
{
    /** Index of the default style. */
    public static final int DEFAULT = 0;
    /** What a new player has, without the styles they start with. */
    public static final StyleSet EMPTY = new StyleSet(VisualStyle.standard(), List.of(), Map.of());

    private final int[] ids;
    private final VisualProfile[] profiles;
    private final int[] useIndex = new int[StyleUse.values().length];

    StyleSet(VisualStyle defaultStyle, List<VisualStyle> styles, Map<String, Integer> uses)
    {
        ids = new int[1 + styles.size()];
        profiles = new VisualProfile[ids.length];
        ids[DEFAULT] = VisualStyle.DEFAULT_ID;
        profiles[DEFAULT] = defaultStyle.profile();
        for (int i = 1; i < ids.length; i++)
        {
            ids[i] = styles.get(i - 1).id;
            profiles[i] = styles.get(i - 1).profile();
        }
        for (StyleUse use : StyleUse.values())
        {
            useIndex[use.ordinal()] = indexOf(uses.getOrDefault(use.name(), VisualStyle.DEFAULT_ID));
        }
    }

    /** With the default one. */
    public int size()
    {
        return ids.length;
    }

    public VisualProfile profile(int index)
    {
        return profiles[index];
    }

    /** Index of the style with this ID, or {@link #DEFAULT} when there is none (it was deleted). */
    public int indexOf(int id)
    {
        for (int i = 0; i < ids.length; i++)
        {
            if (ids[i] == id)
            {
                return i;
            }
        }
        return DEFAULT;
    }

    public int indexOf(StyleUse use)
    {
        return useIndex[use.ordinal()];
    }
}

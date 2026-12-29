package com.combatauras.style;

import com.combatauras.model.ShowerStartLocation;
import com.combatauras.settings.ConfigStore;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.client.config.ConfigManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The player's visual styles and which one each warning uses: edited by the side panel on the Swing thread, saved as
 * JSON under one config key (so they follow the RuneLite profile), and read everywhere else through {@link #compiled}.
 */
@Singleton
public class VisualStyles
{
    public static final String KEY = "visualStyles";
    private static final Logger log = LoggerFactory.getLogger(VisualStyles.class);

    /** The saved form. */
    private static final class Saved
    {
        List<VisualStyle> styles = new ArrayList<>();
        /** StyleUse name to style ID; anything not listed uses the shared look. */
        Map<String, Integer> uses = new TreeMap<>();
    }

    private final ConfigStore store;
    private final Gson gson;

    private String savedJson;
    private Saved current = new Saved();
    private volatile StyleSet compiled = StyleSet.EMPTY;

    @Inject
    public VisualStyles(ConfigManager configManager, Gson gson)
    {
        this(ConfigStore.of(configManager), gson);
    }

    public VisualStyles(ConfigStore store, Gson gson)
    {
        this.store = store;
        this.gson = gson;
    }

    /** Any thread. */
    public StyleSet compiled()
    {
        return compiled;
    }

    /** Every style, for the panel to edit in place and then {@link #save}. */
    public List<VisualStyle> all()
    {
        return current.styles;
    }

    /** The style with this ID, or {@link VisualStyle#SHARED} when there is none. */
    public VisualStyle find(int id)
    {
        return current.styles.stream().filter(s -> s.id == id).findFirst().orElse(VisualStyle.SHARED);
    }

    public VisualStyle styleOf(StyleUse use)
    {
        return find(current.uses.getOrDefault(use.name(), VisualStyle.SHARED.id));
    }

    /** Call {@link #save} after. */
    public void setStyle(StyleUse use, VisualStyle style)
    {
        if (style == VisualStyle.SHARED)
        {
            current.uses.remove(use.name());
        }
        else
        {
            current.uses.put(use.name(), style.id);
        }
    }

    public VisualStyle add()
    {
        VisualStyle s = new VisualStyle();
        s.id = nextId(current.styles);
        current.styles.add(s);
        save();
        return s;
    }

    /** Adds styles made elsewhere, each under a new ID. */
    public void addAll(List<VisualStyle> added)
    {
        for (VisualStyle s : added)
        {
            s.id = nextId(current.styles);
            current.styles.add(s);
        }
        save();
    }

    /** Whatever used it goes back to the shared look. */
    public void remove(VisualStyle style)
    {
        current.styles.remove(style);
        current.uses.values().removeIf(id -> id == style.id);
        save();
    }

    public void save()
    {
        current.styles.forEach(VisualStyle::sanitize);
        compile();
        savedJson = gson.toJson(current);
        store.set(KEY, savedJson);
    }

    /**
     * Picks up the saved styles after startup, a profile switch or an edit made elsewhere.
     *
     * @return whether they differ from the current ones
     */
    public boolean load()
    {
        String json = store.get(KEY, String.class);
        if (json == null)
        {
            current = starters();
            save();
            return true;
        }
        if (json.equals(savedJson))
        {
            return false;
        }
        current = parse(json);
        savedJson = json;
        compile();
        return true;
    }

    private void compile()
    {
        compiled = new StyleSet(current.styles, current.uses);
    }

    private Saved parse(String json)
    {
        Saved out = new Saved();
        try
        {
            Saved saved = gson.fromJson(json, Saved.class);
            if (saved == null)
            {
                return out;
            }
            if (saved.styles != null)
            {
                for (VisualStyle s : saved.styles)
                {
                    if (s != null)
                    {
                        if (s.id < 1 || out.styles.stream().anyMatch(o -> o.id == s.id))
                        {
                            s.id = nextId(out.styles);
                        }
                        out.styles.add(s.sanitize());
                    }
                }
            }
            if (saved.uses != null)
            {
                saved.uses.forEach((use, id) ->
                {
                    if (use != null && id != null)
                    {
                        out.uses.put(use, id);
                    }
                });
            }
        }
        catch (JsonParseException e)
        {
            log.warn("Could not read the saved visual styles", e);
        }
        return out;
    }

    private static int nextId(List<VisualStyle> list)
    {
        return list.stream().mapToInt(s -> s.id).max().orElse(0) + 1;
    }

    /**
     * What everyone starts with: Style 1-4 and their uses, with whatever was changed in the settings-page sections and
     * dropdowns that this list replaced.
     */
    private Saved starters()
    {
        Saved out = new Saved();
        // Full screen and urgent; subtle top and bottom; icons sweeping in from the right; a copy of the shared look
        out.styles.add(starter(1, true, 100, 100, 100, 33, ShowerStartLocation.BOTTOM, 33, 100, 20));
        out.styles.add(starter(2, false, 45, 15, 0, 40, ShowerStartLocation.BOTTOM, 25, 80, 50));
        out.styles.add(starter(3, true, 100, 33, 5, 100, ShowerStartLocation.RIGHT, 50, 100, 66));
        out.styles.add(starter(4, true, 75, 20, 5, 65, ShowerStartLocation.BOTTOM, 33, 100, 66));
        for (StyleUse use : StyleUse.values())
        {
            String old = store.get(use.oldKey(), String.class);
            int id = old == null ? use.starterStyle() : oldStyleId(old);
            if (id > 0)
            {
                out.uses.put(use.name(), id);
            }
        }
        return out;
    }

    private VisualStyle starter(int id, boolean sides, int intensity, int depth, int tint, int motion,
        ShowerStartLocation start, int distance, int speed, int opacity)
    {
        String key = "style" + id;
        VisualStyle s = new VisualStyle();
        s.id = id;
        s.top = store.get(key + "GlowTop", boolean.class, true);
        s.bottom = store.get(key + "GlowBottom", boolean.class, true);
        s.left = store.get(key + "GlowLeft", boolean.class, sides);
        s.right = store.get(key + "GlowRight", boolean.class, sides);
        s.intensity = store.get(key + "Intensity", int.class, intensity);
        s.depth = store.get(key + "EdgeDepth", int.class, depth);
        s.tint = store.get(key + "Tint", int.class, tint);
        s.motion = store.get(key + "Motion", int.class, motion);
        s.showerStart = store.get(key + "ShowerStart", ShowerStartLocation.class, start);
        s.showerDistance = store.get(key + "ShowerPercent", int.class, distance);
        s.showerSpeed = store.get(key + "ShowerSpeed", int.class, speed);
        s.showerOpacity = store.get(key + "ShowerOpacity", int.class, opacity);
        return s;
    }

    /** The settings page saved a style as GLOBAL or STYLE_1 to STYLE_4: its ID here, or 0 for the shared look. */
    public static int oldStyleId(String saved)
    {
        return saved != null && saved.matches("STYLE_[1-4]") ? saved.charAt(6) - '0' : 0;
    }
}

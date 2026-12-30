package com.combatauras;

import com.combatauras.settings.ConfigStore;
import com.google.gson.Gson;
import java.awt.Color;
import java.util.HashMap;
import java.util.Map;

/** Config values as RuneLite stores them: text, numbers for colors, names for enums, JSON for sets. */
final class FakeStorage implements ConfigStore
{
    final Map<String, String> data = new HashMap<>();

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public <T> T get(String key, Class<T> type)
    {
        String value = data.get(key);
        if (value == null || type == String.class)
        {
            return (T) value;
        }
        if (type == Color.class)
        {
            return (T) new Color(Integer.parseInt(value), true);
        }
        if (type.isEnum())
        {
            return (T) Enum.valueOf((Class) type, value);
        }
        return new Gson().fromJson(value, type);
    }

    @Override
    public <T> void set(String key, T value)
    {
        data.put(key, value instanceof Color ? String.valueOf(((Color) value).getRGB())
            : value instanceof Enum ? ((Enum<?>) value).name() : String.valueOf(value));
    }

    @Override
    public void unset(String key)
    {
        data.remove(key);
    }
}

package com.combatauras.settings;

import net.runelite.client.config.ConfigManager;

/** The plugin's own config group, for values that are not items on the settings page. */
public interface ConfigStore
{
    /** The saved value, or null when there is none. */
    <T> T get(String key, Class<T> type);

    <T> void set(String key, T value);

    void unset(String key);

    default <T> T get(String key, Class<T> type, T fallback)
    {
        T value = get(key, type);
        return value == null ? fallback : value;
    }

    static ConfigStore of(ConfigManager configManager)
    {
        return new ConfigStore()
        {
            @Override
            public <T> T get(String key, Class<T> type)
            {
                return configManager.getConfiguration("combatauras", key, type);
            }

            @Override
            public <T> void set(String key, T value)
            {
                configManager.setConfiguration("combatauras", key, value);
            }

            @Override
            public void unset(String key)
            {
                configManager.unsetConfiguration("combatauras", key);
            }
        };
    }
}

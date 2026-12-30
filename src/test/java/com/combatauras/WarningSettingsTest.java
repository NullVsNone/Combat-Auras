package com.combatauras;

import com.combatauras.config.CombatAurasConfig;
import com.combatauras.model.BorderStyle;
import com.combatauras.overlay.WarningPreview;
import com.combatauras.settings.OldSettings;
import com.combatauras.settings.WarningSettings;
import com.combatauras.settings.WarningSettings.Item;
import com.combatauras.style.StyleUse;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.runelite.client.config.ConfigItem;
import org.junit.Assert;
import org.junit.Test;

/** The settings that moved from the settings page to the side panel's Warnings tab, and the ones that went away. */
public class WarningSettingsTest
{
    private static final CombatAurasConfig DEFAULTS = new CombatAurasConfig() { };

    @Test
    public void everyItemSavesUnderTheKeyItReads() throws Exception
    {
        List<String> read = new ArrayList<>();
        CombatAurasConfig config = (CombatAurasConfig) Proxy.newProxyInstance(CombatAurasConfig.class.getClassLoader(),
            new Class<?>[]{CombatAurasConfig.class}, (proxy, method, args) ->
            {
                read.add(method.getAnnotation(ConfigItem.class).keyName());
                return method.invoke(DEFAULTS);
            });
        for (StyleUse use : StyleUse.values())
        {
            WarningSettings s = WarningSettings.of(use);
            Assert.assertNotNull(use + " has no settings", s);
            for (Item<?> item : items(s))
            {
                read.clear();
                item.get(config);
                Assert.assertEquals(use + ", " + item.label, List.of(item.key), read);
            }
        }
    }

    @Test
    public void everyHiddenSettingCanBeEditedInThePanel()
    {
        Set<String> hidden = new TreeSet<>();
        for (Method m : CombatAurasConfig.class.getDeclaredMethods())
        {
            ConfigItem item = m.getAnnotation(ConfigItem.class);
            if (item != null && item.hidden())
            {
                hidden.add(item.keyName());
            }
        }
        Set<String> inPanel = new TreeSet<>();
        for (StyleUse use : StyleUse.values())
        {
            WarningSettings s = WarningSettings.of(use);
            items(s).forEach(i -> Assert.assertTrue(i.key + " is in the panel twice", inPanel.add(i.key)));
        }
        Assert.assertEquals(hidden, inPanel);
    }

    @Test
    public void defaultsFitTheirRange()
    {
        for (StyleUse use : StyleUse.values())
        {
            for (Item<?> item : items(WarningSettings.of(use)))
            {
                if (!(item.get(DEFAULTS) instanceof Integer))
                {
                    continue;
                }
                int value = (Integer) item.get(DEFAULTS);
                Assert.assertTrue(item.key + " = " + value, value >= item.min && value <= item.max);
            }
        }
    }

    @Test
    public void removedSwitchesThatWereOffStayOff()
    {
        FakeStorage store = new FakeStorage();
        for (String key : List.of("spellShowerIcons", "specOrbGlow", "idleAutoHide"))
        {
            store.set(key, false);
        }
        store.set("spellScreenGlow", true);
        store.set("idleAutoHideSeconds", 5);
        OldSettings.carryOver(store);
        Assert.assertEquals("false", store.data.get("spellThrallShower"));
        Assert.assertEquals("false", store.data.get("spellChargeShower"));
        Assert.assertNull("was on", store.data.get("spellThrallGlow"));
        Assert.assertNull("never changed", store.data.get("spellThrallSpellbook"));
        Assert.assertEquals(BorderStyle.NONE.name(), store.get("specOrbStyle", BorderStyle.class).name());
        Assert.assertEquals("0", store.data.get("idleAutoHideSeconds"));
        Assert.assertFalse(store.data.containsKey("spellShowerIcons") || store.data.containsKey("specOrbGlow") || store.data.containsKey("idleAutoHide"));

        store.set("spellThrallShower", true);
        store.set("idleAutoHideSeconds", 8);
        OldSettings.carryOver(store);
        Assert.assertEquals("later choices are kept", "true", store.data.get("spellThrallShower"));
        Assert.assertEquals("8", store.data.get("idleAutoHideSeconds"));
    }

    @Test
    public void aPreviewEndsByItself()
    {
        WarningPreview preview = new WarningPreview();
        long sec = 1_000_000_000L;
        Assert.assertNull(preview.current(sec));
        preview.show(StyleUse.THRALL, sec);
        Assert.assertEquals(StyleUse.THRALL, preview.current(5 * sec));
        Assert.assertNull(preview.current(6 * sec));
    }

    private static List<Item<?>> items(WarningSettings s)
    {
        List<Item<?>> all = new ArrayList<>(List.of(s.enabled, s.color));
        all.addAll(s.when);
        all.addAll(s.toggles);
        all.addAll(s.strengths);
        if (s.notification != null)
        {
            all.add(s.notification);
        }
        return all;
    }
}

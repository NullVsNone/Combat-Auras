package com.combatauras;

import com.combatauras.config.CombatAurasConfig;
import com.combatauras.model.CombatSpell;
import com.combatauras.model.Preset;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import com.combatauras.tracker.CombatSpellTracker;
import com.combatauras.tracker.WarningNotifier;
import net.runelite.client.config.Notification;
import org.junit.Assert;
import org.junit.Test;

public class FeaturesTest
{
    private static final CombatAurasConfig DEFAULTS = new CombatAurasConfig() {};

    // ---------------------------------------------------------------- damage threshold

    @Test
    public void damageThresholdDefaultsToEveryHit()
    {
        Assert.assertEquals(0, DEFAULTS.damageMinAmount());
    }

    @Test
    public void shadowVeilRemindsWhilePickpocketingAndChargeNeedsAGodCape()
    {
        CombatSpellTracker spells = new CombatSpellTracker();
        com.combatauras.tracker.CombatStateTracker combat = new com.combatauras.tracker.CombatStateTracker();
        combat.onCombatActivity(1L, 120);
        Assert.assertFalse("in combat but not thieving", spells.contextAllows(CombatSpell.SHADOW_VEIL, combat, com.combatauras.settings.SettingsSnapshot.of(DEFAULTS)));
        combat.onMenuOptionClicked(net.runelite.api.MenuAction.NPC_THIRD_OPTION, "Pickpocket", "Knight of Ardougne", null, 1L, 120);
        Assert.assertTrue(spells.contextAllows(CombatSpell.SHADOW_VEIL, combat, com.combatauras.settings.SettingsSnapshot.of(DEFAULTS)));

        Assert.assertFalse("no god cape", spells.contextAllows(CombatSpell.CHARGE, combat, com.combatauras.settings.SettingsSnapshot.of(DEFAULTS)));
        spells.setGodCapeWorn(true);
        Assert.assertTrue(spells.contextAllows(CombatSpell.CHARGE, combat, com.combatauras.settings.SettingsSnapshot.of(DEFAULTS)));
        Assert.assertTrue(spells.contextAllows(CombatSpell.VENGEANCE, combat, com.combatauras.settings.SettingsSnapshot.of(DEFAULTS)));

        Assert.assertTrue(EquipmentState.isGodCape("Imbued saradomin cape"));
        Assert.assertTrue(EquipmentState.isGodCape("Zamorak max cape"));
        Assert.assertFalse(EquipmentState.isGodCape("Fire cape"));
        Assert.assertFalse(EquipmentState.isGodCape("Saradomin d'hide body"));
    }

    @Test
    public void spellWarnEarlyLeadMakesASpellDueBeforeItIsReady()
    {
        CombatSpellTracker spells = new CombatSpellTracker();
        spells.startCooldownTimer(CombatSpell.VENGEANCE, 10); // 6 s left
        com.combatauras.settings.SettingsSnapshot none = com.combatauras.settings.SettingsSnapshot.of(DEFAULTS);
        com.combatauras.settings.SettingsSnapshot early = com.combatauras.settings.SettingsSnapshot.of(
            new CombatAurasConfig()
            {
                @Override
                public int spellVengeanceLeadSeconds() { return 8; }
            });
        Assert.assertFalse("no lead: not due until ready", spells.isDue(CombatSpell.VENGEANCE, none));
        Assert.assertTrue("8 s lead: due already", spells.isDue(CombatSpell.VENGEANCE, early));
        Assert.assertFalse("other spells keep their own lead", spells.isDue(CombatSpell.DEATH_CHARGE, early) && !spells.getCooldown(CombatSpell.DEATH_CHARGE).isReady());
    }

    @Test
    public void everyDebugKeyIsResetOnStartup()
    {
        Set<String> declared = new HashSet<>();
        for (Method m : CombatAurasConfig.class.getDeclaredMethods())
        {
            net.runelite.client.config.ConfigItem item = m.getAnnotation(net.runelite.client.config.ConfigItem.class);
            if (item != null && item.keyName().startsWith("debug"))
            {
                declared.add(item.keyName());
            }
        }
        Assert.assertEquals(declared, new HashSet<>(Arrays.asList(CombatAurasConfig.DEBUG_KEYS)));
    }

    // ---------------------------------------------------------------- notifications

    @Test
    public void notifierFiresOnceOnRisingEdgeWithCooldown()
    {
        WarningNotifier notifier = new WarningNotifier();
        long t = 1_000_000_000L;
        Notification on = Notification.ON;

        Assert.assertFalse("inactive", notifier.update(WarningNotifier.Warning.LOW_HEALTH, false, on, null, t));
        Assert.assertTrue("rising edge fires", notifier.update(WarningNotifier.Warning.LOW_HEALTH, true, on, null, t));
        Assert.assertFalse("staying active does not repeat", notifier.update(WarningNotifier.Warning.LOW_HEALTH, true, on, null, t + 1_000_000_000L));

        notifier.update(WarningNotifier.Warning.LOW_HEALTH, false, on, null, t + 2_000_000_000L);
        Assert.assertFalse("flapping within cooldown is suppressed",
            notifier.update(WarningNotifier.Warning.LOW_HEALTH, true, on, null, t + 3_000_000_000L));
        notifier.update(WarningNotifier.Warning.LOW_HEALTH, false, on, null, t + 4_000_000_000L);
        Assert.assertTrue("fires again after cooldown",
            notifier.update(WarningNotifier.Warning.LOW_HEALTH, true, on, null, t + 20_000_000_000L));

        Assert.assertFalse("OFF never fires", notifier.update(WarningNotifier.Warning.DISEASE, true, Notification.OFF, null, t));
        Assert.assertTrue("independent per warning", notifier.update(WarningNotifier.Warning.POISON, true, on, null, t));

        notifier.reset();
        Assert.assertTrue(notifier.update(WarningNotifier.Warning.LOW_HEALTH, true, on, null, t + 21_000_000_000L));
    }

    @Test
    public void allNotificationsDefaultOff()
    {
        Assert.assertFalse(DEFAULTS.lowHealthNotification().isEnabled());
        Assert.assertFalse(DEFAULTS.lowPrayerNotification().isEnabled());
        Assert.assertFalse(DEFAULTS.unpottedNotification().isEnabled());
        Assert.assertFalse(DEFAULTS.specNotification().isEnabled());
        Assert.assertFalse(DEFAULTS.heartNotification().isEnabled());
        Assert.assertFalse(DEFAULTS.buffNotification().isEnabled());
        for (CombatSpell spell : CombatSpell.values())
        {
            Assert.assertFalse(com.combatauras.settings.SettingsSnapshot.of(DEFAULTS).spellNotification(spell.ordinal()).isEnabled());
        }
        Assert.assertFalse(DEFAULTS.poisonNotification().isEnabled());
        Assert.assertFalse(DEFAULTS.boostNotification().isEnabled());
        Assert.assertFalse(DEFAULTS.idleNotification().isEnabled());
    }
    // ---------------------------------------------------------------- presets & HP-scaled flash

    @Test
    public void presetsOnlyTouchRealSettingsWithMatchingTypes() throws Exception
    {
        Set<String> managed = new HashSet<>(Arrays.asList(Preset.MANAGED_KEYS));
        Assert.assertTrue(Preset.CUSTOM.settings().isEmpty());
        Assert.assertEquals(Preset.CUSTOM, DEFAULTS.preset());

        for (Preset preset : Preset.values())
        {
            for (Map.Entry<String, Object> e : preset.settings().entrySet())
            {
                Method m = CombatAurasConfig.class.getMethod(e.getKey());
                Assert.assertTrue(preset + " touches unmanaged key " + e.getKey(), managed.contains(e.getKey()));
                if (e.getValue() != null)
                {
                    Class<?> t = m.getReturnType();
                    Class<?> boxed = t == boolean.class ? Boolean.class : t == int.class ? Integer.class : t;
                    Assert.assertEquals(preset + "." + e.getKey(), boxed, e.getValue().getClass());
                }
            }
        }
        // STANDARD resets every managed key to its default
        Assert.assertEquals(managed, Preset.STANDARD.settings().keySet());
        for (Object v : Preset.STANDARD.settings().values())
        {
            Assert.assertNull(v);
        }
        Assert.assertEquals(Boolean.FALSE, Preset.MINIMAL.settings().get("allowIconShowers"));
        Assert.assertEquals(Boolean.TRUE, Preset.EVERYTHING.settings().get("specEnabled"));
    }

    @Test
    public void damageFlashScalesWithShareOfMaxHp()
    {
        Assert.assertEquals(0f, DamageFeedback.damageFlashStrength(0, 99, true), 0.001f);
        float lowLevel = DamageFeedback.damageFlashStrength(10, 40, true);
        float highLevel = DamageFeedback.damageFlashStrength(25, 99, true);
        Assert.assertEquals("same share of HP -> same flash", lowLevel, highLevel, 0.02f);
        Assert.assertEquals("40% of max HP is a full flash", 1f, DamageFeedback.damageFlashStrength(40, 99, true), 0.02f);
        Assert.assertTrue(DamageFeedback.damageFlashStrength(10, 40, true)
            > DamageFeedback.damageFlashStrength(10, 99, true));
        Assert.assertEquals("fixed scale unchanged when off", 0.5f, DamageFeedback.damageFlashStrength(10, 99, false), 0.001f);
        Assert.assertTrue(DEFAULTS.damageScaleWithHp());
    }
}

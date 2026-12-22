package com.combatauras;

import com.combatauras.config.CombatAurasConfig;
import com.combatauras.model.AnimationMode;
import com.combatauras.model.BoostPotion;
import com.combatauras.model.PotionEffect;
import com.combatauras.model.ReadyStyle;
import com.combatauras.overlay.InventoryCooldownOverlay;
import com.combatauras.render.CooldownRenderer;
import com.combatauras.tracker.BoostPotionTimers;
import com.combatauras.tracker.CombatStateTracker;
import com.combatauras.tracker.FoodCooldownTracker;
import com.combatauras.tracker.FreezeTracker;
import com.combatauras.tracker.HeartCooldownTracker;
import com.combatauras.tracker.IdleTracker;
import com.combatauras.tracker.ImpactTracker;
import com.combatauras.tracker.PotionItems;
import com.combatauras.tracker.PotionTimers;
import com.combatauras.tracker.RepotProtection;
import com.combatauras.tracker.UnpottedTracker;
import java.lang.reflect.Proxy;
import net.runelite.api.HitsplatID;
import net.runelite.api.MenuEntry;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import org.junit.Assert;
import org.junit.Test;

public class TrackersTest
{
    private static final CombatAurasConfig DEFAULTS = new CombatAurasConfig() {};
    private static final CombatAurasConfig UNPOTTED_ON = new CombatAurasConfig()
    {
        @Override
        public boolean unpottedEnabled() { return true; }
    };

    // ---------------------------------------------------------------- potion item matching

    @Test
    public void potionItemMatchingAllFamilies()
    {
        Assert.assertEquals(PotionEffect.SURGE, PotionItems.getEffect("Surge potion(4)"));
        Assert.assertEquals(PotionEffect.OVERLOAD, PotionItems.getEffect("Overload (+) (4)"));
        Assert.assertEquals(PotionEffect.OVERLOAD, PotionItems.getEffect("Overload (4)"));
        Assert.assertEquals(PotionEffect.BLIGHTED_OVERLOAD, PotionItems.getEffect("Blighted overload(4)"));
        Assert.assertEquals(PotionEffect.SMELLING_SALTS, PotionItems.getEffect("Smelling salts(2)"));
        Assert.assertEquals(PotionEffect.LIQUID_ADRENALINE, PotionItems.getEffect("Liquid adrenaline(2)"));
        Assert.assertEquals(PotionEffect.SILK_DRESSING, PotionItems.getEffect("Silk dressing(2)"));
        Assert.assertEquals(PotionEffect.BLESSED_CRYSTAL_SCARAB, PotionItems.getEffect("Blessed crystal scarab(2)"));
        Assert.assertEquals(PotionEffect.DIVINE_COMBAT, PotionItems.getEffect("Divine super combat potion(4)"));
        Assert.assertEquals(PotionEffect.DIVINE_BASTION, PotionItems.getEffect("Divine bastion potion(4)"));
        Assert.assertEquals(PotionEffect.SUPER_ANTIFIRE, PotionItems.getEffect("Extended super antifire(4)"));
        Assert.assertEquals(PotionEffect.ANTIFIRE, PotionItems.getEffect("Extended antifire(4)"));
        Assert.assertEquals(PotionEffect.ANTIVENOM, PotionItems.getEffect("Anti-venom+(4)"));
        Assert.assertEquals(PotionEffect.ANTIPOISON, PotionItems.getEffect("Antidote++(4)"));
        Assert.assertEquals(PotionEffect.PRAYER_REGENERATION, PotionItems.getEffect("Prayer regeneration potion(4)"));
        Assert.assertNull("Guthix rest has no timer and must not be treated as a ready buff", PotionItems.getEffect("Guthix rest(4)"));
        Assert.assertNull(PotionItems.getEffect("Shark"));
        Assert.assertNull(PotionItems.getEffect(null));

        Assert.assertEquals(BoostPotion.SUPER_COMBAT, PotionItems.getBoost("Super combat potion(4)"));
        Assert.assertEquals(BoostPotion.COMBAT, PotionItems.getBoost("Combat potion(4)"));
        Assert.assertEquals(BoostPotion.ATTACK, PotionItems.getBoost("Attack potion(4)"));
        Assert.assertEquals(BoostPotion.SUPER_ATTACK, PotionItems.getBoost("Super attack(4)"));
        Assert.assertEquals(BoostPotion.SUPER_RANGED, PotionItems.getBoost("Super ranging (4)"));
        Assert.assertEquals(BoostPotion.RANGED, PotionItems.getBoost("Ranging potion(4)"));
        Assert.assertEquals(BoostPotion.BASTION, PotionItems.getBoost("Bastion potion(4)"));
        Assert.assertEquals(BoostPotion.FORGOTTEN_BREW, PotionItems.getBoost("Forgotten brew(4)"));
        Assert.assertEquals(BoostPotion.ANCIENT_BREW, PotionItems.getBoost("Ancient brew(4)"));
        Assert.assertNull(PotionItems.getBoost("Divine super combat potion(4)"));

        // Memoised lookups return identical results
        Assert.assertEquals(BoostPotion.SUPER_COMBAT, PotionItems.getBoost("Super combat potion(4)"));

        Assert.assertTrue(com.combatauras.tracker.ConsumableCatalog.isPrayerRestore("Super restore(4)"));
        Assert.assertTrue(com.combatauras.tracker.ConsumableCatalog.isPrayerRestore("Prayer potion(4)"));
        Assert.assertFalse(com.combatauras.tracker.ConsumableCatalog.isPrayerRestore("Shark"));
    }

    @Test
    public void boostFormulasMatchGame()
    {
        Assert.assertEquals(3 + 9, BoostPotion.ATTACK.getMaxBoost(Skill.ATTACK, 99));
        Assert.assertEquals(5 + 14, BoostPotion.SUPER_ATTACK.getMaxBoost(Skill.ATTACK, 99));
        Assert.assertEquals(4 + 9, BoostPotion.RANGED.getMaxBoost(Skill.RANGED, 99));
        Assert.assertEquals(4, BoostPotion.MAGIC.getMaxBoost(Skill.MAGIC, 99));
        Assert.assertEquals(4 + 9, BoostPotion.BASTION.getMaxBoost(Skill.RANGED, 99));
        Assert.assertEquals(5 + 14, BoostPotion.BASTION.getMaxBoost(Skill.DEFENCE, 99));
        Assert.assertEquals(4, BoostPotion.BATTLEMAGE.getMaxBoost(Skill.MAGIC, 99));
        Assert.assertEquals(3 + 7, BoostPotion.FORGOTTEN_BREW.getMaxBoost(Skill.MAGIC, 99));
    }

    // ---------------------------------------------------------------- potion timers

    @Test
    public void potionVarbitsMatchRuneLiteGameVals()
    {
        Assert.assertArrayEquals(new int[]{VarbitID.RAIDS_OVERLOAD_TIMER, VarbitID.NZONE_OVERLOAD_POTION_EFFECTS}, PotionEffect.OVERLOAD.getVarbitIds());
        Assert.assertArrayEquals(new int[]{VarbitID.DIVINECOMBAT_POTION_TIME}, PotionEffect.DIVINE_COMBAT.getVarbitIds());
        Assert.assertArrayEquals(new int[]{VarbitID.DIVINEBATTLEMAGE_POTION_TIME}, PotionEffect.DIVINE_BATTLEMAGE.getVarbitIds());
        Assert.assertArrayEquals(new int[]{VarbitID.TOA_MIDRAIDLOOT_STATS_TIMER}, PotionEffect.SMELLING_SALTS.getVarbitIds());
        Assert.assertArrayEquals(new int[]{VarbitID.GOADING_POTION_TIMER}, PotionEffect.GOADING.getVarbitIds());
        Assert.assertArrayEquals(new int[]{VarbitID.MOONLIGHT_POTION_TIME}, PotionEffect.MOONLIGHT.getVarbitIds());
        Assert.assertArrayEquals(new int[]{VarbitID.PRAYER_REGENERATION_POTION_TIMER}, PotionEffect.PRAYER_REGENERATION.getVarbitIds());
        Assert.assertArrayEquals(new int[]{VarbitID.STATRENEWAL_POTION_TIMER}, PotionEffect.MENAPHITE_REMEDY.getVarbitIds());
        Assert.assertArrayEquals(new int[]{VarbitID.SURGE_POTION_TIMER}, PotionEffect.SURGE.getVarbitIds());
        Assert.assertEquals(20, PotionEffect.SUPER_ANTIFIRE.getTickMultiplier());
        Assert.assertEquals(30, PotionEffect.ANTIFIRE.getTickMultiplier());
    }

    @Test
    public void varScaledEffectsUseMultiplierAndInterpolateBetweenUpdates()
    {
        FakeClient fc = new FakeClient().varbit(VarbitID.SUPER_ANTIFIRE_POTION, 15);
        PotionTimers potions = new PotionTimers();
        potions.onGameTick(fc.client);
        Assert.assertEquals(300, potions.getCooldown(PotionEffect.SUPER_ANTIFIRE).getRemainingTicks());
        Assert.assertTrue(potions.wasUsedThisSession(PotionEffect.SUPER_ANTIFIRE));

        // Varbit unchanged for a few ticks: count down smoothly, never below the bucket floor
        potions.onGameTick(fc.client);
        potions.onGameTick(fc.client);
        Assert.assertEquals(298, potions.getCooldown(PotionEffect.SUPER_ANTIFIRE).getRemainingTicks());
        for (int i = 0; i < 40; i++)
        {
            potions.onGameTick(fc.client);
        }
        Assert.assertEquals(14 * 20 + 1, potions.getCooldown(PotionEffect.SUPER_ANTIFIRE).getRemainingTicks());

        fc.varbit(VarbitID.SUPER_ANTIFIRE_POTION, 0);
        potions.onGameTick(fc.client);
        Assert.assertTrue(potions.getCooldown(PotionEffect.SUPER_ANTIFIRE).isReady());
    }

    @Test
    public void redosingAntifireKeepsItsCycleAndAStepResyncsTheCountdown()
    {
        FakeClient fc = new FakeClient().varbit(VarbitID.ANTIFIRE_POTION, 20);
        PotionTimers potions = new PotionTimers();
        potions.onGameTick(fc.client);
        Assert.assertEquals(600, potions.getCooldown(PotionEffect.ANTIFIRE).getRemainingTicks());
        for (int i = 0; i < 10; i++)
        {
            potions.onGameTick(fc.client);
        }
        Assert.assertEquals(590, potions.getCooldown(PotionEffect.ANTIFIRE).getRemainingTicks());

        // Re-dose mid-cycle: the game's 30-tick cycle keeps running, so the next step is still 20 ticks away
        fc.varbit(VarbitID.ANTIFIRE_POTION, 40);
        potions.onGameTick(fc.client);
        Assert.assertEquals(19 + 39 * 30, potions.getCooldown(PotionEffect.ANTIFIRE).getRemainingTicks());

        // The game steps late: hold one tick short of the step, then re-sync to the real cycle
        for (int i = 0; i < 25; i++)
        {
            potions.onGameTick(fc.client);
        }
        Assert.assertEquals(1 + 39 * 30, potions.getCooldown(PotionEffect.ANTIFIRE).getRemainingTicks());
        fc.varbit(VarbitID.ANTIFIRE_POTION, 39);
        potions.onGameTick(fc.client);
        Assert.assertEquals(39 * 30, potions.getCooldown(PotionEffect.ANTIFIRE).getRemainingTicks());
        potions.onGameTick(fc.client);
        Assert.assertEquals(39 * 30 - 1, potions.getCooldown(PotionEffect.ANTIFIRE).getRemainingTicks());
    }

    @Test
    public void staminaRedoseRestartsItsCycle()
    {
        FakeClient fc = new FakeClient().varbit(VarbitID.STAMINA_DURATION, 20).varbit(VarbitID.STAMINA_ACTIVE, 1);
        PotionTimers potions = new PotionTimers();
        potions.onGameTick(fc.client);
        potions.onGameTick(fc.client);
        potions.onGameTick(fc.client);
        fc.varbit(VarbitID.STAMINA_DURATION, 40);
        potions.onGameTick(fc.client);
        Assert.assertEquals(400, potions.getCooldown(PotionEffect.STAMINA).getRemainingTicks());
    }

    @Test
    public void menaphiteGuardSeesDivinePotionsAndSaturatedHeart()
    {
        FakeClient fc = new FakeClient();
        PotionTimers potions = new PotionTimers();
        HeartCooldownTracker heart = new HeartCooldownTracker();
        com.combatauras.settings.SettingsSnapshot defaults = com.combatauras.settings.SettingsSnapshot.of(new CombatAurasConfig() {});
        potions.onGameTick(fc.client);
        heart.onGameTick(fc.client);
        Assert.assertFalse(com.combatauras.tracker.ItemCooldowns.isDivineBoostActive(heart, potions, defaults));

        fc.varbit(VarbitID.DIVINECOMBAT_POTION_TIME, 300);
        potions.onGameTick(fc.client);
        Assert.assertTrue("divine super combat running", com.combatauras.tracker.ItemCooldowns.isDivineBoostActive(heart, potions, defaults));

        int lead = defaults.leadTicks(PotionEffect.DIVINE_COMBAT);
        Assert.assertTrue("divines warn early by default", lead > 0);
        fc.varbit(VarbitID.DIVINECOMBAT_POTION_TIME, lead);
        potions.onGameTick(fc.client);
        Assert.assertFalse("about to end: a remedy now keeps the boost", com.combatauras.tracker.ItemCooldowns.isDivineBoostActive(heart, potions, defaults));

        fc.varbit(VarbitID.DIVINECOMBAT_POTION_TIME, 0);
        potions.onGameTick(fc.client);
        heart.onInvigorate(HeartCooldownTracker.SATURATED_HEART_ID);
        fc.varbit(VarbitID.IMBUED_HEART_TIMER, 50);
        heart.onGameTick(fc.client);
        Assert.assertTrue("saturated heart boost running", com.combatauras.tracker.ItemCooldowns.isDivineBoostActive(heart, potions, defaults));
        heart.onInvigorate(HeartCooldownTracker.IMBUED_HEART_ID);
        Assert.assertFalse("imbued heart is not divine", com.combatauras.tracker.ItemCooldowns.isDivineBoostActive(heart, potions, defaults));
    }

    @Test
    public void overloadReadsEitherRaidOrNmzVarbitAndDivinesAreInTicks()
    {
        FakeClient fc = new FakeClient().varbit(VarbitID.NZONE_OVERLOAD_POTION_EFFECTS, 20).varbit(VarbitID.DIVINECOMBAT_POTION_TIME, 480);
        PotionTimers potions = new PotionTimers();
        potions.onGameTick(fc.client);
        Assert.assertEquals(500, potions.getCooldown(PotionEffect.OVERLOAD).getRemainingTicks());
        Assert.assertEquals(480, potions.getCooldown(PotionEffect.DIVINE_COMBAT).getRemainingTicks());
        Assert.assertTrue(potions.getCooldown(PotionEffect.DIVINE_ATTACK).isReady());
    }

    @Test
    public void antipoisonAndAntivenomSplitOnPoisonVarp()
    {
        PotionTimers potions = new PotionTimers();
        FakeClient fc = new FakeClient().varp(VarPlayerID.POISON, -10);
        potions.onGameTick(fc.client);
        Assert.assertFalse(potions.getCooldown(PotionEffect.ANTIPOISON).isReady());
        Assert.assertTrue(potions.getCooldown(PotionEffect.ANTIVENOM).isReady());

        fc.varp(VarPlayerID.POISON, -50);
        potions.onGameTick(fc.client);
        Assert.assertTrue(potions.getCooldown(PotionEffect.ANTIPOISON).isReady());
        Assert.assertFalse(potions.getCooldown(PotionEffect.ANTIVENOM).isReady());

        fc.varp(VarPlayerID.POISON, 5); // actually poisoned
        potions.onGameTick(fc.client);
        Assert.assertTrue(potions.getCooldown(PotionEffect.ANTIPOISON).isReady());
        Assert.assertTrue(potions.getCooldown(PotionEffect.ANTIVENOM).isReady());
    }

    @Test
    public void flagAndChatEffectsAndDebugTimers()
    {
        FakeClient fc = new FakeClient().varbit(VarbitID.TOA_MIDRAIDLOOT_ENERGY_ACTIVE, 1);
        PotionTimers potions = new PotionTimers();
        potions.onGameTick(fc.client);
        Assert.assertEquals(250, potions.getCooldown(PotionEffect.LIQUID_ADRENALINE).getRemainingTicks());
        fc.varbit(VarbitID.TOA_MIDRAIDLOOT_ENERGY_ACTIVE, 0);
        potions.onGameTick(fc.client);
        Assert.assertTrue(potions.getCooldown(PotionEffect.LIQUID_ADRENALINE).isReady());

        potions.onChatMessage("You quickly apply the dressing to your wounds.");
        Assert.assertEquals(100, potions.getCooldown(PotionEffect.SILK_DRESSING).getRemainingTicks());
        potions.onChatMessage("You crack the crystal in your hand.");
        Assert.assertEquals(40, potions.getCooldown(PotionEffect.BLESSED_CRYSTAL_SCARAB).getRemainingTicks());

        fc.varbit(VarbitID.STAMINA_DURATION, 10).varbit(VarbitID.STAMINA_ACTIVE, 1);
        potions.onGameTick(fc.client);
        potions.triggerDebugCooldowns();
        Assert.assertEquals(25, potions.getCooldown(PotionEffect.STAMINA).getRemainingTicks());
        potions.clearDebugCooldowns();
        potions.onGameTick(fc.client);
        Assert.assertEquals("Real stamina timer resumes after debug is cleared", 100, potions.getCooldown(PotionEffect.STAMINA).getRemainingTicks());

        potions.onPlayerDeath();
        Assert.assertTrue(potions.getCooldown(PotionEffect.SILK_DRESSING).isReady());
    }

    // ---------------------------------------------------------------- hearts

    @Test
    public void heartFollowsVarbitResetsOnDeathAndDebugIsIsolated()
    {
        FakeClient fc = new FakeClient().varbit(VarbitID.IMBUED_HEART_TIMER, 70);
        HeartCooldownTracker heart = new HeartCooldownTracker();
        Assert.assertTrue(heart.getCooldown(HeartCooldownTracker.IMBUED_HEART_ID).isReady());

        heart.onGameTick(fc.client);
        Assert.assertEquals(700, heart.getCooldown(HeartCooldownTracker.IMBUED_HEART_ID).getRemainingTicks());
        Assert.assertEquals(700, heart.getCooldown(HeartCooldownTracker.IMBUED_HEART_ID).getTotalTicks());
        heart.onGameTick(fc.client);
        Assert.assertEquals(699, heart.getCooldown(HeartCooldownTracker.IMBUED_HEART_ID).getRemainingTicks());
        Assert.assertTrue(heart.wasUsedThisSession());

        // Death clears the game varbit -> heart ready immediately (Imbued Heart Notifier issue #5)
        fc.varbit(VarbitID.IMBUED_HEART_TIMER, 0);
        heart.onGameTick(fc.client);
        Assert.assertTrue(heart.getCooldown(HeartCooldownTracker.IMBUED_HEART_ID).isReady());

        heart.triggerDebugCooldown();
        heart.onInvigorate(HeartCooldownTracker.SATURATED_HEART_ID); // the clicked heart decides the length
        heart.onGameTick(fc.client);
        Assert.assertEquals(24, heart.getCooldown(HeartCooldownTracker.SATURATED_HEART_ID).getRemainingTicks());
        Assert.assertEquals(500, heart.getCooldown(HeartCooldownTracker.SATURATED_HEART_ID).getTotalTicks());
        heart.clearDebugCooldown();
        Assert.assertTrue(heart.getCooldown(HeartCooldownTracker.IMBUED_HEART_ID).isReady());
    }

    // ---------------------------------------------------------------- boosts

    @Test
    public void boostDecayClockIsNotResetByDrinking()
    {
        FakeClient fc = new FakeClient().level(Skill.STRENGTH, 99, 99);
        BoostPotionTimers boosts = new BoostPotionTimers();
        for (int i = 0; i < 30; i++)
        {
            boosts.onGameTick(fc.client);
        }
        int before = boosts.getTicksUntilNextDecay();

        fc.level(Skill.STRENGTH, 99, 118); // drink a super strength
        boosts.onGameTick(fc.client);
        Assert.assertEquals("Drinking must not restart the global decay clock", before - 1, boosts.getTicksUntilNextDecay());

        fc.level(Skill.STRENGTH, 99, 117); // natural decay observed -> resync
        boosts.onGameTick(fc.client);
        Assert.assertEquals(100, boosts.getTicksUntilNextDecay());

        Assert.assertFalse(boosts.getCooldown(fc.client, BoostPotion.SUPER_STRENGTH, new int[]{15}).isReady());
        Assert.assertTrue(boosts.wasUsedThisSession(BoostPotion.SUPER_STRENGTH));
        // Regular strength potion: re-dose level is capped just below its +12 max, and +18 is above it
        Assert.assertFalse(boosts.getCooldown(fc.client, BoostPotion.STRENGTH, new int[]{15}).isReady());

        fc.level(Skill.STRENGTH, 99, 103);
        Assert.assertTrue(boosts.getCooldown(fc.client, BoostPotion.SUPER_STRENGTH, new int[]{15}).isReady());
    }

    @Test
    public void preserveStretchesDecayClock()
    {
        FakeClient fc = new FakeClient();
        BoostPotionTimers boosts = new BoostPotionTimers();
        boosts.onGameTick(fc.client);
        int normal = boosts.getTicksUntilNextDecay();
        fc.varbit(VarbitID.PRAYER_PRESERVE, 1);
        boosts.onGameTick(fc.client);
        Assert.assertTrue(boosts.getTicksUntilNextDecay() > normal);
    }

    // ---------------------------------------------------------------- re-dose protection

    /** Item definition with a name and one inventory action. */
    static net.runelite.api.ItemComposition item(String name, String action)
    {
        return (net.runelite.api.ItemComposition) Proxy.newProxyInstance(
            net.runelite.api.ItemComposition.class.getClassLoader(), new Class<?>[]{net.runelite.api.ItemComposition.class},
            (p, m, a) -> {
                switch (m.getName())
                {
                    case "getName": return name;
                    case "getInventoryActions": return new String[]{action, null, null, null, "Drop"};
                    case "getNote": return -1;
                    default: return FakeClient.defaultValue(m.getReturnType());
                }
            });
    }


    @Test
    public void repotProtectionStripsColorTagsAndDeprioritizesActivePotions()
    {
        HeartCooldownTracker heart = new HeartCooldownTracker();
        PotionTimers potions = new PotionTimers();
        BoostPotionTimers boosts = new BoostPotionTimers();

        FakeClient state = new FakeClient().varbit(VarbitID.SUPER_ANTIFIRE_POTION, 12);
        potions.onGameTick(state.client);

        final boolean[] deprioritized = {false, false};
        MenuEntry antifire = menuEntry("Drink", 22209, "<col=ff9040>Super antifire potion(4)</col>", deprioritized, 0);
        MenuEntry stamina = menuEntry("Drink", 12625, "<col=ff9040>Stamina potion(4)</col>", deprioritized, 1);
        FakeClient menuClient = new FakeClient();
        net.runelite.api.Menu menu = (net.runelite.api.Menu) Proxy.newProxyInstance(
            net.runelite.api.Menu.class.getClassLoader(),
            new Class<?>[]{net.runelite.api.Menu.class},
            (p, m, a) -> "getMenuEntries".equals(m.getName())
                ? new MenuEntry[]{antifire, stamina}
                : FakeClient.defaultValue(m.getReturnType())
        );
        Object proxy = Proxy.newProxyInstance(
            net.runelite.api.Client.class.getClassLoader(),
            new Class<?>[]{net.runelite.api.Client.class},
            (p, m, a) -> "getMenu".equals(m.getName())
                ? menu
                : m.getName().equals("getVarbitValue") || m.getName().endsWith("SkillLevel") ? 1 : FakeClient.defaultValue(m.getReturnType())
        );

        net.runelite.api.Client client = (net.runelite.api.Client) proxy;
        com.combatauras.tracker.ConsumableCatalog catalog = new com.combatauras.tracker.ConsumableCatalog(
            id -> item(id == 22209 ? "Super antifire potion(4)" : "Stamina potion(4)", "Drink"));
        com.combatauras.tracker.ItemCooldowns cooldowns = new com.combatauras.tracker.ItemCooldowns(
            client, new com.combatauras.settings.Settings(DEFAULTS), catalog, heart, potions, boosts);
        new RepotProtection(client, DEFAULTS, cooldowns).apply();
        Assert.assertTrue("Active super antifire is deprioritized", deprioritized[0]);
        Assert.assertFalse("Inactive stamina stays left-click", deprioritized[1]);

        CombatAurasConfig off = new CombatAurasConfig()
        {
            @Override
            public boolean repotProtectionEnabled() { return false; }
        };
        deprioritized[0] = false;
        new RepotProtection(client, off, cooldowns).apply();
        Assert.assertFalse(deprioritized[0]);
        Assert.assertNotNull(menuClient.client);
    }

    @Test
    public void sanfewIsNeverDeprioritizedWhilePoisonImmunityRuns()
    {
        FakeClient fc = new FakeClient().varp(VarPlayerID.POISON, -10); // antipoison range (anti-venom is further below zero)
        PotionTimers potions = new PotionTimers();
        potions.onGameTick(fc.client);
        Assert.assertFalse("immunity running", potions.getCooldown(PotionEffect.ANTIPOISON).isReady());

        final boolean[] flags = {false, false};
        com.combatauras.tracker.ConsumableCatalog catalog = new com.combatauras.tracker.ConsumableCatalog(
            id -> item(id == 10925 ? "Sanfew serum(4)" : "Antidote++(4)", "Drink"));
        com.combatauras.tracker.ItemCooldowns cooldowns = new com.combatauras.tracker.ItemCooldowns(
            fc.client, new com.combatauras.settings.Settings(DEFAULTS), catalog, new HeartCooldownTracker(), potions,
            new BoostPotionTimers());
        RepotProtection protection = new RepotProtection(fc.client, DEFAULTS, cooldowns);
        protection.onMenuEntryAdded(menuEntry("Drink", 10925, "Sanfew serum(4)", flags, 0));
        protection.onMenuEntryAdded(menuEntry("Drink", 5952, "Antidote++(4)", flags, 1));
        Assert.assertFalse("sanfew stays left-click: it doubles as a prayer restore", flags[0]);
        Assert.assertTrue("a plain antidote is still protected", flags[1]);
    }

    @Test
    public void gradualPrayerPotionsAreProtectedButInstantRestoresAreNot()
    {
        FakeClient fc = new FakeClient().varbit(VarbitID.PRAYER_REGENERATION_POTION_TIMER, 30)
            .varbit(VarbitID.RAIDS_PRAYERENHANCE_TIMER, 1).varbit(VarbitID.MOONLIGHT_POTION_TIME, 300);
        PotionTimers potions = new PotionTimers();
        potions.onGameTick(fc.client);
        String[] names = {"Prayer regeneration potion(4)", "Prayer enhance (+)(4)", "Moonlight potion(4)"};
        PotionEffect[] effects = {PotionEffect.PRAYER_REGENERATION, PotionEffect.PRAYER_ENHANCE, PotionEffect.MOONLIGHT};
        com.combatauras.tracker.ItemCooldowns cooldowns = new com.combatauras.tracker.ItemCooldowns(
            fc.client, new com.combatauras.settings.Settings(DEFAULTS),
            new com.combatauras.tracker.ConsumableCatalog(id -> item(names[id - 1], "Drink")), new HeartCooldownTracker(), potions,
            new BoostPotionTimers());
        RepotProtection protection = new RepotProtection(fc.client, DEFAULTS, cooldowns);
        boolean[] flags = new boolean[3];
        for (int i = 0; i < names.length; i++)
        {
            Assert.assertFalse(names[i] + " running", potions.getCooldown(effects[i]).isReady());
            protection.onMenuEntryAdded(menuEntry("Drink", i + 1, names[i], flags, i));
        }
        Assert.assertTrue("restores over time: a second dose is wasted", flags[0]);
        Assert.assertTrue("restores over time: a second dose is wasted", flags[1]);
        Assert.assertFalse("restores prayer at once", flags[2]);
    }

    private static MenuEntry menuEntry(String option, int itemId, String target, boolean[] flags, int idx)
    {
        return (MenuEntry) Proxy.newProxyInstance(
            MenuEntry.class.getClassLoader(),
            new Class<?>[]{MenuEntry.class},
            (p, m, a) -> {
                switch (m.getName())
                {
                    case "getOption": return option;
                    case "getItemId": return itemId;
                    case "getTarget": return target;
                    case "setDeprioritized":
                        flags[idx] = (Boolean) a[0];
                        return null;
                    default:
                        return FakeClient.defaultValue(m.getReturnType());
                }
            }
        );
    }

    // ---------------------------------------------------------------- food

    private static final String[] EAT = {"Eat", null, null, null, "Drop"};
    private static final String[] DRINK = {"Drink", null, null, null, "Drop"};
    private static final String[] NONE = {null, null, null, null, "Drop"};

    @Test
    public void foodIsClassifiedFromItemActionsNotNames()
    {
        Assert.assertEquals(FoodCooldownTracker.ConsumableType.REGULAR_FOOD, FoodCooldownTracker.classify("Rocktail", EAT, false));
        Assert.assertEquals(FoodCooldownTracker.ConsumableType.REGULAR_FOOD, FoodCooldownTracker.classify("Jug of wine", DRINK, false));
        Assert.assertEquals(FoodCooldownTracker.ConsumableType.COMBO_FOOD, FoodCooldownTracker.classify("Cooked karambwan", EAT, false));
        Assert.assertEquals(FoodCooldownTracker.ConsumableType.COMBO_FOOD, FoodCooldownTracker.classify("Chocolate bomb", EAT, false));
        Assert.assertEquals(FoodCooldownTracker.ConsumableType.COMBO_FOOD, FoodCooldownTracker.classify("Premade choc bomb", EAT, false));
        Assert.assertEquals(FoodCooldownTracker.ConsumableType.HUNTER_MEAT, FoodCooldownTracker.classify("Cooked sunlight antelope", EAT, false));
        Assert.assertEquals(FoodCooldownTracker.ConsumableType.POTION, FoodCooldownTracker.classify("Super combat potion(4)", DRINK, false));
        Assert.assertEquals(FoodCooldownTracker.ConsumableType.MIX, FoodCooldownTracker.classify("Attack mix(2)", DRINK, false));
        Assert.assertNull("raw food cannot be eaten", FoodCooldownTracker.classify("Raw shark", NONE, false));
        Assert.assertNull("uncooked pizza cannot be eaten", FoodCooldownTracker.classify("Uncooked pizza", NONE, false));
        Assert.assertNull("hunter furs are not food", FoodCooldownTracker.classify("Graahk fur", NONE, false));
        Assert.assertNull("noted stacks are not consumable", FoodCooldownTracker.classify("Shark", EAT, true));
    }

    private static net.runelite.api.ItemContainer inventory(int[] ids)
    {
        return (net.runelite.api.ItemContainer) java.lang.reflect.Proxy.newProxyInstance(
            net.runelite.api.ItemContainer.class.getClassLoader(), new Class<?>[]{net.runelite.api.ItemContainer.class},
            (p, m, a) -> "getItem".equals(m.getName())
                ? (ids[(Integer) a[0]] < 0 ? null : new net.runelite.api.Item(ids[(Integer) a[0]], 1))
                : FakeClient.defaultValue(m.getReturnType()));
    }

    @Test
    public void foodTimersFollowComboEatRulesAndOnlyStartOnConsumption()
    {
        FoodCooldownTracker food = new FoodCooldownTracker();
        int[] inv = {385, 3144, 6685, -1};
        FoodCooldownTracker.ConsumableType shark = FoodCooldownTracker.ConsumableType.REGULAR_FOOD;
        FoodCooldownTracker.ConsumableType karambwan = FoodCooldownTracker.ConsumableType.COMBO_FOOD;
        FoodCooldownTracker.ConsumableType brew = FoodCooldownTracker.ConsumableType.POTION;

        // Click without the item leaving the slot (rejected by the game): no lock
        food.onConsumeClick(0, 385, shark);
        food.onInventoryChanged(inventory(inv));
        Assert.assertNull(food.getCooldown(shark));

        // Shark eaten: food locked, brew and karambwan still free (combo eat)
        inv[0] = -1;
        food.onInventoryChanged(inventory(inv));
        Assert.assertEquals(3, food.getCooldown(shark).getRemainingTicks());
        Assert.assertNull("a potion is a separate timer", food.getCooldown(brew));
        Assert.assertNull("karambwan ignores the food timer", food.getCooldown(karambwan));

        // Spam-clicking more food while locked never extends the lock
        food.onGameTick();
        food.onConsumeClick(1, 3144, shark);
        Assert.assertEquals(2, food.getCooldown(shark).getRemainingTicks());

        food.reset();
        // Karambwan first: regular food is then blocked, and so is a second karambwan
        food.onConsumeClick(1, 3144, karambwan);
        inv[1] = -1;
        food.onInventoryChanged(inventory(inv));
        Assert.assertNotNull(food.getCooldown(shark));
        Assert.assertNotNull(food.getCooldown(karambwan));
        Assert.assertNull("karambwan does not lock potions", food.getCooldown(brew));

        food.reset();
        food.start(FoodCooldownTracker.ConsumableType.HUNTER_MEAT);
        food.onGameTick();
        food.onGameTick();
        food.onGameTick();
        Assert.assertNull("eat lock is only 3 ticks", food.getCooldown(FoodCooldownTracker.ConsumableType.HUNTER_MEAT));
        Assert.assertEquals("second heal pending, shown separately", 5, food.getHunterHealCooldown().getRemainingTicks());
        for (int i = 0; i < 4; i++)
        {
            food.onGameTick();
        }
        Assert.assertEquals("one tick left on tick 6 after eating", 1, food.getHunterHealCooldown().getRemainingTicks());
        food.onGameTick();
        Assert.assertNull("heal lands 7 ticks after eating", food.getHunterHealCooldown());
    }

    @Test
    public void onlyClicksOnTheItemsRealInventorySlotCount()
    {
        net.runelite.api.ItemContainer inv = inventory(new int[]{385, -1});
        Assert.assertTrue(FoodCooldownTracker.isInSlot(inv, 0, 385));
        Assert.assertFalse("another item is there", FoodCooldownTracker.isInSlot(inv, 0, 3144));
        Assert.assertFalse("empty slot", FoodCooldownTracker.isInSlot(inv, 1, 385));
        Assert.assertFalse("not a slot", FoodCooldownTracker.isInSlot(inv, -1, 385));
        Assert.assertFalse(FoodCooldownTracker.isInSlot(null, 0, 385));
    }

    @Test
    public void spellGlowGrowsOnlyWithEnlargedIcons()
    {
        Assert.assertEquals("normal spellbook", 1f, com.combatauras.overlay.SpellCooldownOverlay.spellIconScale(24, 24), 0f);
        Assert.assertEquals("sprite narrower than its box", 1f, com.combatauras.overlay.SpellCooldownOverlay.spellIconScale(24, 19), 0f);
        Assert.assertEquals("filtered spellbook", 40f / 24f, com.combatauras.overlay.SpellCooldownOverlay.spellIconScale(40, 24), 0.001f);
        Assert.assertEquals("sprite already large", 1f, com.combatauras.overlay.SpellCooldownOverlay.spellIconScale(40, 40), 0f);
    }

    @Test
    public void comboEatingKeepsTheHunterMeatSecondHeal()
    {
        FoodCooldownTracker food = new FoodCooldownTracker();
        int[] inv = {29134, 3144, 6685, -1};
        // Hunter meat, karambwan and a brew all clicked before the inventory confirms any of them
        food.onConsumeClick(0, 29134, FoodCooldownTracker.ConsumableType.HUNTER_MEAT);
        food.onConsumeClick(1, 3144, FoodCooldownTracker.ConsumableType.COMBO_FOOD);
        food.onConsumeClick(2, 6685, FoodCooldownTracker.ConsumableType.POTION);
        inv[0] = -1;
        inv[1] = -1;
        inv[2] = 6687;
        food.onInventoryChanged(inventory(inv));
        Assert.assertNotNull("hunter meat's delayed heal still tracked", food.getHunterHealCooldown());
        Assert.assertNotNull(food.getCooldown(FoodCooldownTracker.ConsumableType.COMBO_FOOD));
        Assert.assertNotNull(food.getCooldown(FoodCooldownTracker.ConsumableType.POTION));
    }

    // ---------------------------------------------------------------- freeze & impact

    @Test
    public void freezeSpotAnimsChatAndMovement()
    {
        FreezeTracker freeze = new FreezeTracker();
        long t0 = 10_000_000_000L;
        freeze.onGraphicChanged(null, 181, t0); // Bind
        Assert.assertTrue(freeze.getSeverity(t0 + 100_000_000L) > 0.2f);
        freeze.reset();
        freeze.onGraphicChanged(null, 369, t0); // Ice Barrage
        Assert.assertTrue(freeze.getSeverity(t0 + 1_000_000_000L) > 0.2f);
        freeze.onChatMessage(null, "You have been unfrozen.", t0 + 1_200_000_000L);
        Assert.assertEquals(0f, freeze.getSeverity(t0 + 1_200_000_000L), 0.001f);

        freeze.onChatMessage(null, "The Whisperer binds you in place!", t0 + 2_000_000_000L);
        Assert.assertTrue(freeze.getSeverity(t0 + 2_100_000_000L) > 0.2f);
        CombatAurasConfig capped = new CombatAurasConfig()
        {
            @Override
            public int freezeMaxDisplaySeconds() { return 3; }
        };
        Assert.assertTrue(freeze.getSeverity(capped, t0 + 4_000_000_000L) > 0.2f);
        Assert.assertEquals(0f, freeze.getSeverity(capped, t0 + 5_100_000_000L), 0.001f);

        // Moving off the frozen tile ends the freeze; turning in place (pose change) does not
        final WorldPoint[] loc = {new WorldPoint(3200, 3200, 0)};
        final int[] pose = {808};
        Player local = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
            (p, m, a) -> {
                switch (m.getName())
                {
                    case "getWorldLocation": return loc[0];
                    case "getPoseAnimation": return pose[0];
                    case "getIdlePoseAnimation": return 808;
                    default: return FakeClient.defaultValue(m.getReturnType());
                }
            });
        FakeClient fc = new FakeClient();
        fc.localPlayer = local;
        freeze.reset();
        freeze.onGraphicChanged(local, t0); // no freeze spotanim on the player -> nothing
        Assert.assertEquals(0f, freeze.getSeverity(t0), 0.001f);
        freeze.onGraphicChanged(local, 369, t0);
        pose[0] = 823; // rotate
        freeze.onGameTick(fc.client);
        Assert.assertTrue(freeze.getSeverity(t0 + 600_000_000L) > 0f);
        loc[0] = new WorldPoint(3201, 3200, 0);
        freeze.onGameTick(fc.client);
        Assert.assertEquals(0f, freeze.getSeverity(t0 + 1_200_000_000L), 0.001f);
    }

    @Test
    public void impactTrackerDecaysAndStacks()
    {
        ImpactTracker impact = new ImpactTracker();
        long t0 = 10_000_000_000L;
        Assert.assertEquals(0f, impact.getSeverity(t0, 600_000_000L), 0.001f);
        impact.trigger(t0, 0.9f);
        Assert.assertEquals(0.9f, impact.getSeverity(t0, 600_000_000L), 0.001f);
        Assert.assertTrue(impact.getSeverity(t0 + 100_000_000L, 600_000_000L) > 0.4f);
        Assert.assertEquals(0f, impact.getSeverity(t0 + 650_000_000L, 600_000_000L), 0.001f);
    }

    @Test
    public void onlyRealDamageHitsplatsFlash()
    {
        Assert.assertTrue(DamageFeedback.isDamageHitsplat(HitsplatID.DAMAGE_ME));
        Assert.assertTrue(DamageFeedback.isDamageHitsplat(HitsplatID.DAMAGE_MAX_ME));
        Assert.assertTrue(DamageFeedback.isDamageHitsplat(HitsplatID.BURN));
        Assert.assertFalse(DamageFeedback.isDamageHitsplat(HitsplatID.HEAL));
        Assert.assertFalse(DamageFeedback.isDamageHitsplat(HitsplatID.PRAYER_DRAIN));
        Assert.assertFalse(DamageFeedback.isDamageHitsplat(HitsplatID.CYAN_UP));
        Assert.assertFalse(DamageFeedback.isDamageHitsplat(HitsplatID.BLOCK_ME));
    }

    // ---------------------------------------------------------------- idle

    @Test
    public void idleTrackerMovementRampAutoHideAndInputDismiss()
    {
        CombatAurasConfig cfg = new CombatAurasConfig()
        {
            @Override
            public boolean idleAutoHide() { return true; }

            @Override
            public int idleAutoHideSeconds() { return 5; }
        };

        final int[] pose = {808};
        final int[] anim = {-1};
        final int[] kbIdle = {200};
        Player local = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
            (p, m, a) -> {
                switch (m.getName())
                {
                    case "getPoseAnimation": return pose[0];
                    case "getIdlePoseAnimation": return 808;
                    case "getAnimation": return anim[0];
                    default: return FakeClient.defaultValue(m.getReturnType());
                }
            });
        net.runelite.api.Client client = (net.runelite.api.Client) Proxy.newProxyInstance(
            net.runelite.api.Client.class.getClassLoader(), new Class<?>[]{net.runelite.api.Client.class},
            (p, m, a) -> {
                switch (m.getName())
                {
                    case "getLocalPlayer": return local;
                    case "getKeyboardIdleTicks": return kbIdle[0];
                    case "getMouseIdleTicks": return 200;
                    default: return FakeClient.defaultValue(m.getReturnType());
                }
            });

        CombatStateTracker combat = new CombatStateTracker();
        IdleTracker idle = new IdleTracker();
        long t0 = 100_000_000_000L;

        pose[0] = 824; // walking
        idle.onGameTick(client, cfg, combat, null, t0);
        Assert.assertEquals(0f, idle.getSeverity(cfg, t0 + 10_000_000_000L), 0.001f);
        pose[0] = 808;

        anim[0] = 867;
        idle.onAnimationChanged(client, local);
        idle.onGameTick(client, cfg, combat, null, t0 + 2_000_000_000L);
        anim[0] = -1;
        long stopAt = t0 + 3_000_000_000L;
        idle.onGameTick(client, cfg, combat, null, stopAt);
        Assert.assertEquals(0f, idle.getSeverity(cfg, stopAt + 2_000_000_000L), 0.001f);
        Assert.assertTrue(idle.getSeverity(cfg, stopAt + 6_500_000_000L) > 0.3f);
        Assert.assertEquals(1.0f, idle.getSeverity(cfg, stopAt + 8_500_000_000L), 0.001f);
        Assert.assertEquals("auto-hidden", 0f, idle.getSeverity(cfg, stopAt + 14_000_000_000L), 0.001f);

        kbIdle[0] = 5; // keyboard input dismisses immediately
        idle.onGameTick(client, cfg, combat, null, stopAt + 9_000_000_000L);
        Assert.assertEquals(0f, idle.getSeverity(cfg, stopAt + 9_000_000_000L), 0.001f);

        CombatAurasConfig combatOnly = new CombatAurasConfig()
        {
            @Override
            public boolean idleOnlyInCombat() { return true; }
        };
        kbIdle[0] = 200;
        idle.onGameTick(client, combatOnly, combat, null, stopAt + 30_000_000_000L);
        Assert.assertEquals(0f, idle.getSeverity(combatOnly, stopAt + 60_000_000_000L), 0.001f);
    }

    // ---------------------------------------------------------------- unpotted

    private static void myHit(CombatStateTracker combat)
    {
        combat.onHitsplat(npc(), net.runelite.api.HitsplatID.DAMAGE_ME, true, player(), 0L, 120);
    }

    private static net.runelite.api.NPC npc()
    {
        return (net.runelite.api.NPC) java.lang.reflect.Proxy.newProxyInstance(net.runelite.api.NPC.class.getClassLoader(),
            new Class<?>[]{net.runelite.api.NPC.class}, (p, m, a) -> FakeClient.defaultValue(m.getReturnType()));
    }

    private static final net.runelite.api.Player LOCAL = (net.runelite.api.Player) java.lang.reflect.Proxy.newProxyInstance(
        net.runelite.api.Player.class.getClassLoader(), new Class<?>[]{net.runelite.api.Player.class},
        (p, m, a) -> FakeClient.defaultValue(m.getReturnType()));

    private static net.runelite.api.Player player()
    {
        return LOCAL;
    }

    private static void tick(FakeClient fc, CombatStateTracker combat, UnpottedTracker unpotted, long now)
    {
        combat.onGameTick(fc.client, now, 120);
        unpotted.onGameTick(fc.client, DEFAULTS, combat, now);
    }

    @Test
    public void unpottedNeedsAHitIDealtAroundTheXp()
    {
        FakeClient fc = new FakeClient();
        fc.localPlayer = LOCAL;
        CombatStateTracker combat = new CombatStateTracker();
        UnpottedTracker unpotted = new UnpottedTracker();
        long now = 50_000_000_000L;
        for (Skill s : new Skill[]{Skill.MAGIC, Skill.RANGED, Skill.DEFENCE, Skill.ATTACK})
        {
            unpotted.onStatChanged(UNPOTTED_ON, combat, null, s, 1000, 99, 99, now);
        }

        // XP lamp / Ranging Guild: XP with no hit following it
        unpotted.onStatChanged(UNPOTTED_ON, combat, null, Skill.RANGED, 1100, 99, 99, now);
        for (int i = 0; i < 8; i++)
        {
            tick(fc, combat, unpotted, now);
        }
        Assert.assertEquals(0f, unpotted.getSeverity(UNPOTTED_ON, now), 0.001f);

        // Defence XP never triggers
        myHit(combat);
        unpotted.onStatChanged(UNPOTTED_ON, combat, null, Skill.DEFENCE, 1100, 99, 99, now);
        Assert.assertEquals(0f, unpotted.getSeverity(UNPOTTED_ON, now), 0.001f);

        // Melee: the hit lands with the XP
        unpotted.onStatChanged(UNPOTTED_ON, combat, null, Skill.ATTACK, 1100, 99, 99, now);
        Assert.assertTrue(unpotted.getSeverity(UNPOTTED_ON, now) > 0.5f);

        // Potting up clears it
        unpotted.onStatChanged(UNPOTTED_ON, combat, null, Skill.ATTACK, 1200, 118, 99, now);
        Assert.assertEquals(0f, unpotted.getSeverity(UNPOTTED_ON, now), 0.001f);

        // Ranged: XP first, the projectile lands 3 ticks later
        for (int i = 0; i < 8; i++)
        {
            tick(fc, combat, unpotted, now);
        }
        unpotted.onStatChanged(UNPOTTED_ON, combat, null, Skill.RANGED, 1200, 99, 99, now);
        tick(fc, combat, unpotted, now);
        tick(fc, combat, unpotted, now);
        Assert.assertEquals(0f, unpotted.getSeverity(UNPOTTED_ON, now), 0.001f);
        myHit(combat);
        tick(fc, combat, unpotted, now);
        Assert.assertTrue(unpotted.getSeverity(UNPOTTED_ON, now) > 0.5f);
    }

    @Test
    public void unpottedIgnoresMagicXpFromNonAttackCasts()
    {
        FakeClient fc = new FakeClient();
        fc.localPlayer = LOCAL;
        CombatStateTracker combat = new CombatStateTracker();
        UnpottedTracker unpotted = new UnpottedTracker();
        long now = 50_000_000_000L;
        unpotted.onStatChanged(UNPOTTED_ON, combat, null, Skill.MAGIC, 1000, 99, 99, now);

        // Teleport right after the last hit of a fight
        myHit(combat);
        combat.onMenuOptionClicked(net.runelite.api.MenuAction.CC_OP, "Cast", "Varrock Teleport", null, now, 120);
        unpotted.onStatChanged(UNPOTTED_ON, combat, null, Skill.MAGIC, 1035, 99, 99, now);
        tick(fc, combat, unpotted, now);
        Assert.assertEquals("teleport XP is not combat XP", 0f, unpotted.getSeverity(UNPOTTED_ON, now), 0.001f);

        // Alching while a slow weapon hits
        combat.onMenuOptionClicked(net.runelite.api.MenuAction.WIDGET_TARGET_ON_WIDGET, "Cast", "High Level Alchemy -> Rune platebody", null, now, 120);
        myHit(combat);
        unpotted.onStatChanged(UNPOTTED_ON, combat, null, Skill.MAGIC, 1100, 99, 99, now);
        Assert.assertEquals("alch XP is vetoed", 0f, unpotted.getSeverity(UNPOTTED_ON, now), 0.001f);

        // A real attack spell later: XP, then the spell lands
        for (int i = 0; i < 6; i++)
        {
            tick(fc, combat, unpotted, now);
        }
        unpotted.onStatChanged(UNPOTTED_ON, combat, null, Skill.MAGIC, 1200, 99, 99, now);
        tick(fc, combat, unpotted, now);
        myHit(combat);
        tick(fc, combat, unpotted, now);
        Assert.assertTrue(unpotted.getSeverity(UNPOTTED_ON, now) > 0.5f);
    }

    @Test
    public void unpottedSuppressedWhileOverloadOrSaltsActive()
    {
        CombatStateTracker combat = new CombatStateTracker();
        myHit(combat);
        PotionTimers potions = new PotionTimers();
        UnpottedTracker unpotted = new UnpottedTracker();
        long now = 2_000_000_000L;

        potions.onGameTick(new FakeClient().varbit(VarbitID.TOA_MIDRAIDLOOT_STATS_TIMER, 10).client);
        unpotted.onStatChanged(DEFAULTS, combat, potions, Skill.ATTACK, 1000, 99, 99, now);
        unpotted.onStatChanged(DEFAULTS, combat, potions, Skill.ATTACK, 1100, 95, 99, now + 1_000_000L);
        Assert.assertEquals(0f, unpotted.getSeverity(DEFAULTS, now + 1_000_000L), 0.001f);
    }

    // ---------------------------------------------------------------- inventory ready highlight

    @Test
    public void readyStrengthSemantics()
    {
        long sec = 1_000_000_000L;
        Assert.assertEquals(0f, CooldownRenderer.readyStrength(ReadyStyle.NONE, false, 4, 0L, 0L, 1f), 0.001f);
        Assert.assertEquals(1f, CooldownRenderer.readyStrength(ReadyStyle.SINGLE_FLASH, false, 4, 0L, 0L, 1f), 0.001f);
        float mid = CooldownRenderer.readyStrength(ReadyStyle.SINGLE_FLASH, false, 4, 2 * sec, 0L, 1f);
        Assert.assertTrue("single flash fades", mid > 0f && mid < 1f);
        Assert.assertEquals("timed highlight ends", 0f, CooldownRenderer.readyStrength(ReadyStyle.SOLID, false, 4, 5 * sec, 0L, 1f), 0.001f);
        Assert.assertEquals("permanent highlight stays", 1f, CooldownRenderer.readyStrength(ReadyStyle.SOLID, true, 4, 500 * sec, 0L, 1f), 0.001f);
        Assert.assertTrue("permanent single flash settles dim", CooldownRenderer.readyStrength(ReadyStyle.SINGLE_FLASH, true, 4, 500 * sec, 0L, 1f) > 0.3f);
        float pulse = CooldownRenderer.readyStrength(ReadyStyle.PULSE, true, 4, sec, 123 * sec, 1f);
        Assert.assertTrue(pulse >= 0.45f && pulse <= 1f);
        Assert.assertEquals("no motion holds the pulse steady", 1f,
            CooldownRenderer.readyStrength(ReadyStyle.PULSE, true, 4, sec, 123 * sec, 0f), 0.001f);
    }

    @Test
    public void inventoryReadyHighlightOnlyAfterACooldownEnds()
    {
        CombatAurasConfig cfg = new CombatAurasConfig()
        {
            @Override
            public ReadyStyle readyStyle() { return ReadyStyle.SOLID; }

            @Override
            public AnimationMode animationMode() { return AnimationMode.TIMED; }
        };
        InventoryCooldownOverlay overlay = new InventoryCooldownOverlay(new com.combatauras.settings.Settings(cfg), null, null, null, null, null);
        long t = 10_000_000_000L;

        Assert.assertEquals("Unused potion never glows", 0f, overlay.trackReady(3, 2434, true, t), 0.001f);
        Assert.assertEquals(0f, overlay.trackReady(3, 2434, false, t + 1), 0.001f);
        Assert.assertEquals("Glows when cooldown ends", 1f, overlay.trackReady(3, 2434, true, t + 2), 0.001f);
        Assert.assertEquals("Timed highlight expires", 0f, overlay.trackReady(3, 2434, true, t + 10_000_000_000L), 0.001f);
        Assert.assertEquals("...and does not come back", 0f, overlay.trackReady(3, 2434, true, t + 11_000_000_000L), 0.001f);

        overlay.trackReady(4, 2434, false, t);
        Assert.assertEquals("Different item in the slot resets tracking", 0f, overlay.trackReady(4, 2436, true, t + 1), 0.001f);
        Assert.assertEquals("Out-of-range slots are ignored", 0f, overlay.trackReady(-1, 2434, true, t), 0.001f);
    }

    @Test
    public void inventoryReadyHighlightFadesInOverOneTick()
    {
        CombatAurasConfig cfg = new CombatAurasConfig() {};
        InventoryCooldownOverlay overlay = new InventoryCooldownOverlay(new com.combatauras.settings.Settings(cfg), null, null, null, null, null);
        long t = 10_000_000_000L;
        overlay.trackReady(2, 2434, false, t);
        overlay.trackReady(2, 2434, true, t + 1);
        Assert.assertEquals("starts invisible", 0f, overlay.readyFade(2, t + 1), 0.001f);
        Assert.assertTrue("part way after 300 ms", overlay.readyFade(2, t + 300_000_001L) > 0.3f);
        Assert.assertEquals("full after one tick", 1f, overlay.readyFade(2, t + 600_000_001L), 0.001f);
        Assert.assertEquals("unknown slots draw at full", 1f, overlay.readyFade(-1, t), 0f);
    }

    @Test
    public void consumableCatalogCachesPerIdAndGrowsForHighIds()
    {
        int[] lookups = {0};
        com.combatauras.tracker.ConsumableCatalog catalog = new com.combatauras.tracker.ConsumableCatalog(id -> { lookups[0]++; return null; });
        Assert.assertSame(com.combatauras.tracker.ConsumableCatalog.NOTHING, catalog.get(2434));
        catalog.get(2434);
        Assert.assertEquals("classified once per id", 1, lookups[0]);
        catalog.get(70_000); // beyond the initial table
        catalog.get(70_000);
        Assert.assertEquals(2, lookups[0]);
        catalog.get(5_000_000); // implausible ids are classified but never cached
        catalog.get(5_000_000);
        Assert.assertEquals(4, lookups[0]);
        Assert.assertSame(com.combatauras.tracker.ConsumableCatalog.NOTHING, catalog.get(0));
        catalog.clear();
        catalog.get(2434);
        Assert.assertEquals("clear forgets classifications", 5, lookups[0]);
    }
}

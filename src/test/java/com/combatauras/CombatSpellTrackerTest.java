package com.combatauras;

import com.combatauras.config.CombatAurasConfig;
import com.combatauras.model.CombatSpell;
import com.combatauras.model.Cooldown;
import com.combatauras.tracker.CombatSpellTracker;
import com.combatauras.tracker.CombatStateTracker;
import java.lang.reflect.Proxy;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import org.junit.Assert;
import org.junit.Test;

public class CombatSpellTrackerTest
{
    private static final CombatAurasConfig DEFAULTS = new CombatAurasConfig() {};

    @Test
    public void spellVarbitsMatchRuneLiteGameVals()
    {
        // Guards against the original bug where Mark of Darkness / Shadow Veil / Ward pointed at unrelated varbits
        Assert.assertEquals(VarbitID.ARCEUUS_RESURRECTION_ACTIVE, CombatSpell.RESURRECT_THRALL.getActiveVarbitId());
        Assert.assertEquals(VarbitID.ARCEUUS_RESURRECTION_COOLDOWN, CombatSpell.RESURRECT_THRALL.getCooldownVarbitId());
        Assert.assertEquals(VarbitID.ARCEUUS_DEATH_CHARGE_COOLDOWN, CombatSpell.DEATH_CHARGE.getCooldownVarbitId());
        Assert.assertEquals(VarbitID.ARCEUUS_SHADOW_VEIL_ACTIVE, CombatSpell.SHADOW_VEIL.getActiveVarbitId());
        Assert.assertEquals(VarbitID.ARCEUUS_SHADOW_VEIL_COOLDOWN, CombatSpell.SHADOW_VEIL.getCooldownVarbitId());
        Assert.assertEquals(VarbitID.ARCEUUS_WARD_COOLDOWN, CombatSpell.WARD_OF_ARCEUUS.getCooldownVarbitId());
        Assert.assertEquals(VarbitID.ARCEUUS_CORRUPTION_COOLDOWN, CombatSpell.CORRUPTION.getCooldownVarbitId());
        Assert.assertEquals(VarbitID.VENGEANCE_TIMELIMIT, CombatSpell.VENGEANCE.getCooldownVarbitId());
        Assert.assertEquals(-1, CombatSpell.MARK_OF_DARKNESS.getActiveVarbitId());

        Assert.assertEquals(17, CombatSpell.RESURRECT_THRALL.getCooldownTicks());
        Assert.assertEquals(100, CombatSpell.DEATH_CHARGE.getCooldownTicks());
        Assert.assertEquals(50, CombatSpell.CORRUPTION.getCooldownTicks());
        Assert.assertEquals(50, CombatSpell.VENGEANCE.getCooldownTicks());
        Assert.assertEquals(10, CombatSpell.MARK_OF_DARKNESS.getCooldownTicks());
    }

    /** A thrall or player standing at {@code at[0]}, playing {@code animation[0]}. */
    private static <T> T actor(Class<T> type, int id, int index, WorldPoint[] at, int[] animation)
    {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (p, m, a) -> {
            switch (m.getName())
            {
                case "getId":
                    return id;
                case "getIndex":
                    return index;
                case "getWorldLocation":
                    return at[0];
                case "getAnimation":
                    return animation[0];
                case "equals":
                    return p == a[0];
                case "hashCode":
                    return System.identityHashCode(p);
                default:
                    return FakeClient.defaultValue(m.getReturnType());
            }
        }));
    }

    private static void ticks(CombatSpellTracker tracker, FakeClient fc, int count)
    {
        for (int i = 0; i < count; i++)
        {
            tracker.onGameTick(fc.client);
        }
    }

    /** Casts a greater ghost with {@code ghost} appearing beside the player, then runs out the recast cooldown. */
    private static void summon(CombatSpellTracker tracker, FakeClient fc, NPC... ghosts)
    {
        fc.varbit(VarbitID.ARCEUUS_RESURRECTION_ACTIVE, 0);
        tracker.onChatMessage(fc.client, "You resurrect a greater ghostly thrall.");
        for (NPC ghost : ghosts)
        {
            tracker.onNpcSpawned(ghost, (Player) fc.localPlayer);
        }
        ticks(tracker, fc, 5);
        fc.varbit(VarbitID.ARCEUUS_RESURRECTION_ACTIVE, 1);
        ticks(tracker, fc, 15);
        Assert.assertFalse("thrall is up", tracker.getCooldown(CombatSpell.RESURRECT_THRALL).isReady());
    }

    @Test
    public void aThrallLeftBehindIsReadyToRecast()
    {
        WorldPoint[] me = {new WorldPoint(3200, 3200, 0)};
        WorldPoint[] ghostAt = {new WorldPoint(3201, 3200, 0)};
        int[] idle = {-1};
        int[] ghostAnimation = {-1};
        FakeClient fc = new FakeClient().level(Skill.MAGIC, 99, 99);
        fc.localPlayer = actor(Player.class, 0, 0, me, idle);
        NPC ghost = actor(NPC.class, NpcID.ARCEUUS_THRALL_GHOST_GREATER, 7, ghostAt, ghostAnimation);
        CombatSpellTracker tracker = new CombatSpellTracker();
        summon(tracker, fc, ghost);

        // Ocellus: we hop to the next quadrant, it stays 14 tiles away while the varbit stays on
        me[0] = new WorldPoint(3215, 3200, 0);
        ghostAnimation[0] = 5000;
        ticks(tracker, fc, 10);
        Assert.assertFalse("far off but still attacking", tracker.getCooldown(CombatSpell.RESURRECT_THRALL).isReady());
        ghostAnimation[0] = -1;
        ticks(tracker, fc, 4);
        Assert.assertFalse("it may still be on its way", tracker.getCooldown(CombatSpell.RESURRECT_THRALL).isReady());
        ticks(tracker, fc, 1);
        Assert.assertTrue("left behind", tracker.getCooldown(CombatSpell.RESURRECT_THRALL).isReady());

        ghostAt[0] = new WorldPoint(3214, 3200, 0);
        ticks(tracker, fc, 1);
        Assert.assertFalse("back with us", tracker.getCooldown(CombatSpell.RESURRECT_THRALL).isReady());

        // Another room: it leaves the scene entirely. A teammate's thrall beside us is not ours
        tracker.onNpcDespawned(ghost);
        tracker.onNpcSpawned(actor(NPC.class, NpcID.ARCEUUS_THRALL_GHOST_GREATER, 8, me, idle), (Player) fc.localPlayer);
        ticks(tracker, fc, 5);
        Assert.assertTrue("gone from the room", tracker.getCooldown(CombatSpell.RESURRECT_THRALL).isReady());

        // The recast one (here with the impish whistle's look) is followed in turn
        WorldPoint[] impAt = {new WorldPoint(3215, 3201, 0)};
        summon(tracker, fc, actor(NPC.class, NpcID.THRALL_IMP_MAGIC_GREATER, 9, impAt, idle));
        me[0] = new WorldPoint(3200, 3200, 0);
        ticks(tracker, fc, 5);
        Assert.assertTrue("left behind again", tracker.getCooldown(CombatSpell.RESURRECT_THRALL).isReady());
    }

    @Test
    public void aThrallThatWasAwayForAWhileStillRemindsWhenItExpires()
    {
        WorldPoint[] me = {new WorldPoint(3200, 3200, 0)};
        WorldPoint[] ghostAt = {new WorldPoint(3201, 3200, 0)};
        int[] idle = {-1};
        FakeClient fc = new FakeClient().level(Skill.MAGIC, 99, 99);
        fc.localPlayer = actor(Player.class, 0, 0, me, idle);
        CombatSpellTracker tracker = new CombatSpellTracker();
        com.combatauras.settings.SettingsSnapshot s = com.combatauras.settings.SettingsSnapshot.of(new CombatAurasConfig() {});
        long second = 1_000_000_000L;
        long now = 100 * second;
        tracker.isWithinShowerDuration(CombatSpell.RESURRECT_THRALL, 1, s, now);
        summon(tracker, fc, actor(NPC.class, NpcID.ARCEUUS_THRALL_GHOST_GREATER, 7, ghostAt, idle));

        me[0] = new WorldPoint(3215, 3200, 0);
        ticks(tracker, fc, 5);
        Assert.assertTrue("left behind", tracker.isDue(CombatSpell.RESURRECT_THRALL, s));
        Assert.assertTrue(tracker.isWithinShowerDuration(CombatSpell.RESURRECT_THRALL, 1, s, now));
        now += 13 * second;
        ticks(tracker, fc, 1);
        Assert.assertFalse("that reminder ran its course", tracker.isWithinShowerDuration(CombatSpell.RESURRECT_THRALL, 1, s, now));

        me[0] = new WorldPoint(3200, 3200, 0);
        ticks(tracker, fc, 1);
        Assert.assertFalse("back with us", tracker.isDue(CombatSpell.RESURRECT_THRALL, s));

        fc.varbit(VarbitID.ARCEUUS_RESURRECTION_ACTIVE, 0);
        ticks(tracker, fc, 1);
        now += 30 * second;
        Assert.assertTrue("expired", tracker.isDue(CombatSpell.RESURRECT_THRALL, s));
        Assert.assertTrue("its real expiry gets a full reminder", tracker.isWithinShowerDuration(CombatSpell.RESURRECT_THRALL, 1, s, now));
    }

    @Test
    public void aMapReloadOrATeammatesCastIsNotAThrallLeftBehind()
    {
        WorldPoint[] me = {new WorldPoint(3200, 3200, 0)};
        WorldPoint[] near = {new WorldPoint(3206, 3200, 0)};
        int[] idle = {-1};
        FakeClient fc = new FakeClient().level(Skill.MAGIC, 99, 99);
        fc.localPlayer = actor(Player.class, 0, 0, me, idle);
        CombatSpellTracker tracker = new CombatSpellTracker();

        // Two of the same thrall appear at once (a teammate casts too); one walks off with its owner
        WorldPoint[] theirs = {new WorldPoint(3200, 3201, 0)};
        WorldPoint[] ours = {new WorldPoint(3201, 3200, 0)};
        NPC ghost = actor(NPC.class, NpcID.ARCEUUS_THRALL_GHOST_GREATER, 7, ours, idle);
        summon(tracker, fc, actor(NPC.class, NpcID.ARCEUUS_THRALL_GHOST_GREATER, 8, theirs, idle), ghost);
        theirs[0] = new WorldPoint(3240, 3200, 0);
        ticks(tracker, fc, 10);
        Assert.assertFalse("ours is still here", tracker.getCooldown(CombatSpell.RESURRECT_THRALL).isReady());

        // A map load spawns the same thrall again as a new object, a few tiles away in melee range of the boss
        tracker.onNpcDespawned(ghost);
        tracker.onNpcSpawned(actor(NPC.class, NpcID.ARCEUUS_THRALL_GHOST_GREATER, 7, near, idle), (Player) fc.localPlayer);
        ticks(tracker, fc, 10);
        Assert.assertFalse("same thrall after the reload", tracker.getCooldown(CombatSpell.RESURRECT_THRALL).isReady());

        // Never saw it appear: nothing is known, so the game's timer stands
        CombatSpellTracker unseen = new CombatSpellTracker();
        fc.varbit(VarbitID.ARCEUUS_RESURRECTION_ACTIVE, 1);
        ticks(unseen, fc, 20);
        Assert.assertFalse(unseen.getCooldown(CombatSpell.RESURRECT_THRALL).isReady());
    }

    @Test
    public void switchingThrallStyleIsNotARepeatCast()
    {
        FakeClient fc = new FakeClient().level(Skill.MAGIC, 99, 99);
        CombatSpellTracker tracker = new CombatSpellTracker();
        Assert.assertFalse("no thrall seen yet", tracker.isThrallSwitch("Resurrect Greater Zombie"));
        tracker.onChatMessage(fc.client, "You resurrect a greater ghostly thrall.");
        Assert.assertTrue(tracker.isThrallSwitch("Resurrect Greater Zombie"));
        Assert.assertTrue(tracker.isThrallSwitch("Resurrect Superior Skeleton"));
        Assert.assertFalse("same thrall", tracker.isThrallSwitch("Resurrect Greater Ghost"));
        Assert.assertFalse("same style, weaker tier", tracker.isThrallSwitch("Resurrect Lesser Ghost"));
        tracker.startCooldownTimer(CombatSpell.RESURRECT_THRALL, 10);
        Assert.assertFalse("nothing can be cast yet", tracker.isThrallSwitch("Resurrect Greater Zombie"));
    }

    @Test
    public void thrallDurationUsesBoostedMagicAndMasterTier()
    {
        FakeClient fc = new FakeClient().level(Skill.MAGIC, 99, 109);
        CombatSpellTracker tracker = new CombatSpellTracker();

        tracker.onChatMessage(fc.client, "<col=ef0083>You resurrect a greater ghost thrall.</col>");
        // 109 ticks once the varbit turns on, which happens 5 ticks after the message (109 + 5 - 1)
        Assert.assertEquals(113, tracker.getCooldown(CombatSpell.RESURRECT_THRALL).getRemainingTicks());

        // Read from CA_TIER_STATUS_MASTER: twice as long once the Master tier is done
        fc.varbit(VarbitID.CA_TIER_STATUS_MASTER, 2);
        tracker.onChatMessage(fc.client, "You resurrect a lesser zombie thrall.");
        Assert.assertEquals(222, tracker.getCooldown(CombatSpell.RESURRECT_THRALL).getRemainingTicks());
    }

    @Test
    public void thrallEndsWhenActiveVarbitClearsButStaysOnCooldown()
    {
        FakeClient fc = new FakeClient().level(Skill.MAGIC, 99, 99);
        CombatSpellTracker tracker = new CombatSpellTracker();

        fc.varbit(VarbitID.ARCEUUS_RESURRECTION_ACTIVE, 1).varbit(VarbitID.ARCEUUS_RESURRECTION_COOLDOWN, 1);
        tracker.onChatMessage(fc.client, "You resurrect a greater ghost thrall.");
        tracker.onGameTick(fc.client);
        Assert.assertFalse(tracker.getCooldown(CombatSpell.RESURRECT_THRALL).isReady());

        // Thrall dies early (varbit 0) but recast cooldown is still running -> not ready yet
        fc.varbit(VarbitID.ARCEUUS_RESURRECTION_ACTIVE, 0);
        tracker.onGameTick(fc.client);
        Cooldown cd = tracker.getCooldown(CombatSpell.RESURRECT_THRALL);
        Assert.assertFalse(cd.isReady());
        Assert.assertTrue(cd.getRemainingTicks() <= 17);

        fc.varbit(VarbitID.ARCEUUS_RESURRECTION_COOLDOWN, 0);
        tracker.onGameTick(fc.client);
        Assert.assertTrue(tracker.getCooldown(CombatSpell.RESURRECT_THRALL).isReady());
    }

    @Test
    public void aStaleThrallVarbitDoesNotPinTheTimerAtOneTick()
    {
        FakeClient fc = new FakeClient().level(Skill.MAGIC, 99, 99);
        CombatSpellTracker tracker = new CombatSpellTracker();
        tracker.onChatMessage(fc.client, "You resurrect a greater ghost thrall.");
        fc.varbit(VarbitID.ARCEUUS_RESURRECTION_ACTIVE, 1);
        // Teleport / instance change: the varbit never clears, so the countdown runs out with it still on
        for (int i = 0; i < 200; i++)
        {
            tracker.onGameTick(fc.client);
        }
        Assert.assertTrue("ready again instead of stuck at 0.6s", tracker.getCooldown(CombatSpell.RESURRECT_THRALL).isReady());

        // A recast is still picked up from its chat message while the stale varbit reads on
        tracker.onChatMessage(fc.client, "You resurrect a greater ghost thrall.");
        tracker.onGameTick(fc.client);
        Assert.assertFalse(tracker.getCooldown(CombatSpell.RESURRECT_THRALL).isReady());
    }

    @Test
    public void markOfDarknessUsesRealMagicTimesThreeAndPurgingStaff()
    {
        FakeClient fc = new FakeClient().level(Skill.MAGIC, 90, 99);
        CombatSpellTracker tracker = new CombatSpellTracker();

        tracker.onChatMessage(fc.client, "<col=ef0083>You have placed a Mark of Darkness upon yourself.</col>");
        Assert.assertEquals(270, tracker.getCooldown(CombatSpell.MARK_OF_DARKNESS).getRemainingTicks());

        Item staff = new Item(ItemID.PURGING_STAFF, 1);
        ItemContainer worn = (ItemContainer) Proxy.newProxyInstance(
            ItemContainer.class.getClassLoader(),
            new Class<?>[]{ItemContainer.class},
            (p, m, a) -> "getItem".equals(m.getName()) ? staff : FakeClient.defaultValue(m.getReturnType())
        );
        fc.containers.put(InventoryID.WORN, worn);
        tracker.onChatMessage(fc.client, "You have placed a Mark of Darkness upon yourself.");
        Assert.assertEquals(1350, tracker.getCooldown(CombatSpell.MARK_OF_DARKNESS).getRemainingTicks());

        // Mark of Darkness has no varbit: ticking must not clear it (original bug cleared it every tick)
        tracker.onGameTick(fc.client);
        Assert.assertEquals(1349, tracker.getCooldown(CombatSpell.MARK_OF_DARKNESS).getRemainingTicks());

        tracker.onChatMessage(fc.client, "Your Mark of Darkness has faded away.");
        // Only the 10-tick recast cooldown can remain
        Assert.assertTrue(tracker.getCooldown(CombatSpell.MARK_OF_DARKNESS).getRemainingTicks() <= 10);
    }

    @Test
    public void wardAndShadowVeilStartFromTheirRealGameMessages()
    {
        FakeClient fc = new FakeClient().level(Skill.MAGIC, 95, 99);
        CombatSpellTracker tracker = new CombatSpellTracker();

        tracker.onChatMessage(fc.client, "<col=ef0083>Your defence against Arceuus magic has been strengthened.</col>");
        Assert.assertEquals(95, tracker.getCooldown(CombatSpell.WARD_OF_ARCEUUS).getRemainingTicks());

        tracker.onChatMessage(fc.client, "<col=ef0083>Your thieving abilities have been enhanced.</col>");
        Assert.assertEquals(95, tracker.getCooldown(CombatSpell.SHADOW_VEIL).getRemainingTicks());

        // Shadow Veil ends when its active varbit stays 0 past the short grace for a cast message that beats it
        tracker.onGameTick(fc.client);
        Assert.assertFalse(tracker.getCooldown(CombatSpell.SHADOW_VEIL).isReady());
        tracker.onGameTick(fc.client);
        tracker.onGameTick(fc.client);
        Assert.assertTrue(tracker.getCooldown(CombatSpell.SHADOW_VEIL).isReady());
    }

    @Test
    public void cooldownVarbitsDriveDeathChargeCorruptionAndVengeance()
    {
        FakeClient fc = new FakeClient();
        CombatSpellTracker tracker = new CombatSpellTracker();

        fc.varbit(VarbitID.ARCEUUS_DEATH_CHARGE_COOLDOWN, 1)
            .varbit(VarbitID.ARCEUUS_CORRUPTION_COOLDOWN, 1)
            .varbit(VarbitID.VENGEANCE_TIMELIMIT, 1);
        tracker.syncVars(fc.client);
        Assert.assertEquals(100, tracker.getCooldown(CombatSpell.DEATH_CHARGE).getRemainingTicks());
        Assert.assertEquals(50, tracker.getCooldown(CombatSpell.CORRUPTION).getRemainingTicks());
        Assert.assertEquals(50, tracker.getCooldown(CombatSpell.VENGEANCE).getRemainingTicks());
        Assert.assertTrue(tracker.wasCastSinceLogin(CombatSpell.VENGEANCE));

        // Repeated syncs while the varbit stays 1 must not restart the countdown
        tracker.onGameTick(fc.client);
        tracker.syncVars(fc.client);
        Assert.assertEquals(49, tracker.getCooldown(CombatSpell.VENGEANCE).getRemainingTicks());

        // Countdown elapsed but server still reports cooldown: stay not-ready for a few ticks of drift, no restart at 50
        for (int i = 0; i < 51; i++)
        {
            tracker.onGameTick(fc.client);
        }
        Assert.assertEquals(1, tracker.getCooldown(CombatSpell.VENGEANCE).getRemainingTicks());

        // A varbit still on well past the countdown is stale (teleport / instance change): don't pin at 0.6s forever
        for (int i = 0; i < CombatSpellTracker.MAX_OVERDUE_TICKS; i++)
        {
            tracker.onGameTick(fc.client);
        }
        Assert.assertTrue(tracker.getCooldown(CombatSpell.VENGEANCE).isReady());

        fc.varbit(VarbitID.VENGEANCE_TIMELIMIT, 0);
        tracker.onGameTick(fc.client);
        Assert.assertTrue(tracker.getCooldown(CombatSpell.VENGEANCE).isReady());
    }

    @Test
    public void chargeFollowsMageArenaVarp()
    {
        FakeClient fc = new FakeClient().varp(VarPlayerID.MAGEARENA_CHARGE, 300);
        CombatSpellTracker tracker = new CombatSpellTracker();
        tracker.syncVars(fc.client);
        Assert.assertEquals(600, tracker.getCooldown(CombatSpell.CHARGE).getRemainingTicks());
        fc.varp(VarPlayerID.MAGEARENA_CHARGE, 0);
        tracker.syncVars(fc.client);
        Assert.assertTrue(tracker.getCooldown(CombatSpell.CHARGE).isReady());
    }

    @Test
    public void debugTimersNeverWipeRealCooldowns()
    {
        FakeClient fc = new FakeClient().varbit(VarbitID.VENGEANCE_TIMELIMIT, 1);
        CombatSpellTracker tracker = new CombatSpellTracker();
        tracker.syncVars(fc.client);

        tracker.triggerDebugCooldowns();
        Assert.assertFalse(tracker.getCooldown(CombatSpell.CHARGE).isReady());
        tracker.clearDebugCooldowns();
        Assert.assertTrue(tracker.getCooldown(CombatSpell.CHARGE).isReady());
        // The real Vengeance recast cooldown survives turning the debug toggle off
        Assert.assertEquals(50, tracker.getCooldown(CombatSpell.VENGEANCE).getRemainingTicks());

        fc.varbit(VarbitID.VENGEANCE_TIMELIMIT, 0);
        tracker.syncVars(fc.client);
        Assert.assertTrue(tracker.getCooldown(CombatSpell.VENGEANCE).isReady());
    }

    @Test
    public void onlyRemindAfterCastResetsOnLogin()
    {
        CombatSpellTracker tracker = new CombatSpellTracker();
        CombatStateTracker combat = new CombatStateTracker();
        combat.setSimulatedCombat(true);

        Assert.assertFalse("Never cast -> no reminder", tracker.isSpellReadyReminder(CombatSpell.DEATH_CHARGE, combat, com.combatauras.settings.SettingsSnapshot.of(DEFAULTS)));

        tracker.startCooldownTimer(CombatSpell.DEATH_CHARGE, 3);
        Assert.assertFalse(tracker.isSpellReadyReminder(CombatSpell.DEATH_CHARGE, combat, com.combatauras.settings.SettingsSnapshot.of(DEFAULTS)));
        tracker.clearCooldown(CombatSpell.DEATH_CHARGE);
        Assert.assertTrue(tracker.isSpellReadyReminder(CombatSpell.DEATH_CHARGE, combat, com.combatauras.settings.SettingsSnapshot.of(DEFAULTS)));

        tracker.reset();
        Assert.assertFalse("Cast history must clear on login/hop", tracker.isSpellReadyReminder(CombatSpell.DEATH_CHARGE, combat, com.combatauras.settings.SettingsSnapshot.of(DEFAULTS)));
    }

    @Test
    public void thrallCombatStartReminderAndCombatOnlyGate()
    {
        CombatSpellTracker tracker = new CombatSpellTracker();
        CombatStateTracker combat = new CombatStateTracker();
        CombatAurasConfig cfg = new CombatAurasConfig()
        {
            @Override
            public boolean thrallRemindOnCombatStart() { return true; }
        };
        Assert.assertFalse("Out of combat", tracker.isSpellReadyReminder(CombatSpell.RESURRECT_THRALL, combat, com.combatauras.settings.SettingsSnapshot.of(cfg)));
        combat.setSimulatedCombat(true);
        Assert.assertTrue(tracker.isSpellReadyReminder(CombatSpell.RESURRECT_THRALL, combat, com.combatauras.settings.SettingsSnapshot.of(cfg)));
        Assert.assertFalse(tracker.isSpellReadyReminder(CombatSpell.DEATH_CHARGE, combat, com.combatauras.settings.SettingsSnapshot.of(cfg)));
    }

    @Test
    public void deathEndsBuffsButNotCooldowns()
    {
        CombatSpellTracker tracker = new CombatSpellTracker();
        tracker.startActive(CombatSpell.MARK_OF_DARKNESS, 200);
        tracker.startCooldownTimer(CombatSpell.CORRUPTION, 40);
        tracker.onPlayerDeath();
        Assert.assertTrue(tracker.getCooldown(CombatSpell.MARK_OF_DARKNESS).isReady());
        Assert.assertEquals(40, tracker.getCooldown(CombatSpell.CORRUPTION).getRemainingTicks());
    }

    @Test
    public void collectReadySpellsHonoursDebugSpellbookAndEnableFlags()
    {
        CombatSpellTracker tracker = new CombatSpellTracker();
        CombatStateTracker combat = new CombatStateTracker();
        int[] ords = new int[CombatSpell.values().length];
        int[] cols = new int[CombatSpell.values().length];

        CombatAurasConfig debugCfg = new CombatAurasConfig()
        {
            @Override
            public boolean debugSpellVengeance() { return true; }

            @Override
            public boolean spellShadowVeilEnabled() { return false; }
        };
        Assert.assertEquals(1, tracker.collectReadySpells(combat, com.combatauras.settings.SettingsSnapshot.of(debugCfg), 0, false, ords, cols));
        Assert.assertEquals(CombatSpell.VENGEANCE.ordinal(), ords[0]);

        combat.setSimulatedCombat(true);
        tracker.startCooldownTimer(CombatSpell.DEATH_CHARGE, 1);
        tracker.clearCooldown(CombatSpell.DEATH_CHARGE);
        // Only remind on the book the spell can be cast from (Shadow Veil and the thrall's combat-start reminder off,
        // so Death Charge is the only Arceuus spell due)
        CombatAurasConfig noVeil = new CombatAurasConfig()
        {
            @Override
            public boolean spellShadowVeilEnabled() { return false; }

            @Override
            public boolean thrallRemindOnCombatStart() { return false; }
        };
        Assert.assertEquals(0, tracker.collectReadySpells(combat, com.combatauras.settings.SettingsSnapshot.of(noVeil), 2, true, ords, cols));
        Assert.assertEquals(1, tracker.collectReadySpells(combat, com.combatauras.settings.SettingsSnapshot.of(noVeil), 3, true, ords, cols));

        CombatAurasConfig disabled = new CombatAurasConfig()
        {
            @Override
            public boolean spellDeathChargeEnabled() { return false; }

            @Override
            public boolean spellShadowVeilEnabled() { return false; }

            @Override
            public boolean thrallRemindOnCombatStart() { return false; }
        };
        Assert.assertEquals(0, tracker.collectReadySpells(combat, com.combatauras.settings.SettingsSnapshot.of(disabled), 3, true, ords, cols));
    }

    @Test
    public void showerDurationCapAndSessionReset()
    {
        CombatSpellTracker tracker = new CombatSpellTracker();
        long now = 50_000_000_000L;

        com.combatauras.settings.SettingsSnapshot twelve = com.combatauras.settings.SettingsSnapshot.of(DEFAULTS); // thrall reminder duration defaults to 12 s
        com.combatauras.settings.SettingsSnapshot unlimited = com.combatauras.settings.SettingsSnapshot.of(new CombatAurasConfig()
        {
            @Override
            public int spellThrallDurationSeconds() { return 0; }
        });
        Assert.assertTrue(tracker.isWithinShowerDuration(CombatSpell.RESURRECT_THRALL, 1, twelve, now));
        Assert.assertTrue(tracker.isWithinShowerDuration(CombatSpell.RESURRECT_THRALL, 1, twelve, now + 10_000_000_000L));
        Assert.assertFalse(tracker.isWithinShowerDuration(CombatSpell.RESURRECT_THRALL, 1, twelve, now + 13_000_000_000L));
        Assert.assertTrue("New combat session re-arms", tracker.isWithinShowerDuration(CombatSpell.RESURRECT_THRALL, 2, twelve, now + 135_000_000_000L));
        Assert.assertTrue("0 = unlimited", tracker.isWithinShowerDuration(CombatSpell.RESURRECT_THRALL, 2, unlimited, now + 999_000_000_000L));
    }

    @Test
    public void widgetNameMatching()
    {
        Assert.assertTrue(CombatSpell.RESURRECT_THRALL.matchesWidgetName("Resurrect Greater Ghost"));
        Assert.assertTrue(CombatSpell.RESURRECT_THRALL.matchesWidgetName("resurrect lesser skeleton"));
        Assert.assertTrue(CombatSpell.CORRUPTION.matchesWidgetName("Greater Corruption"));
        Assert.assertTrue(CombatSpell.VENGEANCE_OTHER.matchesWidgetName("Vengeance Other"));
        Assert.assertFalse(CombatSpell.VENGEANCE.matchesWidgetName("Vengeance Other"));
        Assert.assertFalse(CombatSpell.VENGEANCE.matchesWidgetName(""));
        Assert.assertFalse(CombatSpell.VENGEANCE.matchesWidgetName(null));
    }
}

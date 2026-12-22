package com.combatauras.tracker;

import com.combatauras.model.CombatSpell;
import com.combatauras.model.Cooldown;
import com.combatauras.settings.SettingsSnapshot;
import java.util.Arrays;
import net.runelite.api.Client;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

/**
 * Tracks combat spells that expire or have recast cooldowns.
 *
 * Each spell has two independent timers: the buff/summon duration and the recast cooldown.
 * The spell is "ready" (and may be reminded) only when both have finished. Where the game
 * exposes a varbit for either state, the varbit is authoritative; chat messages only supply
 * durations the game does not expose (thrall, Mark of Darkness, Ward, Shadow Veil lengths).
 */
@javax.inject.Singleton
public class CombatSpellTracker
{
    private static final int SPELL_COUNT = CombatSpell.values().length;
    private static final CombatSpell[] SPELLS = CombatSpell.values();
    private boolean godCapeWorn = false;

    // Messages as sent by the game (compared after colour tags are stripped)
    static final String MSG_THRALL_START = "You resurrect a ";
    static final String MSG_THRALL_END = " thrall.";
    static final String MSG_MARK_OF_DARKNESS = "You have placed a Mark of Darkness upon yourself.";
    static final String MSG_WARD_OF_ARCEUUS = "Your defence against Arceuus magic has been strengthened.";
    static final String MSG_SHADOW_VEIL = "Your thieving abilities have been enhanced.";

    private final int[] activeTicks = new int[SPELL_COUNT];
    private final int[] activeTotal = new int[SPELL_COUNT];
    private final int[] cooldownTicks = new int[SPELL_COUNT];
    private final int[] cooldownTotal = new int[SPELL_COUNT];
    private final int[] lastCooldownVarbit = new int[SPELL_COUNT];
    private final int[] lastActiveVarbit = new int[SPELL_COUNT];
    // Ticks a chat-started buff survives while its active varbit has not turned on yet
    private final int[] activeGrace = new int[SPELL_COUNT];
    // Ticks our countdown has been at 0 while the game's varbit still reads on. The varbit is trusted for a few
    // ticks of drift, but after teleports, instance changes and region swaps (TFA's Ocellus quadrants) it can stay
    // stale, which used to pin the timer at 0.6s indefinitely
    private final int[] activeOverdue = new int[SPELL_COUNT];
    private final int[] cooldownOverdue = new int[SPELL_COUNT];
    // Whether the active countdown comes from a seen cast (exact); an estimate (missed cast message) defers to the
    // varbit however long it stays on
    private final boolean[] activeExact = new boolean[SPELL_COUNT];
    public static final int MAX_OVERDUE_TICKS = 5;
    private static final int ACTIVE_VARBIT_GRACE_TICKS = 2;
    // The thrall varbit turns on about 5 ticks after the cast message (measured in game by the thrall-in-one
    // plugin), then clears (duration - 1) ticks later; so a thrall lasts duration + 4 ticks from the message
    static final int THRALL_VARBIT_DELAY_TICKS = 5;
    private static final int THRALL_GRACE_TICKS = THRALL_VARBIT_DELAY_TICKS + 3;
    // Duration of the last thrall cast (boosted Magic, doubled with Master CA); 0 = no cast seen
    private int thrallDuration;
    // Spellbook component of the last thrall cast (-1 = none seen); its icon is the one the shower shows,
    // instead of whichever of the nine thrall icons registered last. Kept across logins and hops.
    private int lastThrallComponent = -1;
    // Sprite per thrall icon, same order as RESURRECT_THRALL.getWidgetComponentIds()
    private final int[] thrallSprites = new int[THRALL_COMPONENTS.length];
    private static final int[] THRALL_COMPONENTS = CombatSpell.RESURRECT_THRALL.getWidgetComponentIds();
    private final ThrallPresence thrallPresence = new ThrallPresence();
    private boolean thrallWasLeftBehind = false;
    private boolean hasBookOfTheDead = true;
    private final boolean[] castSinceLogin = new boolean[SPELL_COUNT];
    private final boolean[] debugTimer = new boolean[SPELL_COUNT];
    private final long[] reminderStartNanos = new long[SPELL_COUNT];
    private final Cooldown[] cooldownCache = new Cooldown[SPELL_COUNT];
    private final int[] liveSpriteIds = new int[SPELL_COUNT];
    private final int[] liveWidgetIds = new int[SPELL_COUNT];
    private int lastObservedCombatSession = -1;

    public CombatSpellTracker()
    {
        reset();
    }

    /**
     * Full reset (login screen, hop, plugin start/stop).
     */
    public void reset()
    {
        Arrays.fill(activeTicks, 0);
        Arrays.fill(activeTotal, 0);
        Arrays.fill(cooldownTicks, 0);
        Arrays.fill(cooldownTotal, 0);
        Arrays.fill(lastCooldownVarbit, 0);
        Arrays.fill(lastActiveVarbit, 0);
        Arrays.fill(activeGrace, 0);
        Arrays.fill(activeOverdue, 0);
        Arrays.fill(cooldownOverdue, 0);
        Arrays.fill(activeExact, false);
        thrallDuration = 0;
        thrallPresence.reset();
        thrallWasLeftBehind = false;
        hasBookOfTheDead = true;
        Arrays.fill(castSinceLogin, false);
        Arrays.fill(debugTimer, false);
        Arrays.fill(reminderStartNanos, 0L);
        Arrays.fill(liveWidgetIds, -1);
        Arrays.fill(cooldownCache, Cooldown.READY);
        for (CombatSpell spell : SPELLS)
        {
            liveSpriteIds[spell.ordinal()] = spell.getFallbackSpriteId();
        }
        lastObservedCombatSession = -1;
        godCapeWorn = false;
    }

    /**
     * Whether a VarbitChanged event concerns a variable this tracker reads (VarbitChanged fires for every game var).
     */
    public static boolean isTrackedVar(int varbitId, int varpId)
    {
        if (varpId == VarPlayerID.MAGEARENA_CHARGE)
        {
            return true;
        }
        if (varbitId <= 0)
        {
            return false;
        }
        for (CombatSpell spell : SPELLS)
        {
            if (spell.getActiveVarbitId() == varbitId || spell.getCooldownVarbitId() == varbitId)
            {
                return true;
            }
        }
        return false;
    }

    public void onGameTick(Client client)
    {
        for (int i = 0; i < SPELL_COUNT; i++)
        {
            if (activeTicks[i] > 0)
            {
                activeTicks[i]--;
            }
            if (cooldownTicks[i] > 0)
            {
                cooldownTicks[i]--;
            }
            if (activeGrace[i] > 0)
            {
                activeGrace[i]--;
            }
            if (activeTicks[i] == 0 && lastActiveVarbit[i] != 0)
            {
                activeOverdue[i]++;
            }
            if (cooldownTicks[i] == 0 && lastCooldownVarbit[i] != 0)
            {
                cooldownOverdue[i]++;
            }
        }
        thrallPresence.onGameTick(client.getLocalPlayer());
        syncVars(client);
        if (lastThrallComponent > 0 && liveWidgetIds[CombatSpell.RESURRECT_THRALL.ordinal()] != lastThrallComponent)
        {
            resolveThrallSprite(client);
        }
        for (int i = 0; i < SPELL_COUNT; i++)
        {
            refresh(i);
        }
    }

    /**
     * Re-reads all spell varbits/varps. Cheap (a handful of reads) so it is safe to call on every VarbitChanged.
     */
    public void syncVars(Client client)
    {
        if (client == null)
        {
            return;
        }
        for (CombatSpell spell : SPELLS)
        {
            int idx = spell.ordinal();
            if (debugTimer[idx])
            {
                continue;
            }

            int activeVarbit = spell.getActiveVarbitId();
            if (activeVarbit > 0)
            {
                int value = client.getVarbitValue(activeVarbit);
                int previous = lastActiveVarbit[idx];
                lastActiveVarbit[idx] = value;
                if (value == 0)
                {
                    activeOverdue[idx] = 0;
                    // The cast message can arrive a tick before the varbit: keep a fresh chat timer for a short grace
                    if (previous != 0 || activeGrace[idx] <= 0)
                    {
                        activeTicks[idx] = 0;
                    }
                }
                else if (previous == 0 && spell == CombatSpell.RESURRECT_THRALL && activeTicks[idx] > 0
                    && thrallDuration > 0)
                {
                    // The varbit just turned on for the thrall we saw cast: it ends exactly (duration - 1) ticks from now
                    activeTicks[idx] = Math.max(1, thrallDuration - 1);
                    activeOverdue[idx] = 0;
                    activeExact[idx] = true;
                    activeTotal[idx] = Math.max(activeTotal[idx], activeTicks[idx]);
                    thrallDuration = 0;
                }
                else if (activeTicks[idx] <= 0)
                {
                    if (previous == 0)
                    {
                        // Active but we missed the cast message (e.g. plugin enabled mid-fight):
                        // best-effort duration, counted as one new cast
                        int estimate = spell == CombatSpell.RESURRECT_THRALL
                            ? Math.max(1, thrallDurationTicks(client) - 1)
                            : Math.max(1, spell.getCooldownTicks());
                        activeTicks[idx] = estimate;
                        activeTotal[idx] = estimate;
                        activeOverdue[idx] = 0;
                        activeExact[idx] = false;
                        if (spell == CombatSpell.RESURRECT_THRALL)
                        {
                            thrallPresence.onUnseenCast();
                        }
                        markCast(idx);
                    }
                    else if (!activeExact[idx] || activeOverdue[idx] < MAX_OVERDUE_TICKS)
                    {
                        // Our countdown ran out before the game cleared the varbit: stay "not ready" for a few
                        // ticks of drift, without counting a new cast (that re-armed the reminder every 17 ticks)
                        activeTicks[idx] = 1;
                    }
                }
            }

            int cooldownVarbit = spell.getCooldownVarbitId();
            if (cooldownVarbit > 0)
            {
                int value = client.getVarbitValue(cooldownVarbit);
                if (value == 0)
                {
                    cooldownTicks[idx] = 0;
                    cooldownOverdue[idx] = 0;
                }
                else if (lastCooldownVarbit[idx] == 0)
                {
                    // 0 -> 1 transition: the spell was just cast
                    cooldownTicks[idx] = spell.getCooldownTicks();
                    cooldownTotal[idx] = spell.getCooldownTicks();
                    cooldownOverdue[idx] = 0;
                    markCast(idx);
                }
                else if (cooldownTicks[idx] <= 0 && cooldownOverdue[idx] < MAX_OVERDUE_TICKS)
                {
                    // Our countdown finished before the server cleared the varbit; stay "not ready" until it does
                    cooldownTicks[idx] = 1;
                }
                lastCooldownVarbit[idx] = value;
            }
        }

        // Charge: varp holds remaining duration in 2-tick units
        int chargeIdx = CombatSpell.CHARGE.ordinal();
        if (!debugTimer[chargeIdx])
        {
            int charge = client.getVarpValue(VarPlayerID.MAGEARENA_CHARGE);
            if (charge <= 0)
            {
                activeTicks[chargeIdx] = 0;
            }
            else
            {
                int ticks = charge * 2;
                if (activeTicks[chargeIdx] <= 0)
                {
                    activeTotal[chargeIdx] = ticks;
                    markCast(chargeIdx);
                }
                activeTicks[chargeIdx] = ticks;
                activeTotal[chargeIdx] = Math.max(activeTotal[chargeIdx], ticks);
            }
        }

        for (int i = 0; i < SPELL_COUNT; i++)
        {
            refresh(i);
        }
    }

    public void onChatMessage(Client client, String rawMessage)
    {
        if (rawMessage == null || rawMessage.isEmpty() || client == null)
        {
            return;
        }
        String message = ChatText.clean(rawMessage);

        if (message.startsWith(MSG_THRALL_START) && message.endsWith(MSG_THRALL_END))
        {
            // Counts from the message; re-anchored when the varbit turns on a few ticks later
            int component = thrallComponentFor(message);
            if (component > 0)
            {
                lastThrallComponent = component;
                resolveThrallSprite(client);
            }
            thrallPresence.onCast(thrallSlot(component));
            int duration = thrallDurationTicks(client);
            startActive(CombatSpell.RESURRECT_THRALL, duration + THRALL_VARBIT_DELAY_TICKS - 1);
            thrallDuration = duration;
        }
        else if (message.equals(MSG_MARK_OF_DARKNESS))
        {
            int magic = Math.max(1, client.getRealSkillLevel(Skill.MAGIC));
            int ticks = magic * 3;
            if (isWieldingPurgingStaff(client))
            {
                ticks *= 5;
            }
            startActive(CombatSpell.MARK_OF_DARKNESS, ticks);
            startCooldownTimer(CombatSpell.MARK_OF_DARKNESS, CombatSpell.MARK_OF_DARKNESS.getCooldownTicks());
        }
        else if (message.equals(MSG_WARD_OF_ARCEUUS))
        {
            startActive(CombatSpell.WARD_OF_ARCEUUS, Math.max(1, client.getRealSkillLevel(Skill.MAGIC)));
        }
        else if (message.equals(MSG_SHADOW_VEIL))
        {
            startActive(CombatSpell.SHADOW_VEIL, Math.max(1, client.getRealSkillLevel(Skill.MAGIC)));
        }
        else
        {
            String lower = message.toLowerCase(java.util.Locale.ROOT);
            if (lower.contains("mark of darkness") && lower.contains("faded"))
            {
                activeTicks[CombatSpell.MARK_OF_DARKNESS.ordinal()] = 0;
                refresh(CombatSpell.MARK_OF_DARKNESS.ordinal());
            }
        }
    }

    public void onNpcSpawned(NPC npc, Player local)
    {
        thrallPresence.onNpcSpawned(npc, local);
    }

    public void onNpcDespawned(NPC npc)
    {
        thrallPresence.onNpcDespawned(npc);
    }

    /**
     * Whether casting {@code spellName} would swap a running thrall for another style (say ghost to zombie), which
     * is done on purpose. False for the same style, when the running one is unknown, or while the spells are on
     * their recast cooldown.
     */
    public boolean isThrallSwitch(String spellName)
    {
        int current = thrallSlot(lastThrallComponent);
        int next = thrallSlot(thrallComponentFor(spellName));
        return current >= 0 && next >= 0 && current % 3 != next % 3
            && cooldownTicks[CombatSpell.RESURRECT_THRALL.ordinal()] <= 0;
    }

    /**
     * Starts (or restarts) a spell's buff duration. Public for tests and debug tooling.
     */
    public void startActive(CombatSpell spell, int ticks)
    {
        int idx = spell.ordinal();
        int clamped = Math.max(1, ticks);
        activeTicks[idx] = clamped;
        activeTotal[idx] = clamped;
        activeOverdue[idx] = 0;
        activeExact[idx] = true;
        activeGrace[idx] = spell == CombatSpell.RESURRECT_THRALL ? THRALL_GRACE_TICKS : ACTIVE_VARBIT_GRACE_TICKS;
        if (spell == CombatSpell.RESURRECT_THRALL)
        {
            thrallDuration = 0;
        }
        debugTimer[idx] = false;
        markCast(idx);
        refresh(idx);
    }

    /**
     * Starts (or restarts) a spell's recast cooldown. Public for tests and debug tooling.
     */
    public void startCooldownTimer(CombatSpell spell, int ticks)
    {
        int idx = spell.ordinal();
        int clamped = Math.max(1, ticks);
        cooldownTicks[idx] = clamped;
        cooldownTotal[idx] = clamped;
        cooldownOverdue[idx] = 0;
        markCast(idx);
        refresh(idx);
    }

    /**
     * Starts staggered 9-18s test timers. They are flagged so live varbits do not overwrite them
     * and so clearing them later never wipes real cooldowns.
     */
    public void triggerDebugCooldowns()
    {
        for (int i = 0; i < SPELL_COUNT; i++)
        {
            int ticks = 15 + (i % 4) * 5;
            activeTicks[i] = ticks;
            activeTotal[i] = ticks;
            debugTimer[i] = true;
            markCast(i);
            refresh(i);
        }
    }

    public void clearDebugCooldowns()
    {
        for (int i = 0; i < SPELL_COUNT; i++)
        {
            if (debugTimer[i])
            {
                // Debug timers only ever use the buff slot; real recast cooldowns are left running
                debugTimer[i] = false;
                activeTicks[i] = 0;
                refresh(i);
            }
        }
    }

    /**
     * Buffs and summons end on death; recast cooldowns keep running.
     */
    public void onPlayerDeath()
    {
        thrallPresence.reset();
        for (int i = 0; i < SPELL_COUNT; i++)
        {
            activeTicks[i] = 0;
            refresh(i);
        }
    }

    public void clearCooldown(CombatSpell spell)
    {
        int idx = spell.ordinal();
        activeTicks[idx] = 0;
        cooldownTicks[idx] = 0;
        debugTimer[idx] = false;
        refresh(idx);
    }

    public Cooldown getCooldown(CombatSpell spell)
    {
        return cooldownCache[spell.ordinal()];
    }

    public boolean wasCastSinceLogin(CombatSpell spell)
    {
        return castSinceLogin[spell.ordinal()];
    }

    public void registerWidget(CombatSpell spell, int widgetId, int spriteId)
    {
        if (spell == null)
        {
            return;
        }
        if (spell == CombatSpell.RESURRECT_THRALL)
        {
            int slot = thrallSlot(widgetId);
            if (slot >= 0 && spriteId > 0)
            {
                thrallSprites[slot] = spriteId;
            }
            if (lastThrallComponent > 0 && widgetId != lastThrallComponent)
            {
                // Another thrall's icon: cached above, but the shower keeps the one last cast
                return;
            }
        }
        if (widgetId > 0)
        {
            liveWidgetIds[spell.ordinal()] = widgetId;
        }
        if (spriteId > 0)
        {
            liveSpriteIds[spell.ordinal()] = spriteId;
        }
    }

    public int getResolvedWidgetId(CombatSpell spell)
    {
        return spell != null ? liveWidgetIds[spell.ordinal()] : -1;
    }

    public int getResolvedSpriteId(CombatSpell spell)
    {
        int id = liveSpriteIds[spell.ordinal()];
        return id > 0 ? id : spell.getFallbackSpriteId();
    }

    /**
     * Ready to recast, or within its "warn early" lead of becoming ready.
     */
    public boolean isDue(CombatSpell spell, SettingsSnapshot s)
    {
        Cooldown cd = cooldownCache[spell.ordinal()];
        return cd.isReady() || cd.getRemainingTicks() <= s.spellLeadTicks(spell.ordinal());
    }

    /**
     * True if this spell is enabled, due (ready or within its lead), and passes the context / after-cast filters.
     */
    public boolean isSpellReadyReminder(CombatSpell spell, CombatStateTracker combatState, SettingsSnapshot s)
    {
        int idx = spell.ordinal();
        if (s.spellDebug(idx))
        {
            return true;
        }
        return s.spellsEnabled && s.spellEnabled(idx) && contextAllows(spell, combatState, s)
            && passesAfterCastFilter(spell, s) && isDue(spell, s);
    }

    public boolean isWithinShowerDuration(CombatSpell spell, int combatSessionId, SettingsSnapshot s, long nowNanos)
    {
        int maxSeconds = s.spellDurationSeconds(spell.ordinal());
        if (maxSeconds <= 0)
        {
            return true;
        }
        int idx = spell.ordinal();
        if (combatSessionId != lastObservedCombatSession)
        {
            // A new combat session (after a long enough break) re-arms reminders for every due spell
            lastObservedCombatSession = combatSessionId;
            for (int i = 0; i < SPELL_COUNT; i++)
            {
                if (isDue(SPELLS[i], s))
                {
                    reminderStartNanos[i] = nowNanos;
                }
            }
        }
        if (reminderStartNanos[idx] == 0L)
        {
            reminderStartNanos[idx] = nowNanos;
        }
        return (nowNanos - reminderStartNanos[idx]) <= (maxSeconds * 1_000_000_000L);
    }

    /**
     * Writes every due spell (debug previews first) into pre-allocated arrays. No per-frame allocation.
     *
     * @return number of spells written
     */
    public int collectReadySpells(
        CombatStateTracker combatState,
        SettingsSnapshot s,
        int currentSpellbookVarbit,
        boolean filterBySpellbook,
        int[] outSpellOrdinals,
        int[] outColorsArgb
    )
    {
        int count = 0;
        for (int i = 0; i < SPELL_COUNT; i++)
        {
            CombatSpell spell = SPELLS[i];
            if (s.spellDebug(i))
            {
                outSpellOrdinals[count] = i;
                outColorsArgb[count] = s.spellColor(i);
                count++;
                continue;
            }
            // You can only recast from the matching spellbook, so never remind about another book's spells
            if (filterBySpellbook && spell.getSpellbook().getVarbitValue() != currentSpellbookVarbit)
            {
                continue;
            }
            if (s.spellsEnabled && s.spellEnabled(i) && contextAllows(spell, combatState, s)
                && passesAfterCastFilter(spell, s) && isDue(spell, s))
            {
                outSpellOrdinals[count] = i;
                outColorsArgb[count] = s.spellColor(i);
                count++;
            }
        }
        return count;
    }

    /** Set when the inventory or equipment changes. */
    public void setHasBookOfTheDead(boolean has)
    {
        hasBookOfTheDead = has;
    }

    /** Set each tick from the worn equipment; Charge only matters with a god cape. */
    public void setGodCapeWorn(boolean worn)
    {
        godCapeWorn = worn;
    }

    /**
     * Where a reminder for this spell is useful: Shadow Veil while pickpocketing, Charge with a god cape,
     * everything else in combat (or always, with "Only remind in combat" off).
     */
    public boolean contextAllows(CombatSpell spell, CombatStateTracker combatState, SettingsSnapshot s)
    {
        boolean combatOk = !s.spellOnlyInCombat || combatState.isInCombat();
        switch (spell)
        {
            case SHADOW_VEIL:
                return ReminderPolicy.contextAllows(s.shadowVeilContext, combatState, combatOk);
            case CHARGE:
                return combatOk && (godCapeWorn || !s.chargeNeedsGodCape);
            case RESURRECT_THRALL:
                // Thralls need the Book of the Dead carried or worn; without it a reminder can't be acted on
                return combatOk && hasBookOfTheDead;
            default:
                return combatOk;
        }
    }

    private boolean passesAfterCastFilter(CombatSpell spell, SettingsSnapshot s)
    {
        if (!s.spellOnlyRemindAfterCast || castSinceLogin[spell.ordinal()])
        {
            return true;
        }
        return spell == CombatSpell.RESURRECT_THRALL && s.thrallRemindOnCombatStart;
    }

    private void markCast(int idx)
    {
        castSinceLogin[idx] = true;
        reminderStartNanos[idx] = 0L;
    }

    private void refresh(int idx)
    {
        // A thrall left in another room is as good as gone: only the recast cooldown still counts
        boolean strandedThrall = idx == CombatSpell.RESURRECT_THRALL.ordinal() && !debugTimer[idx] && thrallPresence.isLeftBehind();
        if (idx == CombatSpell.RESURRECT_THRALL.ordinal())
        {
            if (thrallWasLeftBehind && !strandedThrall && activeTicks[idx] > 0)
            {
                // It is with us again: its real expiry is a new event with its own full reminder
                reminderStartNanos[idx] = 0L;
            }
            thrallWasLeftBehind = strandedThrall;
        }
        int active = strandedThrall ? 0 : activeTicks[idx];
        int cd = cooldownTicks[idx];
        if (active <= 0 && cd <= 0)
        {
            // The reminder clock is left alone: if "warn early" already started it, expiry continues the same
            // reminder instead of starting a second one (markCast clears it on the next cast)
            cooldownCache[idx] = Cooldown.READY;
            return;
        }
        if (active >= cd)
        {
            cooldownCache[idx] = Cooldown.active(active, Math.max(active, activeTotal[idx]));
        }
        else
        {
            cooldownCache[idx] = Cooldown.active(cd, Math.max(cd, cooldownTotal[idx]));
        }
    }

    /**
     * A thrall lasts one tick per boosted Magic level (overloads, salts and hearts make it longer),
     * twice that once the Master Combat Achievement rewards are claimed.
     */
    static int thrallDurationTicks(Client client)
    {
        int magic = Math.max(1, client.getBoostedSkillLevel(Skill.MAGIC));
        boolean master = client.getVarbitValue(VarbitID.CA_TIER_STATUS_MASTER) == 2;
        return magic * (master ? 2 : 1);
    }

    /**
     * Maps "You resurrect a greater ghostly thrall." (and the skeletal / zombified, lesser / superior variants)
     * to that spell's spellbook component, or -1 if the wording is not recognised.
     */
    static int thrallComponentFor(String message)
    {
        String lower = message.toLowerCase(java.util.Locale.ROOT);
        int tier = lower.contains("lesser") ? 0 : lower.contains("superior") ? 1 : lower.contains("greater") ? 2 : -1;
        int kind = lower.contains("ghost") ? 0 : lower.contains("skelet") ? 1 : lower.contains("zombi") ? 2 : -1;
        if (tier < 0 || kind < 0)
        {
            return -1;
        }
        // getWidgetComponentIds() order: lesser ghost, skeleton, zombie; superior ...; greater ...
        return THRALL_COMPONENTS[tier * 3 + kind];
    }

    /** Test hook: {@link #thrallComponentFor} lives in this package. */
    public static int thrallComponentForTest(String message)
    {
        return thrallComponentFor(message);
    }

    private static int thrallSlot(int componentId)
    {
        for (int i = 0; i < THRALL_COMPONENTS.length; i++)
        {
            if (THRALL_COMPONENTS[i] == componentId)
            {
                return i;
            }
        }
        return -1;
    }

    /** Points the shower at the last-cast thrall's icon: cached sprite, else read from its (possibly hidden) widget. */
    private void resolveThrallSprite(Client client)
    {
        int slot = thrallSlot(lastThrallComponent);
        if (slot < 0)
        {
            return;
        }
        int sprite = thrallSprites[slot];
        if (sprite <= 0 && client != null)
        {
            net.runelite.api.widgets.Widget w = client.getWidget(lastThrallComponent);
            sprite = w != null ? w.getSpriteId() : -1;
            if (sprite > 0)
            {
                thrallSprites[slot] = sprite;
            }
        }
        int idx = CombatSpell.RESURRECT_THRALL.ordinal();
        liveWidgetIds[idx] = lastThrallComponent;
        if (sprite > 0)
        {
            liveSpriteIds[idx] = sprite;
        }
    }

    private static boolean isWieldingPurgingStaff(Client client)
    {
        ItemContainer worn = client.getItemContainer(InventoryID.WORN);
        if (worn == null)
        {
            return false;
        }
        Item weapon = worn.getItem(EquipmentInventorySlot.WEAPON.getSlotIdx());
        return weapon != null && weapon.getId() == ItemID.PURGING_STAFF;
    }
}

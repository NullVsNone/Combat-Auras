package com.combatauras.tracker;

import com.combatauras.model.Cooldown;
import com.combatauras.model.PotionEffect;
import java.util.EnumMap;
import java.util.EnumSet;
import net.runelite.api.Client;

/**
 * Tracks active potion and raid consumable timers independently of display settings.
 * Varbit-driven effects are re-read every tick, so the game is always the source of truth.
 */
@javax.inject.Singleton
public class PotionTimers
{
    static final String MSG_SILK_DRESSING = "You quickly apply the dressing to your wounds.";
    static final String MSG_BLESSED_CRYSTAL_SCARAB = "You crack the crystal in your hand.";

    private static final class State
    {
        int remainingTicks;
        int totalTicks;
        int lastVarValue;
        boolean usedThisSession;
        boolean debug;
        /** Our tick on which the varbit is next expected to drop by one; -1 while unknown. */
        int nextDropTick = -1;
    }

    /**
     * Effects whose varbit keeps counting down on its own fixed cycle when you re-dose, so a re-dose does not restart
     * the current bucket. Mirrors RuneLite's Timers &amp; Buffs (antifire, super antifire, overload).
     */
    private static final EnumSet<PotionEffect> KEEPS_PHASE_ON_REDOSE = EnumSet.of(
        PotionEffect.ANTIFIRE, PotionEffect.SUPER_ANTIFIRE, PotionEffect.OVERLOAD, PotionEffect.BLIGHTED_OVERLOAD);

    private int tick;

    private final EnumMap<PotionEffect, State> states = new EnumMap<>(PotionEffect.class);

    public PotionTimers()
    {
        for (PotionEffect effect : PotionEffect.values())
        {
            states.put(effect, new State());
        }
    }

    public void reset()
    {
        for (State state : states.values())
        {
            state.remainingTicks = 0;
            state.totalTicks = 0;
            state.lastVarValue = 0;
            state.nextDropTick = -1;
            state.usedThisSession = false;
            state.debug = false;
        }
    }

    /**
     * Death ends every potion effect.
     */
    public void onPlayerDeath()
    {
        for (State state : states.values())
        {
            state.remainingTicks = 0;
            state.lastVarValue = 0;
            state.nextDropTick = -1;
            state.debug = false;
        }
    }

    public void onGameTick(Client client)
    {
        tick++;
        int poisonVarp = client.getVarpValue(PotionEffect.POISON_VARP);
        for (PotionEffect effect : PotionEffect.values())
        {
            State state = states.get(effect);
            if (state.debug)
            {
                tickDown(state);
                continue;
            }

            switch (effect.getSource())
            {
                case VAR_SCALED:
                {
                    int val = maxVarbit(client, effect.getVarbitIds());
                    int gate = effect.getGateVarbitId();
                    if (gate > 0 && client.getVarbitValue(gate) != 1)
                    {
                        val = 0; // stale duration value: effect is not actually running
                    }
                    updateScaled(effect, state, val);
                    break;
                }
                case VAR_FLAG:
                {
                    int val = maxVarbit(client, effect.getVarbitIds());
                    if (val <= 0)
                    {
                        state.remainingTicks = 0;
                    }
                    else if (state.lastVarValue <= 0)
                    {
                        start(state, effect.getStandardTicks());
                    }
                    else
                    {
                        // Keep at least 1 tick while the game still reports the effect
                        state.remainingTicks = Math.max(1, state.remainingTicks - 1);
                    }
                    state.lastVarValue = val;
                    break;
                }
                case POISON_VARP:
                {
                    int ticks = effect.poisonImmunityTicks(poisonVarp);
                    if (ticks <= 0)
                    {
                        state.remainingTicks = 0;
                    }
                    else
                    {
                        if (state.remainingTicks <= 0 || ticks > state.remainingTicks + 30)
                        {
                            state.totalTicks = Math.max(effect.getStandardTicks(), ticks);
                            state.usedThisSession = true;
                        }
                        state.remainingTicks = ticks;
                    }
                    break;
                }
                default:
                    tickDown(state);
                    break;
            }
        }
    }

    /**
     * Coarse varbits (x10..x30 ticks per step) only change every few seconds. We track when the next step is due
     * so the countdown runs every tick, and re-sync to the game each time the varbit actually steps down.
     */
    private void updateScaled(PotionEffect effect, State state, int val)
    {
        int mult = Math.max(1, effect.getTickMultiplier());
        if (val <= 0)
        {
            state.remainingTicks = 0;
            state.nextDropTick = -1;
            state.lastVarValue = 0;
            return;
        }
        if (val > state.lastVarValue)
        {
            // Fresh dose (or first observation)
            boolean running = state.lastVarValue > 0 && state.nextDropTick > tick;
            if (!running || !KEEPS_PHASE_ON_REDOSE.contains(effect))
            {
                state.nextDropTick = tick + mult;
            }
            state.totalTicks = Math.max(effect.getStandardTicks(), val * mult);
            state.usedThisSession = true;
        }
        else if (val < state.lastVarValue || state.nextDropTick < 0)
        {
            // The game just stepped down: this is the true phase of the cycle
            state.nextDropTick = tick + mult;
        }
        // If the step is late (our guess was off), hold one tick short of it until the game catches up
        int untilDrop = Math.max(1, state.nextDropTick - tick);
        state.remainingTicks = untilDrop + (val - 1) * mult;
        state.lastVarValue = val;
    }

    public void onChatMessage(String rawMessage)
    {
        if (rawMessage == null || rawMessage.isEmpty())
        {
            return;
        }
        String message = ChatText.clean(rawMessage);
        if (message.equals(MSG_SILK_DRESSING))
        {
            start(states.get(PotionEffect.SILK_DRESSING), PotionEffect.SILK_DRESSING.getStandardTicks());
        }
        else if (message.equals(MSG_BLESSED_CRYSTAL_SCARAB))
        {
            start(states.get(PotionEffect.BLESSED_CRYSTAL_SCARAB), PotionEffect.BLESSED_CRYSTAL_SCARAB.getStandardTicks());
        }
    }

    public void triggerDebugCooldowns()
    {
        for (State state : states.values())
        {
            start(state, 25);
            state.debug = true;
        }
    }

    /**
     * Clears only the debug timers, leaving real effects untouched.
     */
    public void clearDebugCooldowns()
    {
        for (State state : states.values())
        {
            if (state.debug)
            {
                state.debug = false;
                state.remainingTicks = 0;
                state.lastVarValue = 0;
            state.nextDropTick = -1;
            }
        }
    }

    public Cooldown getCooldown(PotionEffect effect)
    {
        if (effect == null)
        {
            return Cooldown.READY;
        }
        State state = states.get(effect);
        if (state == null || state.remainingTicks <= 0)
        {
            return Cooldown.READY;
        }
        return Cooldown.active(state.remainingTicks, Math.max(state.totalTicks, state.remainingTicks));
    }

    public boolean wasUsedThisSession(PotionEffect effect)
    {
        State state = states.get(effect);
        return state != null && state.usedThisSession;
    }

    private static void start(State state, int ticks)
    {
        state.remainingTicks = ticks;
        state.totalTicks = ticks;
        state.usedThisSession = true;
    }

    private static void tickDown(State state)
    {
        if (state.remainingTicks > 0)
        {
            state.remainingTicks--;
        }
    }

    private static int maxVarbit(Client client, int[] varbitIds)
    {
        int max = 0;
        for (int id : varbitIds)
        {
            max = Math.max(max, client.getVarbitValue(id));
        }
        return max;
    }
}

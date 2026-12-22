package com.combatauras.tracker;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.NpcID;

/**
 * Whether the player's own thrall is still with them. Thralls cannot follow between rooms, or between Ocellus's
 * quadrants in The Fractured Archive, but the game's "thrall active" varbit stays on until the summon runs out.
 * <p>
 * The thrall is recognised as the one of the summoned kind that appears beside the player around the cast. When
 * teammates cast at the same moment several match; all are followed, and ours only counts as left behind once none
 * of them is near, so a teammate's thrall can delay the answer but never cause a false one. Client thread only.
 */
final class ThrallPresence
{
    /** A newly summoned thrall appears within this many tiles of its owner. */
    private static final int CLAIM_DISTANCE = 3;
    /** Ticks after the cast message during which the new thrall may still appear (the varbit takes about 5). */
    private static final int CLAIM_TICKS = CombatSpellTracker.THRALL_VARBIT_DELAY_TICKS + 3;
    /** Further than this it is not with us: one stranded at Ocellus waits 14-18 tiles away (measured by Thrall In One). */
    private static final int NEAR_DISTANCE = 10;
    /** Ticks away before it counts: longer than the 4 ticks between a thrall's attacks, and time to walk back to us. */
    static final int LEFT_BEHIND_TICKS = 5;

    // Kind = tier * 3 + style, the order of CombatSpell.RESURRECT_THRALL's components; second row: impish whistle looks
    private static final int[][] NPC_IDS = {
        {
            NpcID.ARCEUUS_THRALL_GHOST_LESSER, NpcID.ARCEUUS_THRALL_SKELETON_LESSER, NpcID.ARCEUUS_THRALL_ZOMBIE_LESSER,
            NpcID.ARCEUUS_THRALL_GHOST_SUPERIOR, NpcID.ARCEUUS_THRALL_SKELETON_SUPERIOR, NpcID.ARCEUUS_THRALL_ZOMBIE_SUPERIOR,
            NpcID.ARCEUUS_THRALL_GHOST_GREATER, NpcID.ARCEUUS_THRALL_SKELETON_GREATER, NpcID.ARCEUUS_THRALL_ZOMBIE_GREATER
        },
        {
            NpcID.THRALL_IMP_MAGIC_LESSER, NpcID.THRALL_IMP_RANGED_LESSER, NpcID.THRALL_IMP_MELEE_LESSER,
            NpcID.THRALL_IMP_MAGIC_SUPERIOR, NpcID.THRALL_IMP_RANGED_SUPERIOR, NpcID.THRALL_IMP_MELEE_SUPERIOR,
            NpcID.THRALL_IMP_MAGIC_GREATER, NpcID.THRALL_IMP_RANGED_GREATER, NpcID.THRALL_IMP_MELEE_GREATER
        }
    };

    private final List<NPC> mine = new ArrayList<>();
    /** Server index of every thrall in {@link #mine}, to know it again after a map load or a trip out of view. */
    private final Set<Integer> indexes = new HashSet<>();
    /** Thralls that appeared beside us this tick, in case the cast message arrives after its thrall. */
    private final List<NPC> justSpawned = new ArrayList<>();
    private int kind = -1;
    private int claimTicks;
    private int awayTicks;
    /** Whether we ever saw the current thrall; without that nothing can be said about it. */
    private boolean seen;

    void reset()
    {
        mine.clear();
        indexes.clear();
        justSpawned.clear();
        kind = -1;
        claimTicks = 0;
        awayTicks = 0;
        seen = false;
    }

    /** @param thrallKind the summoned kind, or -1 if the message did not say (any thrall then matches) */
    void onCast(int thrallKind)
    {
        mine.clear();
        indexes.clear();
        kind = thrallKind;
        claimTicks = CLAIM_TICKS;
        awayTicks = 0;
        seen = false;
        for (NPC npc : justSpawned)
        {
            claim(npc);
        }
    }

    /** The varbit turned on without a cast message: nothing is known about that thrall (unless we just saw a cast). */
    void onUnseenCast()
    {
        if (claimTicks <= 0)
        {
            reset();
        }
    }

    void onNpcSpawned(NPC npc, Player local)
    {
        if (npc == null || kindOf(npc.getId()) < 0)
        {
            return;
        }
        if (indexes.contains(npc.getIndex()))
        {
            claim(npc);
        }
        else if (distance(npc, local) <= CLAIM_DISTANCE)
        {
            justSpawned.add(npc);
            if (claimTicks > 0)
            {
                claim(npc);
            }
        }
    }

    void onNpcDespawned(NPC npc)
    {
        mine.remove(npc);
        justSpawned.remove(npc);
    }

    void onGameTick(Player local)
    {
        justSpawned.clear();
        claimTicks = Math.max(0, claimTicks - 1);
        if (!seen || local == null)
        {
            return;
        }
        awayTicks = isAnyWithUs(local) ? 0 : awayTicks + 1;
    }

    boolean isLeftBehind()
    {
        return awayTicks >= LEFT_BEHIND_TICKS;
    }

    private boolean isAnyWithUs(Player local)
    {
        for (NPC npc : mine)
        {
            // One attacking from further off (we are at range, it is in melee) is doing its job
            if (npc.getAnimation() != -1 || distance(npc, local) <= NEAR_DISTANCE)
            {
                return true;
            }
        }
        return false;
    }

    private void claim(NPC npc)
    {
        if ((kind < 0 || kindOf(npc.getId()) == kind) && !mine.contains(npc))
        {
            mine.add(npc);
            indexes.add(npc.getIndex());
            seen = true;
        }
    }

    private static int kindOf(int npcId)
    {
        for (int[] ids : NPC_IDS)
        {
            for (int i = 0; i < ids.length; i++)
            {
                if (ids[i] == npcId)
                {
                    return i;
                }
            }
        }
        return -1;
    }

    /** Tiles between them; {@link Integer#MAX_VALUE} on different floors or when either is unknown. */
    private static int distance(NPC npc, Player local)
    {
        WorldPoint a = npc.getWorldLocation();
        WorldPoint b = local != null ? local.getWorldLocation() : null;
        return a == null || b == null ? Integer.MAX_VALUE : a.distanceTo(b);
    }
}

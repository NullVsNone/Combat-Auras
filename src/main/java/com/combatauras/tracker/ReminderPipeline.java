package com.combatauras.tracker;

import com.combatauras.model.BoostPotion;
import com.combatauras.model.PotionEffect;
import com.combatauras.model.ReminderFamily;
import com.combatauras.settings.Settings;
import com.combatauras.settings.SettingsSnapshot;
import java.util.Arrays;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.gameval.InventoryID;

/**
 * Item reminders (heart, timed potions, boosts) in one pass per game tick:
 * <ol>
 *     <li>Expiry latch per effect: a reminder starts only on the tick the effect stops running beyond its
 *     "warn early" lead (so at the lead, or at expiry), lasts its family's duration, and clears when the effect
 *     is re-applied. An unused potion sitting in the inventory never triggers anything.</li>
 *     <li>Inventory scan through the {@link ConsumableCatalog}: one representative item per showing reminder,
 *     with its family colour, for the overlays to draw.</li>
 * </ol>
 * Results are plain arrays the overlays copy from; nothing here allocates per tick.
 */
@Singleton
public class ReminderPipeline
{
    public static final int HEART = 0;
    private static final int EFFECT_BASE = 1;
    private static final int BOOST_BASE = EFFECT_BASE + PotionEffect.values().length;
    private static final int KEY_COUNT = BOOST_BASE + BoostPotion.values().length;
    public static final int MAX_ITEMS = 16;

    private final Client client;
    private final Settings settings;
    private final ConsumableCatalog catalog;
    private final CombatStateTracker combatState;
    private final HeartCooldownTracker heartTracker;
    private final PotionTimers potionTimers;
    private final BoostPotionTimers boostTimers;

    private final boolean[] wasActive = new boolean[KEY_COUNT];
    private final long[] startedNanos = new long[KEY_COUNT];
    private final boolean[] seen = new boolean[KEY_COUNT];
    /** Boost keys whose stat was knocked below its re-dose level by a brew or drain rather than by decay. */
    private final boolean[] drained = new boolean[KEY_COUNT];
    /** Drained boosts whose item is carried but kept off the screen by the "after a brew drain" setting. */
    private final boolean[] quietDrain = new boolean[BoostPotion.values().length];
    private final int[] lastBoosted = new int[net.runelite.api.Skill.values().length];
    private final int[] dropThisTick = new int[net.runelite.api.Skill.values().length];
    /** Ticks per skill in which a sharp fall is a divine potion, overload or salts running out, not a drain. */
    private final int[] snapGrace = new int[net.runelite.api.Skill.values().length];
    private final boolean[] holdRunning = new boolean[PotionEffect.values().length];

    private final int[] itemIds = new int[MAX_ITEMS];
    private final int[] itemColors = new int[MAX_ITEMS];
    private final int[] itemFamilies = new int[MAX_ITEMS];
    private final boolean[] familyLive = new boolean[ReminderFamily.values().length];
    private volatile int itemCount = 0;

    @Inject
    public ReminderPipeline(Client client, Settings settings, ConsumableCatalog catalog, CombatStateTracker combatState,
        HeartCooldownTracker heartTracker, PotionTimers potionTimers, BoostPotionTimers boostTimers)
    {
        this.client = client;
        this.settings = settings;
        this.catalog = catalog;
        this.combatState = combatState;
        this.heartTracker = heartTracker;
        this.potionTimers = potionTimers;
        this.boostTimers = boostTimers;
    }

    public static int key(PotionEffect effect)
    {
        return EFFECT_BASE + effect.ordinal();
    }

    public static int key(BoostPotion boost)
    {
        return BOOST_BASE + boost.ordinal();
    }

    public void reset()
    {
        Arrays.fill(wasActive, false);
        Arrays.fill(startedNanos, 0L);
        Arrays.fill(drained, false);
        Arrays.fill(quietDrain, false);
        Arrays.fill(lastBoosted, 0);
        Arrays.fill(snapGrace, 0);
        Arrays.fill(holdRunning, false);
        Arrays.fill(familyLive, false);
        itemCount = 0;
    }

    /** Game tick (client thread), after the timers have updated. */
    public void update(long nowNanos)
    {
        SettingsSnapshot s = settings.get();
        observe(HEART, ReminderPolicy.activeBeyondLead(heartTracker.getCooldown(), s.familyLeadTicks(ReminderFamily.HEART.ordinal())), nowNanos);
        for (PotionEffect effect : PotionEffect.values())
        {
            observe(key(effect), ReminderPolicy.activeBeyondLead(potionTimers.getCooldown(effect), s.leadTicks(effect)), nowNanos);
        }
        int boostLead = s.familyLeadTicks(ReminderFamily.BOOST.ordinal());
        trackDrops();
        trackSnaps();
        for (BoostPotion boost : BoostPotion.values())
        {
            int key = key(boost);
            boolean active = ReminderPolicy.activeBeyondLead(
                ItemCooldowns.boostCooldown(boost, s, client, potionTimers, boostTimers), boostLead);
            if (active && !wasActive[key])
            {
                clearDivinesCoveredBy(boost);
            }
            if (active)
            {
                drained[key] = false;
            }
            else if (wasActive[key])
            {
                drained[key] = droppedSharply(boost);
            }
            observe(key, active, nowNanos);
        }
        collectItems(s, nowNanos);
    }

    /** Boost decay takes one level per step, so a fall of two or more in one tick is a brew or other drain. */
    private static final int DRAIN_DROP = 2;

    private void trackDrops()
    {
        for (net.runelite.api.Skill skill : COMBAT_SKILLS)
        {
            int i = skill.ordinal();
            int boosted = client.getBoostedSkillLevel(skill);
            dropThisTick[i] = lastBoosted[i] > 0 ? lastBoosted[i] - boosted : 0;
            lastBoosted[i] = boosted;
        }
    }

    /**
     * Divine potions, overloads and smelling salts hold a stat up and drop it straight to base when they end. The
     * stat and the timer can change a tick apart, so the last tick and the one after the end both count.
     */
    private void trackSnaps()
    {
        for (int i = 0; i < snapGrace.length; i++)
        {
            snapGrace[i] = Math.max(0, snapGrace[i] - 1);
        }
        for (PotionEffect effect : PotionEffect.values())
        {
            boolean raidBoost = effect.getFamily() == com.combatauras.model.PotionFamily.RAID_BOOST;
            if (!raidBoost && !effect.isDivine())
            {
                continue;
            }
            com.combatauras.model.Cooldown cd = potionTimers.getCooldown(effect);
            int left = cd == null || cd.isReady() ? 0 : cd.getRemainingTicks();
            boolean ended = left == 0 && holdRunning[effect.ordinal()];
            holdRunning[effect.ordinal()] = left > 0;
            if (left == 1 || ended)
            {
                for (net.runelite.api.Skill skill : raidBoost ? COMBAT_SKILLS : effect.getDivineSkills())
                {
                    snapGrace[skill.ordinal()] = 2;
                }
            }
        }
    }

    private boolean droppedSharply(BoostPotion boost)
    {
        for (net.runelite.api.Skill skill : boost.getSkills())
        {
            if (dropThisTick[skill.ordinal()] >= DRAIN_DROP && snapGrace[skill.ordinal()] == 0)
            {
                return true;
            }
        }
        return false;
    }

    /** Whether this boost's re-dose reminder was set off by a brew or drain rather than decay. */
    public boolean isDrained(BoostPotion boost)
    {
        return boost != null && drained[key(boost)];
    }

    private static final net.runelite.api.Skill[] COMBAT_SKILLS = {net.runelite.api.Skill.ATTACK,
        net.runelite.api.Skill.STRENGTH, net.runelite.api.Skill.DEFENCE, net.runelite.api.Skill.RANGED,
        net.runelite.api.Skill.MAGIC};

    /**
     * Records this tick's state for one key.
     *
     * @param active whether the effect is still running beyond its lead
     */
    public void observe(int key, boolean active, long nowNanos)
    {
        if (active)
        {
            startedNanos[key] = 0L;
        }
        else if (wasActive[key])
        {
            startedNanos[key] = nowNanos;
        }
        wasActive[key] = active;
    }

    /**
     * A divine's expiry reminder asks for its stat to be boosted again. Boost reminders follow the stat itself, but a
     * divine's follows its own varbit, so re-potting the stat with a regular potion would otherwise leave it up.
     */
    private void clearDivinesCoveredBy(BoostPotion boost)
    {
        for (PotionEffect effect : PotionEffect.values())
        {
            if (effect.isDivine() && ItemCooldowns.overlaps(boost, effect))
            {
                startedNanos[key(effect)] = 0L;
            }
        }
    }

    public boolean isShowing(int key, int durationSeconds, long nowNanos)
    {
        return ReminderPolicy.withinDuration(startedNanos[key], durationSeconds, nowNanos);
    }

    private void collectItems(SettingsSnapshot s, long nowNanos)
    {
        Arrays.fill(familyLive, false);
        Arrays.fill(seen, false);
        Arrays.fill(quietDrain, false);
        int count = 0;
        ItemContainer inv = client.getItemContainer(InventoryID.INV);
        if (inv != null)
        {
            boolean heartOk = allowed(s, ReminderFamily.HEART);
            boolean potionOk = allowed(s, ReminderFamily.POTION);
            boolean boostOk = allowed(s, ReminderFamily.BOOST);
            for (Item item : inv.getItems())
            {
                if (count >= MAX_ITEMS)
                {
                    break;
                }
                if (item == null || item.getId() <= 0)
                {
                    continue;
                }
                ConsumableCatalog.Entry entry = catalog.get(item.getId());
                ReminderFamily family;
                int key;
                if (entry.heart && heartOk)
                {
                    family = ReminderFamily.HEART;
                    key = HEART;
                }
                else if (entry.effect != null && potionOk && s.potionRemind(entry.effect.ordinal())
                    && !isImmunity(entry.effect))
                {
                    family = ReminderFamily.POTION;
                    key = key(entry.effect);
                }
                else if (entry.boost != null && boostOk)
                {
                    if (drained[key(entry.boost)] && s.boostAfterDrain != com.combatauras.model.DrainReminder.FULL)
                    {
                        quietDrain[entry.boost.ordinal()] = isShowing(key(entry.boost),
                            s.familyDurationSeconds(ReminderFamily.BOOST.ordinal()), nowNanos);
                        continue;
                    }
                    family = ReminderFamily.BOOST;
                    key = key(entry.boost);
                }
                else
                {
                    continue;
                }
                if (seen[key] || !isShowing(key, s.familyDurationSeconds(family.ordinal()), nowNanos))
                {
                    continue;
                }
                seen[key] = true;
                itemIds[count] = item.getId();
                itemColors[count] = s.familyColor(family.ordinal());
                itemFamilies[count] = family.ordinal();
                familyLive[family.ordinal()] = true;
                count++;
            }
        }
        itemCount = dropBoostsCoveredByDivine(count);
    }

    /**
     * When a divine potion ends, the regular potions for the same stat expire on the same tick. Show only the
     * divine's reminder (one alert, not two competing colours); a boost potion stays if no divine covers it.
     */
    private int dropBoostsCoveredByDivine(int count)
    {
        int kept = 0;
        for (int i = 0; i < count; i++)
        {
            if (itemFamilies[i] == ReminderFamily.BOOST.ordinal() && coveredByShownDivine(catalog.get(itemIds[i]).boost, count))
            {
                continue;
            }
            itemIds[kept] = itemIds[i];
            itemColors[kept] = itemColors[i];
            itemFamilies[kept] = itemFamilies[i];
            kept++;
        }
        if (kept != count)
        {
            Arrays.fill(familyLive, false);
            for (int i = 0; i < kept; i++)
            {
                familyLive[itemFamilies[i]] = true;
            }
        }
        return kept;
    }

    private boolean coveredByShownDivine(BoostPotion boost, int count)
    {
        if (boost == null)
        {
            return false;
        }
        for (int i = 0; i < count; i++)
        {
            if (itemFamilies[i] != ReminderFamily.POTION.ordinal())
            {
                continue;
            }
            PotionEffect effect = catalog.get(itemIds[i]).effect;
            if (effect != null && effect.isDivine() && ItemCooldowns.overlaps(boost, effect))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Antipoison / anti-venom expiry is shown by the Poison / Venom warning (its own section), not as a potion
     * reminder. The item overlays still show the immunity timer.
     */
    public static boolean isImmunity(PotionEffect effect)
    {
        return effect == PotionEffect.ANTIPOISON || effect == PotionEffect.ANTIVENOM;
    }

    /** Whether the immunity of {@code effect} just ended and its Poison / Venom reminder should show. */
    public boolean immunityEnded(PotionEffect effect, SettingsSnapshot s, int durationSeconds, long nowNanos)
    {
        return s.potionRemind(effect.ordinal()) && isShowing(key(effect), durationSeconds, nowNanos);
    }

    private boolean allowed(SettingsSnapshot s, ReminderFamily family)
    {
        int f = family.ordinal();
        return s.familyEnabled(f) && ReminderPolicy.combatGate(s.familyOnlyInCombat(f), combatState);
    }

    public int itemCount()
    {
        return itemCount;
    }

    public int itemId(int i)
    {
        return itemIds[i];
    }

    public int itemColor(int i)
    {
        return itemColors[i];
    }

    /** ReminderFamily ordinal of item {@code i}. */
    public int itemFamily(int i)
    {
        return itemFamilies[i];
    }

    /**
     * Whether a showing expiry reminder already asks for a re-pot of this stat: a divine potion holding it, a boost
     * potion raising it (also one kept quiet after a brew drain), or an overload / smelling salts. Client
     * thread; scans at most {@link #MAX_ITEMS} entries.
     */
    public boolean isRepotShowing(net.runelite.api.Skill skill)
    {
        for (BoostPotion boost : BoostPotion.values())
        {
            if (quietDrain[boost.ordinal()] && contains(boost.getSkills(), skill))
            {
                return true;
            }
        }
        for (int i = 0; i < itemCount; i++)
        {
            ConsumableCatalog.Entry entry = catalog.get(itemIds[i]);
            if (entry.boost != null && contains(entry.boost.getSkills(), skill))
            {
                return true;
            }
            PotionEffect effect = entry.effect;
            if (effect == null)
            {
                continue;
            }
            if (effect == PotionEffect.OVERLOAD || effect == PotionEffect.BLIGHTED_OVERLOAD || effect == PotionEffect.SMELLING_SALTS
                || contains(effect.getDivineSkills(), skill))
            {
                return true;
            }
        }
        return false;
    }

    private static boolean contains(net.runelite.api.Skill[] skills, net.runelite.api.Skill skill)
    {
        for (net.runelite.api.Skill s : skills)
        {
            if (s == skill)
            {
                return true;
            }
        }
        return false;
    }

    public boolean isFamilyLive(ReminderFamily family)
    {
        return familyLive[family.ordinal()];
    }
}

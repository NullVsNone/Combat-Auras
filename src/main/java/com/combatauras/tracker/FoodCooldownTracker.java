package com.combatauras.tracker;

import com.combatauras.model.Cooldown;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;

/**
 * Eat / drink delays, modelled as the game's independent timers (OSRS Wiki, "Food" and "Combo eating"):
 * <ul>
 *     <li>Regular food and barbarian mixes set the food timer (3 ticks).</li>
 *     <li>Combo food (karambwan, halibut, gnome food...) ignores the food timer but sets it, and sets its own
 *     combo timer, so food-then-karambwan works and karambwan-then-food does not.</li>
 *     <li>Potions use a separate potion timer, so a brew fits into a combo eat.</li>
 *     <li>Varlamore hunter meat sets the food timer plus a delayed second heal 7 ticks later.</li>
 * </ul>
 * Items are classified from their real inventory actions, so raw, burnt, uncooked, noted items and furs never
 * match. A lock starts only when the clicked item actually leaves its slot, and clicks the game would ignore
 * (timer still running) are ignored here too, so spam-clicking never extends a lock.
 */
@javax.inject.Singleton
public class FoodCooldownTracker
{
    public enum ConsumableType
    {
        REGULAR_FOOD,
        HUNTER_MEAT,
        POTION,
        MIX,
        COMBO_FOOD
    }

    static final int LOCK_TICKS = 3;
    static final int HUNTER_HEAL_TICKS = 7;
    /** A click not confirmed by an inventory change within this many ticks was rejected by the game. */
    static final int CONFIRM_TICKS = 2;

    /** Combo foods by exact name; every "Premade ..." gnome food is combo food too. */
    private static final Set<String> COMBO_FOODS = new HashSet<>(Arrays.asList(
        "cooked karambwan", "halibut", "smelly kebab", "paddlefish", "toad's legs",
        "toad crunchies", "spicy crunchies", "worm crunchies", "chocchip crunchies",
        "fruit batta", "toad batta", "worm batta", "vegetable batta", "cheese+tom batta",
        "worm hole", "veg ball", "tangled toad's legs", "chocolate bomb"));
    private static final String[] HUNTER_MEATS = {
        "kebbit", "larupia", "graahk", "kyatt", "pyre fox", "antelope"};

    private int tick = 0;
    private int foodUntil = 0;
    private int comboUntil = 0;
    private int potionUntil = 0;
    private int hunterHealAt = 0;

    // One pending click per consumable type: combo eating (hunter meat + karambwan + a potion in one tick) clicks
    // several before the inventory confirms any of them, and one slot would drop all but the last
    private static final int TYPES = ConsumableType.values().length;
    private final boolean[] pending = new boolean[TYPES];
    private final int[] pendingSlot = new int[TYPES];
    private final int[] pendingItemId = new int[TYPES];
    private final boolean[] pendingReusable = new boolean[TYPES];
    private final int[] pendingTick = new int[TYPES];


    public void reset()
    {
        foodUntil = comboUntil = potionUntil = hunterHealAt = 0;
        java.util.Arrays.fill(pending, false);
    }

    public void onGameTick()
    {
        ConsumableType[] types = ConsumableType.values();
        for (int t = 0; t < TYPES; t++)
        {
            if (pending[t] && pendingReusable[t])
            {
                // A reusable item never leaves its slot, so the click counts once the game has processed it (this
                // tick), the same timing an inventory change would have confirmed it on
                start(types[t]);
                pending[t] = false;
            }
        }
        tick++;
        for (int t = 0; t < TYPES; t++)
        {
            if (pending[t] && tick - pendingTick[t] > CONFIRM_TICKS)
            {
                pending[t] = false; // the game rejected the click (e.g. still stunned, menu changed)
            }
        }
    }

    /** Whether the inventory really holds this item in this slot (param0 means something else on other interfaces). */
    public static boolean isInSlot(ItemContainer inventory, int slot, int itemId)
    {
        if (inventory == null || slot < 0)
        {
            return false;
        }
        Item item = inventory.getItem(slot);
        return item != null && item.getId() == itemId;
    }

    /**
     * An Eat / Drink click on an inventory slot. Ignored if the matching timer is still running.
     */
    public void onConsumeClick(int slot, int itemId, ConsumableType type)
    {
        onConsumeClick(slot, itemId, type, false);
    }

    /**
     * @param reusable the item is not used up when eaten (Guthixian root), so no inventory change will confirm it
     */
    public void onConsumeClick(int slot, int itemId, ConsumableType type, boolean reusable)
    {
        if (type == null || slot < 0 || isBlocked(type))
        {
            return;
        }
        int t = type.ordinal();
        pending[t] = true;
        pendingSlot[t] = slot;
        pendingItemId[t] = itemId;
        pendingTick[t] = tick;
        pendingReusable[t] = reusable;
    }

    /**
     * Confirms the pending click once its slot no longer holds the same item (dose drunk, bite eaten, item gone).
     */
    public void onInventoryChanged(ItemContainer inventory)
    {
        if (inventory == null)
        {
            return;
        }
        ConsumableType[] types = ConsumableType.values();
        for (int t = 0; t < TYPES; t++)
        {
            if (!pending[t] || pendingReusable[t])
            {
                continue;
            }
            Item now = inventory.getItem(pendingSlot[t]);
            if (now == null || now.getId() != pendingItemId[t])
            {
                start(types[t]);
                pending[t] = false;
            }
        }
    }

    private boolean isBlocked(ConsumableType type)
    {
        switch (type)
        {
            case POTION:
                return potionUntil > tick;
            case COMBO_FOOD:
                return comboUntil > tick;
            default:
                return foodUntil > tick;
        }
    }

    public void start(ConsumableType type)
    {
        switch (type)
        {
            case REGULAR_FOOD:
            case MIX:
                foodUntil = tick + LOCK_TICKS;
                break;
            case HUNTER_MEAT:
                foodUntil = tick + LOCK_TICKS;
                // The eat is seen before that tick's GameTick advances our counter, so the heal tick is one further
                // on. (The eat lock needs no such step: a click made once it reads ready runs on the next tick.)
                hunterHealAt = tick + 1 + HUNTER_HEAL_TICKS; // a newer hunter meat replaces the pending heal
                break;
            case COMBO_FOOD:
                foodUntil = tick + LOCK_TICKS;
                comboUntil = tick + LOCK_TICKS;
                break;
            case POTION:
                potionUntil = tick + LOCK_TICKS;
                break;
            default:
                break;
        }
    }

    /**
     * Remaining lock for an item of this type, or null when it can be consumed now.
     */
    public Cooldown getCooldown(ConsumableType type)
    {
        if (type == null)
        {
            return null;
        }
        switch (type)
        {
            case POTION:
                return lock(potionUntil, LOCK_TICKS);
            case COMBO_FOOD:
                return lock(comboUntil, LOCK_TICKS);
            default:
                return lock(foodUntil, LOCK_TICKS);
        }
    }

    /**
     * The pending delayed heal of the last Hunter meat eaten (7 ticks), or null. Separate from the eat lock: you can
     * eat again after 3 ticks, so this is shown as its own indicator, never as a lock.
     */
    public Cooldown getHunterHealCooldown()
    {
        return lock(hunterHealAt, HUNTER_HEAL_TICKS);
    }

    private Cooldown lock(int until, int total)
    {
        int remaining = until - tick;
        return remaining > 0 ? Cooldown.active(remaining, total) : null;
    }

    /**
     * Eat / drink timer class from item data; null for anything that cannot be eaten or drunk.
     * Cached per item id by {@link ConsumableCatalog}.
     */
    public static ConsumableType classify(String name, String[] actions, boolean noted)
    {
        if (name == null || noted)
        {
            return null;
        }
        boolean eat = hasAction(actions, "Eat");
        boolean drink = hasAction(actions, "Drink");
        if (!eat && !drink)
        {
            return null; // raw, burnt, uncooked, furs, equipment...
        }
        String lower = name.toLowerCase(Locale.ROOT);
        if (lower.startsWith("premade ") || COMBO_FOODS.contains(lower))
        {
            return ConsumableType.COMBO_FOOD;
        }
        for (String meat : HUNTER_MEATS)
        {
            if (lower.contains(meat))
            {
                return ConsumableType.HUNTER_MEAT;
            }
        }
        boolean dosed = lower.length() > 3 && lower.endsWith(")") && Character.isDigit(lower.charAt(lower.length() - 2));
        if (drink && dosed)
        {
            return lower.contains(" mix(") ? ConsumableType.MIX : ConsumableType.POTION;
        }
        return ConsumableType.REGULAR_FOOD; // fish, pies, cakes, pizzas, wine...
    }

    private static boolean hasAction(String[] actions, String verb)
    {
        if (actions == null)
        {
            return false;
        }
        for (String a : actions)
        {
            if (verb.equals(a))
            {
                return true;
            }
        }
        return false;
    }
}

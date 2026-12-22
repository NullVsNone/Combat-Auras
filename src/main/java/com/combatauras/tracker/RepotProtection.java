package com.combatauras.tracker;

import com.combatauras.config.CombatAurasConfig;
import com.combatauras.model.Cooldown;
import com.combatauras.model.PotionEffect;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.MenuEntry;

/**
 * Deprioritizes left-click Drink / Invigorate / Apply / Crush on items still on cooldown, and on a Menaphite
 * remedy while a divine boost runs. The entry only moves below "Cancel"; right-click always still works.
 */
@Singleton
public class RepotProtection
{
    private final Client client;
    private final CombatAurasConfig config;
    private final ItemCooldowns cooldowns;

    @Inject
    public RepotProtection(Client client, CombatAurasConfig config, ItemCooldowns cooldowns)
    {
        this.client = client;
        this.config = config;
        this.cooldowns = cooldowns;
    }

    /** Call on ClientTick while the menu is closed (before the client sorts it). */
    public void apply()
    {
        if (!config.repotProtectionEnabled())
        {
            return;
        }
        MenuEntry[] entries = client.getMenu().getMenuEntries();
        if (entries == null)
        {
            return;
        }
        for (MenuEntry entry : entries)
        {
            onMenuEntryAdded(entry);
        }
    }

    /**
     * Inventory entries are interface entries, which the client adds after ClientTick, so they are also handled
     * here as they are added (the client sorts the menu after every entry is in).
     */
    public void onMenuEntryAdded(MenuEntry entry)
    {
        if (!config.repotProtectionEnabled() || entry == null || !isDoseOption(ChatText.clean(entry.getOption())))
        {
            return;
        }
        int itemId = entry.getItemId();
        if (itemId <= 0)
        {
            return;
        }
        ConsumableCatalog.Entry item = cooldowns.catalog().get(itemId);
        // Prayer restores (sanfew, super restore, brews...) are drunk for prayer whatever their other timers say.
        // Prayer regeneration and prayer enhance only restore over time, so a second dose while one runs is wasted
        if (item.prayerRestore && item.effect != PotionEffect.PRAYER_REGENERATION && item.effect != PotionEffect.PRAYER_ENHANCE)
        {
            return;
        }
        Cooldown cd = cooldowns.of(itemId);
        // Inside the item's "warn early" window a left-click re-dose is allowed, so you can pre-pot
        if ((cd != null && !cd.isReady() && cd.getRemainingTicks() > cooldowns.leadTicks(itemId))
            || (config.menaphiteDivineGuard() && item.effect == PotionEffect.MENAPHITE_REMEDY
                && cooldowns.isDivineBoostActive()))
        {
            entry.setDeprioritized(true);
        }
    }

    static boolean isDoseOption(String option)
    {
        return "Drink".equals(option) || "Invigorate".equals(option) || "Apply".equals(option) || "Crush".equals(option);
    }
}

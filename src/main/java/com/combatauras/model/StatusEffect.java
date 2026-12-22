package com.combatauras.model;

import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.SpriteID;

/**
 * Continuous screen warnings. Each one carries the icon its shower uses (a sprite or an item, or none);
 * its settings are bound once in settings.Bindings.
 */
public enum StatusEffect
{
    DISEASE(SpriteID.Hitmark._3, -1),
    POISON(SpriteID.Hitmark._2, -1),
    VENOM(-1, ItemID.ANTIVENOM_4), // Anti-venom+(4)
    LOW_PRAYER(SpriteID.Staticons._4, -1),
    LOW_HEALTH(SpriteID.Staticons._6, -1),
    POISON_TICK(-1, -1),
    VENOM_TICK(-1, -1),
    DAMAGE(SpriteID.Hitmark._1, -1),
    FREEZE(SpriteID.Magicon2._9, -1),
    IDLE(SpriteID.LunarMagicOn._37, -1),
    SPEC_READY(SpriteID.SideIcons._0, -1),
    LOW_RUN_ENERGY(SpriteID.OrbIcon._3, -1),
    UNPOTTED(SpriteID.SideIcons._1, -1),
    // Message 1-3: chat-triggered glows (no icon shower)
    MESSAGE_1(-1, -1),
    MESSAGE_2(-1, -1),
    MESSAGE_3(-1, -1);

    private final int showerSpriteId;
    private final int showerItemId;

    StatusEffect(int showerSpriteId, int showerItemId)
    {
        this.showerSpriteId = showerSpriteId;
        this.showerItemId = showerItemId;
    }

    /** Sprite shown in the icon shower, or -1. */
    public int getShowerSpriteId()
    {
        return showerSpriteId;
    }

    /** Item shown in the icon shower, or -1. */
    public int getShowerItemId()
    {
        return showerItemId;
    }
}

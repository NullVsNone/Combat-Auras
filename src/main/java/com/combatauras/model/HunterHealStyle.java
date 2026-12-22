package com.combatauras.model;

/** How Hunter meat's delayed second heal counts down on the item. */
public enum HunterHealStyle
{
    OUTLINE("Draining outline"),
    LATE_OUTLINE("Outline after eat delay"),
    BAR("Shrinking bar");

    private final String label;

    HunterHealStyle(String label)
    {
        this.label = label;
    }

    @Override
    public String toString()
    {
        return label;
    }
}

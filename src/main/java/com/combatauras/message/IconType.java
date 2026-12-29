package com.combatauras.message;

/** What a custom message's icon ID refers to. */
public enum IconType
{
    NONE("None"),
    ITEM("Item ID"),
    SPRITE("Sprite ID");

    private final String label;

    IconType(String label)
    {
        this.label = label;
    }

    @Override
    public String toString()
    {
        return label;
    }
}

package com.combatauras.model;

/** How a boost re-dose reminder shows when the stat was knocked down by a brew or drain rather than decay. */
public enum DrainReminder
{
    FULL("Full reminder"),
    OUTLINE("Inventory outline only"),
    NONE("No reminder");

    private final String label;

    DrainReminder(String label)
    {
        this.label = label;
    }

    @Override
    public String toString()
    {
        return label;
    }
}

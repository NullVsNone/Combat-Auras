package com.combatauras.panel;

import com.combatauras.style.StyleUse;
import com.combatauras.style.VisualStyles;

/** Which visual style each warning, spell and reminder uses: one dropdown each. */
class StyleUsesSection extends EditorSection
{
    /** Never a style's ID. */
    static final int ID = 0;

    StyleUsesSection(StylesPanel panel, VisualStyles styles)
    {
        super(panel, ID);
        for (StyleUse use : StyleUse.values())
        {
            row(use.toString(), "Which style its screen glow and icon shower use.",
                styleBox(styles, styles.styleOf(use), COMBO_BOX_WIDTH - 30, v -> styles.setStyle(use, v)));
        }
        finish(null);
    }

    @Override
    String title()
    {
        return "Style of each warning";
    }
}

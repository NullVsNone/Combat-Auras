package com.combatauras.panel;

import com.combatauras.model.ShowerStartLocation;
import com.combatauras.style.VisualStyle;
import java.util.List;

/** One visual style in the side panel. */
class StyleSection extends EditorSection
{
    private final VisualStyle style;

    StyleSection(VisualStyle style, StylesPanel panel)
    {
        super(panel, style.id);
        this.style = style;

        if (style.isDefault())
        {
            heading("Used unless you pick another");
        }
        else
        {
            below("Name", "What to call this style.", textArea(style.name, (area, text) ->
            {
                style.name = text;
                changed();
                area.setText(style.name); // a blank name falls back to "Style N"
            }));
        }
        row("Glow edge: Top", "Glow along the top edge of the screen.", checkbox(style.top, on -> style.top = on));
        row("Glow edge: Bottom", "Glow along the bottom edge of the screen.", checkbox(style.bottom, on -> style.bottom = on));
        row("Glow edge: Left", "Glow along the left edge of the screen.", checkbox(style.left, on -> style.left = on));
        row("Glow edge: Right", "Glow along the right edge of the screen.", checkbox(style.right, on -> style.right = on));
        row("Effect intensity", "How strong this style's screen glow is, in percent.",
            spinner(style.intensity, 0, 100, v -> style.intensity = v));
        row("Edge depth", "How far the glow reaches in from the edge, in percent.",
            spinner(style.depth, 10, 100, v -> style.depth = v));
        row("Screen tint", "Faint full-screen tint in the glow color, in percent.",
            spinner(style.tint, 0, 100, v -> style.tint = v));
        row("Motion strength", "How much this style's glow breathes and its icons sway, in percent. 0 keeps them still."
                + (style.isDefault() ? " Glows on items and spells follow it too." : ""),
            spinner(style.motion, 0, 100, v -> style.motion = v));
        row("Shower start", "Where this style's icons enter the screen.",
            comboBox(ShowerStartLocation.values(), style.showerStart, COMBO_BOX_WIDTH - 20, v -> style.showerStart = v));
        row("Shower distance", "How far across the screen the icons travel, in percent.",
            spinner(style.showerDistance, 10, 100, v -> style.showerDistance = v));
        row("Shower speed", "How fast the icons move, in percent of normal.",
            spinner(style.showerSpeed, 20, 250, v -> style.showerSpeed = v));
        row("Shower opacity", "How solid the icons are, in percent.",
            spinner(style.showerOpacity, 10, 100, v -> style.showerOpacity = v));
        button("Preview", "Show it for a few seconds (while logged in)", () -> panel.preview(style));
        button("Export", "Copy this style to your clipboard, to share it", () -> panel.export(List.of(style)));
        if (style.isDefault())
        {
            button("Reset", "Back to how it was when you installed the plugin", panel::resetDefault);
        }
        else
        {
            button("Delete", null, () -> panel.delete(style));
        }
        finish(null);
    }

    @Override
    String title()
    {
        return style.name;
    }
}

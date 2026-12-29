package com.combatauras.render;

import com.combatauras.settings.SettingsSnapshot;
import com.combatauras.settings.VisualProfile;
import com.combatauras.model.ShowerStartLocation;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.LinearGradientPaint;
import java.awt.MultipleGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import com.combatauras.model.GlowColorMode;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.runelite.api.Client;
import net.runelite.api.SpritePixels;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.SpriteManager;

/**
 * Procedural screen overlay renderer (edge vignette + icon shower).
 *
 * Performance notes:
 * - The vignette is 4 edge strips + 4 elliptical corners. Gradient paints are cached per (colour, size) and the
 *   animated intensity is applied through a pre-built AlphaComposite LUT, so steady-state frames allocate nothing.
 * - Nothing touches Graphics2D when no warning is active.
 * - Shower icons are scaled once and cached (Resource Pack sprite overrides respected).
 */
@javax.inject.Singleton
public class ProceduralRenderer
{
    private static final int ALPHA_STEPS = 64;
    private static final AlphaComposite[] ALPHA_LUT = new AlphaComposite[ALPHA_STEPS + 1];

    static
    {
        for (int i = 0; i <= ALPHA_STEPS; i++)
        {
            ALPHA_LUT[i] = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, i / (float) ALPHA_STEPS);
        }
    }

    // Unified pre-scaled icon caches (respects Resource Packs)
    private final KeyedCache<BufferedImage> spriteIconCache = new KeyedCache<>(64);
    private final KeyedCache<BufferedImage> itemIconCache = new KeyedCache<>(64);
    private final Map<Integer, Long> missingSpriteRetryNanos = new HashMap<>();
    private int cachedIconSize = 0;
    private long lastGlowFrameNanos = 0L;
    private long lastShowerFrameNanos = 0L;

    // Eased falloff shared by edges and corners: 0 = innermost (clear), 1 = screen edge (full colour)
    private static final float[] GLOW_FRACTIONS = {0f, 0.35f, 0.65f, 0.85f, 1f};
    private static final float[] GLOW_ALPHAS = {0f, 0.07f, 0.28f, 0.60f, 1f};

    /**
     * One visual style's glow this frame (index = SettingsSnapshot.profile). Sized by the number of styles: a frame with
     * several styles active allocates nothing and rebuilds no gradient unless that style's colour or size changed.
     */
    private int slots;
    private float[] slotR = new float[0];
    private float[] slotG = new float[0];
    private float[] slotB = new float[0];
    private float[] slotWeight = new float[0];
    private float[] slotMax = new float[0];
    /** Most this style may show: 1 while anything in it is live, else how far its latest leaving effect has faded. */
    private float[] slotCeiling = new float[0];
    private int[] slotStrongest = new int[0];
    private int[] slotRgb = new int[0];
    private float[] smoothedSlotAlpha = new float[0];
    private GlowPaints[] slotPaints = new GlowPaints[0];
    private final int[] edgeOwner = new int[4];
    private int paintBuilds = 0;

    /** Cached vignette paints of one style, rebuilt only when its colour or geometry changes. */
    private static final class GlowPaints
    {
        int keyRgb = -1;
        int keyW = -1;
        int keyH = -1;
        int keyEdgeW = -1;
        int keyEdgeH = -1;
        final java.awt.Paint[] paints = new java.awt.Paint[8];
        Color tint;
    }

    /** How many times the gradient paints were (re)built; for tests guarding against per-frame rebuilds. */
    public int getPaintBuilds()
    {
        return paintBuilds;
    }

    // Precomputed deterministic shower lanes (zero allocation)
    private final float[] showerPhaseOffset = new float[36];
    private final float[] showerSpeedScale = new float[36];
    /** Where each lane's icon is on its way across: below 0 it has not entered yet, at 1 it is done. */
    private final double[] laneCycle = new double[36];
    /** The effect whose icon each lane carries; it only changes between icons, never while one is on screen. */
    private final long[] laneKey = new long[36];

    public ProceduralRenderer()
    {
        Random rng = new Random(0x5EEDBEEFL);
        for (int i = 0; i < showerPhaseOffset.length; i++)
        {
            showerPhaseOffset[i] = rng.nextFloat();
            showerSpeedScale[i] = 0.85f + rng.nextFloat() * 0.35f;
        }
    }

    public void clearCaches()
    {
        spriteIconCache.clear();
        itemIconCache.clear();
        missingSpriteRetryNanos.clear();
        resetGlow();
        lastGlowFrameNanos = 0L;
        lastShowerFrameNanos = 0L;
        for (GlowPaints gp : slotPaints)
        {
            gp.keyRgb = -1;
        }
    }

    /** Draws every effect's screen glow, then the icon shower of those with an icon. */
    public void render(
        Graphics2D g,
        int width,
        int height,
        long nowNanos,
        SettingsSnapshot config,
        Client client,
        SpriteManager spriteManager,
        ItemManager itemManager,
        ScreenEffects effects
    )
    {
        if (width <= 0 || height <= 0)
        {
            return;
        }

        // Check if anything is active at all before touching Graphics2D
        boolean anyGlow = false;
        boolean anyIcon = false;
        for (int i = 0; i < effects.size(); i++)
        {
            anyGlow |= effects.get(i).glow;
            anyIcon |= effects.get(i).hasIcon();
        }
        if (anyGlow)
        {
            drawAcceleratedEdgeGlow(g, width, height, nowNanos, config, effects);
        }
        else
        {
            resetGlow();
            lastGlowFrameNanos = nowNanos;
        }

        if (anyIcon)
        {
            Composite oldComposite = g.getComposite();
            drawIconShower(g, width, height, nowNanos, config, client, spriteManager, itemManager, effects);
            g.setComposite(oldComposite);
        }
        else
        {
            lastShowerFrameNanos = 0L;
        }
    }

    /** A style was added or deleted. */
    private void resizeSlots(int count)
    {
        slotR = new float[count];
        slotG = new float[count];
        slotB = new float[count];
        slotWeight = new float[count];
        slotMax = new float[count];
        slotCeiling = new float[count];
        slotStrongest = new int[count];
        slotRgb = Arrays.copyOf(slotRgb, count);
        smoothedSlotAlpha = Arrays.copyOf(smoothedSlotAlpha, count);
        slotPaints = Arrays.copyOf(slotPaints, count);
        for (int i = slots; i < count; i++)
        {
            slotRgb[i] = -1;
            slotPaints[i] = new GlowPaints();
        }
        slots = count;
    }

    /** An effect fading away keeps its style's index, which may be gone if that style was just deleted. */
    private int styleOf(ScreenEffects.Effect e)
    {
        return e.style < slots ? e.style : 0;
    }

    private void resetGlow()
    {
        Arrays.fill(smoothedSlotAlpha, 0f);
    }

    private void accumulate(int k, int argb, float colourWeight, float strength)
    {
        slotR[k] += ((argb >>> 16) & 0xFF) * colourWeight;
        slotG[k] += ((argb >>> 8) & 0xFF) * colourWeight;
        slotB[k] += (argb & 0xFF) * colourWeight;
        slotWeight[k] += colourWeight;
        if (strength > slotMax[k])
        {
            slotMax[k] = strength;
            slotStrongest[k] = argb;
        }
    }

    /**
     * Each active visual style gets its own colour and fade. Where styles share an edge, the strongest one owns it,
     * so every edge is filled at most once per frame (the same pixel cost as a single style) and two styles never
     * stack into a double-bright band. The screen tint, if any, is drawn once in the strongest style's colour.
     */
    private void drawAcceleratedEdgeGlow(
        Graphics2D g,
        int width,
        int height,
        long nowNanos,
        SettingsSnapshot config,
        ScreenEffects effects
    )
    {
        if (slots != config.profileCount())
        {
            resizeSlots(config.profileCount());
        }
        Arrays.fill(slotR, 0f);
        Arrays.fill(slotG, 0f);
        Arrays.fill(slotB, 0f);
        Arrays.fill(slotWeight, 0f);
        Arrays.fill(slotMax, 0f);
        Arrays.fill(slotCeiling, 0f);

        for (int i = 0; i < effects.size(); i++)
        {
            ScreenEffects.Effect e = effects.get(i);
            if (!e.glow)
            {
                continue;
            }
            int k = styleOf(e);
            float motion = config.profile(k).motion;
            // Colour mix uses the steady weight; the heartbeat only animates strength, so the blended colour (and the
            // cached gradient paints built from it) stays constant while a warning pulses
            float cw = e.strength * (((e.argb >>> 24) & 0xFF) / 255f) * e.fade();
            float w = cw;
            if (e.pulse > 0f)
            {
                w *= Motion.heartbeat(nowNanos, e.pulse, motion);
            }
            else if (e.breathing)
            {
                w *= Motion.pulse(nowNanos, Motion.SCREEN_PULSE_RATE, 0.72f, motion);
            }
            accumulate(k, e.argb, cw, w);
            slotCeiling[k] = Math.max(slotCeiling[k], e.isLeaving() ? e.fade() : 1f);
        }

        float dtSec = lastGlowFrameNanos == 0L ? 0.08f
            : Math.max(0.001f, Math.min(0.25f, (nowNanos - lastGlowFrameNanos) / 1_000_000_000f));
        lastGlowFrameNanos = nowNanos;
        float blend = 1f - (float) Math.exp(-dtSec * 4.5f);

        int dominant = -1;
        for (int k = 0; k < slots; k++)
        {
            VisualProfile p = config.profile(k);
            float target = 0f;
            if (slotWeight[k] > 0.001f && p.intensity > 0.01f)
            {
                int argb = slotStrongest[k];
                if (config.glowColorMode == GlowColorMode.STRONGEST)
                {
                    slotRgb[k] = argb & 0xFFFFFF;
                }
                else
                {
                    // Quantised to 5 bits per channel (invisible at vignette alpha) so float drift never rebuilds paints
                    int r = Math.min(255, Math.round(slotR[k] / slotWeight[k])) & 0xF8;
                    int gr = Math.min(255, Math.round(slotG[k] / slotWeight[k])) & 0xF8;
                    int b = Math.min(255, Math.round(slotB[k] / slotWeight[k])) & 0xF8;
                    slotRgb[k] = (r << 16) | (gr << 8) | b;
                }
                target = Math.min(0.92f, slotMax[k] * p.intensity);
            }
            else if (slotWeight[k] > 0f)
            {
                // Only fully transparent colours: drop instead of freezing the last alpha
                smoothedSlotAlpha[k] = 0f;
            }
            smoothedSlotAlpha[k] += (target - smoothedSlotAlpha[k]) * blend;
            if (slotWeight[k] > 0f)
            {
                // Smoothing trails behind the target; once everything in this style is fading away, keep it from
                // outlasting the fade (it would otherwise still be visible when the last effect is dropped)
                smoothedSlotAlpha[k] = Math.min(smoothedSlotAlpha[k], slotCeiling[k] * p.intensity);
            }
            if (smoothedSlotAlpha[k] <= 0.005f || slotRgb[k] < 0)
            {
                smoothedSlotAlpha[k] = target <= 0f ? 0f : smoothedSlotAlpha[k];
                continue;
            }
            if (dominant < 0 || smoothedSlotAlpha[k] > smoothedSlotAlpha[dominant])
            {
                dominant = k;
            }
        }
        if (dominant < 0)
        {
            return;
        }

        // Edge ownership: top, bottom, left, right
        for (int e = 0; e < 4; e++)
        {
            int owner = -1;
            float best = 0.005f;
            for (int k = 0; k < slots; k++)
            {
                if (smoothedSlotAlpha[k] > best && slotRgb[k] >= 0 && hasEdge(config.profile(k), e))
                {
                    best = smoothedSlotAlpha[k];
                    owner = k;
                }
            }
            edgeOwner[e] = owner;
        }

        java.awt.Paint oldPaint = g.getPaint();
        Composite oldComposite = g.getComposite();
        for (int k = 0; k < slots; k++)
        {
            boolean top = edgeOwner[0] == k;
            boolean bottom = edgeOwner[1] == k;
            boolean left = edgeOwner[2] == k;
            boolean right = edgeOwner[3] == k;
            if (!top && !bottom && !left && !right)
            {
                continue;
            }
            GlowPaints gp = paintsFor(k, config.profile(k), width, height);
            g.setComposite(quantizedAlpha(smoothedSlotAlpha[k]));
            drawEdges(g, gp.paints, width, height, gp.keyEdgeW, gp.keyEdgeH, top, bottom, left, right);
        }

        VisualProfile dp = config.profile(dominant);
        float tint = dp.tint * 0.22f;
        if (tint > 0.01f)
        {
            GlowPaints gp = paintsFor(dominant, dp, width, height);
            g.setComposite(quantizedAlpha(Math.min(90f / 255f, tint * smoothedSlotAlpha[dominant])));
            g.setColor(gp.tint);
            g.fillRect(0, 0, width, height);
        }

        g.setComposite(oldComposite);
        g.setPaint(oldPaint);
    }

    private static boolean hasEdge(VisualProfile p, int edge)
    {
        switch (edge)
        {
            case 0: return p.top;
            case 1: return p.bottom;
            case 2: return p.left;
            default: return p.right;
        }
    }

    private GlowPaints paintsFor(int k, VisualProfile p, int width, int height)
    {
        float depth = Math.max(0.10f, p.depth) * 0.5f;
        int edgeW = Math.max(12, Math.min(width / 2, Math.round(width * depth)));
        int edgeH = Math.max(12, Math.min(height / 2, Math.round(height * depth)));
        GlowPaints gp = slotPaints[k];
        ensureGlowPaints(gp, slotRgb[k], width, height, edgeW, edgeH);
        return gp;
    }

    /**
     * Edge strips plus corners for any combination of enabled edges. Where both edges of a corner are on, the
     * rounded radial corner joins them; where only one is on, that edge's strip continues straight through the
     * corner (its gradient already spans it), so a single edge never ends in a hard cut. Nothing is drawn for
     * disabled edges, and the cached paints are reused unchanged.
     */
    private static void drawEdges(Graphics2D g, java.awt.Paint[] glowPaints, int width, int height, int edgeW, int edgeH,
        boolean top, boolean bottom, boolean left, boolean right)
    {
        int midW = width - 2 * edgeW;
        int midH = height - 2 * edgeH;
        if (midW > 0)
        {
            if (top)
            {
                g.setPaint(glowPaints[0]);
                g.fillRect(edgeW, 0, midW, edgeH);
            }
            if (bottom)
            {
                g.setPaint(glowPaints[1]);
                g.fillRect(edgeW, height - edgeH, midW, edgeH);
            }
        }
        if (midH > 0)
        {
            if (left)
            {
                g.setPaint(glowPaints[2]);
                g.fillRect(0, edgeH, edgeW, midH);
            }
            if (right)
            {
                g.setPaint(glowPaints[3]);
                g.fillRect(width - edgeW, edgeH, edgeW, midH);
            }
        }
        drawCorner(g, 0, 0, edgeW, edgeH, top, left, glowPaints[4], glowPaints[0], glowPaints[2]);
        drawCorner(g, width - edgeW, 0, edgeW, edgeH, top, right, glowPaints[5], glowPaints[0], glowPaints[3]);
        drawCorner(g, 0, height - edgeH, edgeW, edgeH, bottom, left, glowPaints[6], glowPaints[1], glowPaints[2]);
        drawCorner(g, width - edgeW, height - edgeH, edgeW, edgeH, bottom, right, glowPaints[7], glowPaints[1], glowPaints[3]);
    }

    private static void drawCorner(Graphics2D g, int x, int y, int w, int h, boolean horizontalEdge, boolean verticalEdge,
        java.awt.Paint corner, java.awt.Paint horizontalStrip, java.awt.Paint verticalStrip)
    {
        java.awt.Paint paint = pickCornerPaint(horizontalEdge, verticalEdge, corner, horizontalStrip, verticalStrip);
        if (paint != null)
        {
            g.setPaint(paint);
            g.fillRect(x, y, w, h);
        }
    }

    /** Which paint fills a corner: radial when both edges are on, the single edge's strip, or nothing. */
    public static <P> P pickCornerPaint(boolean horizontalEdge, boolean verticalEdge, P corner, P horizontalStrip, P verticalStrip)
    {
        if (horizontalEdge && verticalEdge)
        {
            return corner;
        }
        if (horizontalEdge)
        {
            return horizontalStrip;
        }
        return verticalEdge ? verticalStrip : null;
    }

    private void ensureGlowPaints(GlowPaints gp, int rgb, int width, int height, int edgeW, int edgeH)
    {
        if (rgb == gp.keyRgb && width == gp.keyW && height == gp.keyH && edgeW == gp.keyEdgeW && edgeH == gp.keyEdgeH)
        {
            return;
        }
        gp.keyRgb = rgb;
        paintBuilds++;
        gp.keyW = width;
        gp.keyH = height;
        gp.keyEdgeW = edgeW;
        gp.keyEdgeH = edgeH;

        Color[] colors = new Color[GLOW_FRACTIONS.length];
        for (int i = 0; i < colors.length; i++)
        {
            colors[i] = new Color((rgb >>> 16) & 0xFF, (rgb >>> 8) & 0xFF, rgb & 0xFF, Math.round(GLOW_ALPHAS[i] * 255f));
        }
        gp.tint = new Color(rgb);
        java.awt.Paint[] glowPaints = gp.paints;

        // Linear edges: start = inner boundary (clear), end = screen edge (full)
        glowPaints[0] = new LinearGradientPaint(new Point2D.Float(0, edgeH), new Point2D.Float(0, 0), GLOW_FRACTIONS, colors);
        glowPaints[1] = new LinearGradientPaint(new Point2D.Float(0, height - edgeH), new Point2D.Float(0, height), GLOW_FRACTIONS, colors);
        glowPaints[2] = new LinearGradientPaint(new Point2D.Float(edgeW, 0), new Point2D.Float(0, 0), GLOW_FRACTIONS, colors);
        glowPaints[3] = new LinearGradientPaint(new Point2D.Float(width - edgeW, 0), new Point2D.Float(width, 0), GLOW_FRACTIONS, colors);

        // Elliptical corners centred on each inner corner; identical falloff so edges and corners meet seamlessly
        glowPaints[4] = cornerPaint(edgeW, edgeH, edgeW, edgeH, colors);
        glowPaints[5] = cornerPaint(width - edgeW, edgeH, edgeW, edgeH, colors);
        glowPaints[6] = cornerPaint(edgeW, height - edgeH, edgeW, edgeH, colors);
        glowPaints[7] = cornerPaint(width - edgeW, height - edgeH, edgeW, edgeH, colors);
    }

    private static java.awt.Paint cornerPaint(float cx, float cy, float rx, float ry, Color[] colors)
    {
        AffineTransform t = new AffineTransform();
        t.translate(cx, cy);
        t.scale(rx, ry);
        return new RadialGradientPaint(
            new Point2D.Float(0f, 0f),
            1f,
            new Point2D.Float(0f, 0f),
            GLOW_FRACTIONS,
            colors,
            MultipleGradientPaint.CycleMethod.NO_CYCLE,
            MultipleGradientPaint.ColorSpaceType.SRGB,
            t
        );
    }

    /**
     * Icons of all effects share one set of lanes. A lane takes its next icon from what is live when the last one
     * has left the screen, so a new reminder joins from the edge and one that ended fades where it is, without
     * other icons changing or jumping.
     */
    private void drawIconShower(
        Graphics2D g,
        int width,
        int height,
        long nowNanos,
        SettingsSnapshot config,
        Client client,
        SpriteManager spriteManager,
        ItemManager itemManager,
        ScreenEffects effects
    )
    {
        // Icon count and size stay shared (one budget, one icon cache); movement and opacity follow each icon's style
        int maxIcons = Math.min(showerPhaseOffset.length, config.showerMaxIcons);
        int iconSize = config.showerIconSize;
        double timeSec = nowNanos / 1_000_000_000.0;
        double dtSec = 0.0;
        if (lastShowerFrameNanos == 0L)
        {
            for (int i = 0; i < laneCycle.length; i++)
            {
                laneCycle[i] = -showerPhaseOffset[i];
                laneKey[i] = ScreenEffects.NO_KEY;
            }
        }
        else
        {
            dtSec = Math.max(0L, nowNanos - lastShowerFrameNanos) / 1_000_000_000.0;
        }
        lastShowerFrameNanos = nowNanos;

        for (int i = 0; i < maxIcons; i++)
        {
            if (laneCycle[i] < 0.0 || laneCycle[i] >= 1.0)
            {
                laneCycle[i] = laneCycle[i] < 0.0 ? laneCycle[i] : laneCycle[i] % 1.0;
                laneKey[i] = pickIcon(effects, i);
            }
            ScreenEffects.Effect e = laneKey[i] == ScreenEffects.NO_KEY ? null : effects.find(laneKey[i]);
            boolean visible = e != null && e.hasIcon();
            VisualProfile p = config.profile(visible && e.style < config.profileCount() ? e.style : 0);
            double cycle = laneCycle[i];
            laneCycle[i] += dtSec * 0.22 * p.showerSpeed * showerSpeedScale[i];
            if (!visible || cycle < 0.0)
            {
                continue;
            }
            float alpha = Math.min(1f, (float) Math.sin(cycle * Math.PI) * p.showerOpacity * e.fade());
            if (alpha <= 0.03f)
            {
                continue;
            }
            BufferedImage icon = e.spriteId > 0
                ? getScaledSpriteIcon(e.spriteId, client, spriteManager, iconSize, nowNanos)
                : getScaledItemIcon(e.itemId, client, itemManager, iconSize);
            float screenFrac = p.showerFraction;
            ShowerStartLocation startLoc = p.showerStart;

            int x;
            int y;
            int sway = (int) Math.round(Math.sin(timeSec * Motion.SWAY_RATE + i) * 8.0 * p.motion);
            if (startLoc == ShowerStartLocation.BOTTOM)
            {
                double travel = height * screenFrac;
                x = Math.round(((i + 0.5f) / maxIcons) * width) - (iconSize / 2) + sway;
                y = height - (int) Math.round(cycle * travel);
            }
            else if (startLoc == ShowerStartLocation.LEFT)
            {
                double travel = width * screenFrac;
                x = (int) Math.round(cycle * travel) - iconSize;
                y = Math.round(((i + 0.5f) / maxIcons) * height) - (iconSize / 2) + sway;
            }
            else if (startLoc == ShowerStartLocation.RIGHT)
            {
                double travel = width * screenFrac;
                x = width - (int) Math.round(cycle * travel);
                y = Math.round(((i + 0.5f) / maxIcons) * height) - (iconSize / 2) + sway;
            }
            else
            {
                double travel = height * screenFrac;
                x = Math.round(((i + 0.5f) / maxIcons) * width) - (iconSize / 2) + sway;
                y = (int) Math.round(cycle * travel) - iconSize;
            }

            g.setComposite(quantizedAlpha(alpha));
            if (icon != null)
            {
                g.drawImage(icon, x, y, null);
            }
            else
            {
                g.setColor(new Color(e.argb, true));
                g.fillOval(x, y, iconSize, iconSize);
                g.setColor(Color.WHITE);
                g.drawOval(x, y, iconSize, iconSize);
            }
        }
    }

    /** The live icon for a lane, spread evenly over all of them; NO_KEY when none is live. */
    private static long pickIcon(ScreenEffects effects, int lane)
    {
        int live = 0;
        for (int i = 0; i < effects.size(); i++)
        {
            live += isLiveIcon(effects.get(i)) ? 1 : 0;
        }
        int nth = live == 0 ? -1 : lane % live;
        for (int i = 0; nth >= 0; i++)
        {
            if (isLiveIcon(effects.get(i)) && nth-- == 0)
            {
                return effects.get(i).key();
            }
        }
        return ScreenEffects.NO_KEY;
    }

    private static boolean isLiveIcon(ScreenEffects.Effect e)
    {
        return e.hasIcon() && !e.isLeaving();
    }

    private BufferedImage getScaledSpriteIcon(int spriteId, Client client, SpriteManager spriteManager, int targetSize, long nowNanos)
    {
        if (cachedIconSize != targetSize)
        {
            cachedIconSize = targetSize;
            spriteIconCache.clear();
            itemIconCache.clear();
        }
        BufferedImage cached = spriteIconCache.get(spriteId);
        if (cached != null)
        {
            return cached;
        }
        if (spriteManager == null || spriteId <= 0 || nowNanos < missingSpriteRetryNanos.getOrDefault(spriteId, 0L))
        {
            return null;
        }
        BufferedImage raw = null;
        if (client != null && client.getSpriteOverrides() != null)
        {
            SpritePixels override = client.getSpriteOverrides().get(spriteId);
            if (override != null)
            {
                raw = override.toBufferedImage();
            }
        }
        if (raw == null && spriteManager != null)
        {
            raw = spriteManager.getSprite(spriteId, 0);
        }
        if (raw == null)
        {
            // Not loaded yet, or a custom message with an ID that does not exist: look again in a second
            missingSpriteRetryNanos.put(spriteId, nowNanos + 1_000_000_000L);
            return null;
        }
        missingSpriteRetryNanos.remove(spriteId);
        BufferedImage scaled = scalePreserveAspect(raw, targetSize);
        spriteIconCache.put(spriteId, scaled);
        return scaled;
    }

    private BufferedImage getScaledItemIcon(int itemId, Client client, ItemManager itemManager, int targetSize)
    {
        if (cachedIconSize != targetSize)
        {
            cachedIconSize = targetSize;
            spriteIconCache.clear();
            itemIconCache.clear();
        }
        BufferedImage cached = itemIconCache.get(itemId);
        if (cached != null)
        {
            return cached;
        }
        // An ID past the end (a custom message's typo) would have ItemManager retry it forever
        if (itemManager == null || itemId <= 0 || (client != null && itemId >= client.getItemCount()))
        {
            return null;
        }
        BufferedImage raw = itemManager.getImage(itemId);
        if (raw == null || !ItemOutlineCache.hasVisiblePixels(raw))
        {
            // ItemManager images load asynchronously; never cache a still-blank placeholder
            return null;
        }
        BufferedImage scaled = scalePreserveAspect(raw, targetSize);
        itemIconCache.put(itemId, scaled);
        return scaled;
    }

    public static BufferedImage scalePreserveAspect(BufferedImage raw, int targetSize)
    {
        int rw = raw.getWidth();
        int rh = raw.getHeight();
        int minX = rw, minY = rh, maxX = -1, maxY = -1;
        for (int y = 0; y < rh; y++)
        {
            for (int x = 0; x < rw; x++)
            {
                if (((raw.getRGB(x, y) >>> 24) & 0xFF) > 20)
                {
                    if (x < minX) minX = x;
                    if (y < minY) minY = y;
                    if (x > maxX) maxX = x;
                    if (y > maxY) maxY = y;
                }
            }
        }
        if (maxX < minX || maxY < minY)
        {
            minX = 0; minY = 0; maxX = rw - 1; maxY = rh - 1;
        }
        int cropW = (maxX - minX) + 1;
        int cropH = (maxY - minY) + 1;
        int inner = Math.max(4, targetSize - 2);

        BufferedImage scaled = new BufferedImage(targetSize, targetSize, BufferedImage.TYPE_INT_ARGB);
        Graphics2D sg = scaled.createGraphics();
        sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        double scale = Math.min((double) inner / cropW, (double) inner / cropH);
        int dw = Math.max(1, (int) Math.round(cropW * scale));
        int dh = Math.max(1, (int) Math.round(cropH * scale));
        int dx = (targetSize - dw) / 2;
        int dy = (targetSize - dh) / 2;
        sg.drawImage(raw, dx, dy, dx + dw, dy + dh, minX, minY, maxX + 1, maxY + 1, null);
        sg.dispose();
        return scaled;
    }

    public static AlphaComposite quantizedAlpha(float alpha)
    {
        int idx = Math.max(0, Math.min(ALPHA_STEPS, Math.round(alpha * ALPHA_STEPS)));
        return ALPHA_LUT[idx];
    }
}

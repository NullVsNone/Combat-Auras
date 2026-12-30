package com.combatauras.overlay;

import com.combatauras.config.CombatAurasConfig;
import com.combatauras.model.CombatSpell;
import com.combatauras.model.Cooldown;
import com.combatauras.model.SpellCooldownDisplayMode;
import com.combatauras.model.BorderStyle;
import com.combatauras.render.CooldownRenderer;
import com.combatauras.render.ItemOutlineCache;
import com.combatauras.render.KeyedCache;
import com.combatauras.render.Motion;
import com.combatauras.settings.Bindings;
import com.combatauras.settings.Settings;
import com.combatauras.settings.SettingsSnapshot;
import com.combatauras.style.StyleUse;
import com.combatauras.tracker.CombatSpellTracker;
import com.combatauras.tracker.CombatStateTracker;
import java.awt.image.BufferedImage;
import net.runelite.client.game.SpriteManager;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.util.Arrays;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.SpritePixels;
import net.runelite.api.widgets.Widget;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.SpriteID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * Overlays combat spells directly in the spellbook (preserving Resource Pack sprites)
 * with remaining recast cooldown time, glows expired/ready spells in the spellbook,
 * and glows the Magic spellbook tab icon with blended active spell colors.
 */
@Singleton
public class SpellCooldownOverlay extends Overlay
{
    private static final CombatSpell[] SPELLS = CombatSpell.values();
    private static final int SPRITE_TAB_MAGIC = SpriteID.SideiconsInterface._6;
    private static final int SPELL_ICON_SIZE = 24;
    private static final int SPRITE_SPEC_ORB = SpriteID.OrbFiller._9;
    private static final int[] SPEC_ORB_COMPONENTS = {
        InterfaceID.Orbs.SPECENERGY_BACKING,
        InterfaceID.OrbsNomap.SPECENERGY_BACKING,
        InterfaceID.OrbsOsm.SPECENERGY_BACKING,
        InterfaceID.OrbsOsmNomap.SPECENERGY_BACKING,
    };
    private static final int[] MAGIC_TAB_COMPONENTS = {
        InterfaceID.Toplevel.STONE6,
        InterfaceID.ToplevelOsrsStretch.STONE6,
        InterfaceID.ToplevelPreEoc.STONE6,
    };

    private final Client client;
    private final CombatAurasConfig config;
    private final Settings settings;
    private final CombatSpellTracker spellTracker;
    private final CombatStateTracker combatState;
    private final SpriteManager spriteManager;
    private final WarningPreview preview;

    private final Arc2D.Float reusableArc = new Arc2D.Float(Arc2D.PIE);
    private Color tabBlend;
    // When each ready-glow appeared (System.nanoTime), for its one-tick fade-in; 0 = not glowing
    private final long[] spellIconSince = new long[CombatSpell.values().length];
    private long tabGlowSince;
    private final int[] readySpellOrdinals = new int[CombatSpell.values().length];
    private final int[] readySpellColors = new int[CombatSpell.values().length];
    private final KeyedCache<BufferedImage> spriteOutlineCache = new KeyedCache<>(128);
    private final KeyedCache<BufferedImage> spriteAuraCache = new KeyedCache<>(128);
    private final KeyedCache<BufferedImage> spriteFillMaskCache = new KeyedCache<>(128);
    private volatile int currentSpellbook = 0;
    private volatile boolean specReadyLive = false;
    private long specReadySinceNanos = 0L;

    @Inject
    public SpellCooldownOverlay(
        Client client,
        CombatAurasConfig config,
        CombatSpellTracker spellTracker,
        CombatStateTracker combatState,
        SpriteManager spriteManager,
        Settings settings,
        WarningPreview preview
    )
    {
        this.client = client;
        this.config = config;
        this.settings = settings;
        this.spellTracker = spellTracker;
        this.combatState = combatState;
        this.spriteManager = spriteManager;
        this.preview = preview;
        setPosition(OverlayPosition.DYNAMIC);
        setLayer(OverlayLayer.ABOVE_WIDGETS);
        setPriority(PRIORITY_HIGH);
    }

    /** Client thread: forget the sampled spec state and glow start times (logout, hop, account switch). */
    public void resetState()
    {
        specReadyLive = false;
        specReadySinceNanos = 0L;
        Arrays.fill(spellIconSince, 0L);
        tabGlowSince = 0L;
    }

    public void updateSpellbook(boolean combatActive)
    {
        this.currentSpellbook = client.getVarbitValue(VarbitID.SPELLBOOK);
        boolean specOk = config.specEnabled() && (!config.specOnlyInCombat() || combatActive);
        boolean ready = specOk && (client.getVarpValue(VarPlayerID.SA_ENERGY) / 10) >= config.specThresholdPercent();
        long now = System.nanoTime();
        if (!ready)
        {
            specReadySinceNanos = 0L;
        }
        else if (specReadySinceNanos == 0L)
        {
            specReadySinceNanos = now;
        }
        int dur = config.specDurationSeconds();
        this.specReadyLive = ready && (dur <= 0 || now - specReadySinceNanos <= dur * 1_000_000_000L);
    }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        if (client.getGameState() != GameState.LOGGED_IN)
        {
            return null;
        }

        long nowNanos = System.nanoTime();
        SettingsSnapshot s = settings.get();
        double pulse = Motion.iconGlow(s.spellGlowAnimation, nowNanos, s.motionStrength);

        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // The spell master switch only governs spell visuals; the spec orb and debug grid have their own toggles.
        // The snapshot already folds "Allow item & spellbook glows" into each glow flag below.

        // 1. Render cooldowns & ready glows over visible spell widgets in the spellbook
        if (!s.spellsEnabled || !renderSpellbookSpells(graphics, pulse, nowNanos))
        {
            Arrays.fill(spellIconSince, 0L); // book closed or spells off: fade in again when next shown
        }

        // 2. Render blended glow on the Magic spellbook tab icon when any spell is expired/ready
        if (!s.spellbookTabGlow || !renderSpellbookTabGlow(graphics, pulse, nowNanos))
        {
            tabGlowSince = 0L;
        }

        // 3. Spec orb glow when Special Attack is ready
        if (s.specOrbGlow && (specReadyLive || preview.current(nowNanos) == StyleUse.SPEC_READY))
        {
            float fade = specReadyLive ? Motion.fadeIn(specReadySinceNanos, nowNanos) : 1f;
            renderSpecOrbGlow(graphics, Motion.iconGlow(s.specOrbAnimation, nowNanos, s.motionStrength), fade);
        }

        // 4. Optional floating Debug Spell Grid preview (works regardless of current spellbook)
        if (s.debugPreviewSpellGrid)
        {
            renderDebugSpellGrid(graphics, pulse);
        }

        return null;
    }

    /** @return false when the spellbook is not on screen */
    private boolean renderSpellbookSpells(Graphics2D g, double pulse, long nowNanos)
    {
        Widget spellbook = client.getWidget(InterfaceID.MagicSpellbook.UNIVERSE);
        if (spellbook == null || spellbook.isHidden())
        {
            return false;
        }

        SettingsSnapshot snap = settings.get();
        StyleUse previewedUse = preview.current(nowNanos);
        for (CombatSpell spell : SPELLS)
        {
            int si = spell.ordinal();
            boolean previewed = Bindings.SPELLS.get(spell).style() == previewedUse;
            if (!snap.spellEnabled(si) && !previewed)
            {
                spellIconSince[si] = 0L;
                continue;
            }
            Cooldown cd = spellTracker.getCooldown(spell);
            boolean glow = snap.spellbookGlow(si)
                && (previewed || spellTracker.isSpellReadyReminder(spell, combatState, snap));
            if (glow && spellIconSince[si] == 0L)
            {
                spellIconSince[si] = nowNanos;
            }
            else if (!glow)
            {
                spellIconSince[si] = 0L;
            }
            if (cd.isReady() && !glow)
            {
                continue;
            }

            // Every icon of the spell (all nine thralls, both corruptions) shares its timer
            for (int componentId : spell.getWidgetComponentIds())
            {
                Widget icon = client.getWidget(componentId);
                if (icon == null || icon.isHidden())
                {
                    continue;
                }
                Rectangle bounds = icon.getBounds();
                if (bounds == null || bounds.width <= 0 || bounds.height <= 0)
                {
                    continue;
                }
                spellTracker.registerWidget(spell, componentId, icon.getSpriteId());
                if (!cd.isReady())
                {
                    drawSpellCooldown(g, bounds, componentId, icon.getSpriteId(), cd);
                }
                // Ready, or within its "warn early" lead: glow (on top of the remaining cooldown fill)
                if (glow)
                {
                    drawIconAuraAndOutline(g, bounds, componentId, icon.getSpriteId(), snap.spellAwtColor(si), pulse,
                        Motion.fadeIn(spellIconSince[si], nowNanos), snap.spellBorder, true);
                }
            }
        }
        return true;
    }

    private void drawSpellCooldown(Graphics2D g, Rectangle bounds, int widgetId, int spriteId, Cooldown cd)
    {
        SettingsSnapshot s = settings.get();
        SpellCooldownDisplayMode mode = s.spellCooldownStyle;
        float frac = cd.getRemainingFraction();

        if (mode == SpellCooldownDisplayMode.RADIAL_AND_TEXT || mode == SpellCooldownDisplayMode.RADIAL_ONLY)
        {
            CooldownRenderer.drawRadial(g, reusableArc, bounds, 2, frac, s.spellCooldownTint);
        }
        else if (mode == SpellCooldownDisplayMode.FILL_AND_TEXT)
        {
            BufferedImage mask = spriteId > 0 ? getSpriteFillMask(widgetId, spriteId, s.spellCooldownTint) : null;
            CooldownRenderer.drawFill(g, bounds, mask, frac, s.spellCooldownTint);
        }

        if (mode != SpellCooldownDisplayMode.RADIAL_ONLY)
        {
            String text = CooldownRenderer.formatTicks(cd.getRemainingTicks());
            CooldownRenderer.drawCenteredText(g, bounds, text, Color.WHITE);
        }
    }

    /** @return false when no tab glow is drawn */
    private boolean renderSpellbookTabGlow(Graphics2D g, double pulse, long nowNanos)
    {
        int spellbook = this.currentSpellbook;
        int count = spellTracker.collectReadySpells(
            combatState, settings.get(), spellbook, true, readySpellOrdinals, readySpellColors
        );
        if (count <= 0)
        {
            return false;
        }

        Widget magicTab = findMagicTabWidget();
        if (magicTab == null || magicTab.isHidden())
        {
            return false;
        }

        Rectangle bounds = magicTab.getBounds();
        if (bounds == null || bounds.width <= 0 || bounds.height <= 0)
        {
            return false;
        }

        // Blend all active ready spell colors together for the spellbook tab icon glow
        int rSum = 0, gSum = 0, bSum = 0, aMax = 0;
        for (int i = 0; i < count; i++)
        {
            int argb = readySpellColors[i];
            rSum += (argb >>> 16) & 0xFF;
            gSum += (argb >>> 8) & 0xFF;
            bSum += argb & 0xFF;
            aMax = Math.max(aMax, (argb >>> 24) & 0xFF);
        }
        int argb = (Math.max(120, aMax) << 24) | ((rSum / count) << 16) | ((gSum / count) << 8) | (bSum / count);
        if (tabBlend == null || tabBlend.getRGB() != argb)
        {
            tabBlend = new Color(argb, true); // only reallocated when the set of ready spells changes
        }
        if (tabGlowSince == 0L)
        {
            tabGlowSince = nowNanos;
        }
        // No widget id: the component is the tab's stone, and Interface Styles / Resource Packs override its sprite
        // with a piece of the frame, which would be outlined instead of the Magic icon
        drawIconAuraAndOutline(g, bounds, -1, SPRITE_TAB_MAGIC, tabBlend, pulse, Motion.fadeIn(tabGlowSince, nowNanos));
        return true;
    }

    private void renderDebugSpellGrid(Graphics2D g, double pulse)
    {
        CombatSpell[] spells = CombatSpell.values();
        int cols = 5;
        int cell = 30;
        int pad = 6;
        int startX = 16;
        int startY = 46;
        int rows = (spells.length + cols - 1) / cols;
        int boxW = cols * (cell + pad) + pad;
        int boxH = rows * (cell + pad) + pad + 16;

        g.setColor(new Color(20, 20, 24, 195));
        g.fillRoundRect(startX, startY, boxW, boxH, 8, 8);
        g.setColor(new Color(90, 90, 105, 200));
        g.drawRoundRect(startX, startY, boxW, boxH, 8, 8);
        g.setColor(Color.WHITE);
        g.drawString("Spell Debug Preview", startX + 8, startY + 13);

        for (int i = 0; i < spells.length; i++)
        {
            CombatSpell spell = spells[i];
            int col = i % cols;
            int row = i / cols;
            int cx = startX + pad + col * (cell + pad);
            int cy = startY + 18 + pad + row * (cell + pad);
            Rectangle r = new Rectangle(cx, cy, cell, cell);

            int wId = spellTracker.getResolvedWidgetId(spell);
            int sId = spellTracker.getResolvedSpriteId(spell);
            BufferedImage icon = resolveSprite(wId, sId);
            if (icon != null)
            {
                int ix = cx + (cell - icon.getWidth()) / 2;
                int iy = cy + (cell - icon.getHeight()) / 2;
                g.drawImage(icon, ix, iy, null);
            }

            Cooldown cd = spellTracker.getCooldown(spell);
            if (cd.isReady())
            {
                long cycleMs = (System.currentTimeMillis() + i * 750L) % 8000L;
                if (cycleMs < 4500L)
                {
                    int remTicks = Math.max(1, (int) Math.ceil((4500L - cycleMs) / 600.0));
                    cd = Cooldown.active(remTicks, 8);
                }
            }
            if (!cd.isReady())
            {
                drawSpellCooldown(g, r, wId, sId, cd);
            }
            else
            {
                drawIconAuraAndOutline(g, r, wId, sId, settings.get().spellAwtColor(spell.ordinal()), pulse, 1f);
            }
        }
    }

    private void renderSpecOrbGlow(Graphics2D g, double pulse, float fade)
    {
        // Target the orb circle itself. The ORB_SPECENERGY container also spans the "100" text beside the orb,
        // which is why centring the glow on it drew the ring off to one side.
        Widget orb = null;
        for (int componentId : SPEC_ORB_COMPONENTS)
        {
            Widget w = client.getWidget(componentId);
            if (w != null && !w.isHidden())
            {
                orb = w;
                break;
            }
        }
        if (orb == null)
        {
            return;
        }
        Rectangle bounds = orb.getBounds();
        if (bounds == null || bounds.width <= 0 || bounds.height <= 0)
        {
            return;
        }
        // Build the outline from the orb's own (possibly resource-pack) sprite so its shape and size match exactly
        int spriteId = orb.getSpriteId() > 0 ? orb.getSpriteId() : SPRITE_SPEC_ORB;
        SettingsSnapshot s = settings.get();
        drawIconAuraAndOutline(g, bounds, orb.getId(), spriteId, s.specColor, pulse, fade, s.specOrbStyle);
    }

    private Widget findMagicTabWidget()
    {
        for (int componentId : MAGIC_TAB_COMPONENTS)
        {
            Widget w = client.getWidget(componentId);
            if (w != null && !w.isHidden())
            {
                return w;
            }
        }
        // Scan modern resizable bottom-line, classic resizable, and fixed mode for the Magic tab
        int[] roots = {InterfaceID.ToplevelPreEoc.CONTROL, InterfaceID.ToplevelOsrsStretch.CONTROL, InterfaceID.Toplevel.UNIVERSE};
        for (int rootId : roots)
        {
            Widget root = client.getWidget(rootId);
            if (root == null || root.isHidden())
            {
                continue;
            }
            Widget found = findMagicWidgetInChildren(root.getStaticChildren());
            if (found != null)
            {
                return found;
            }
            found = findMagicWidgetInChildren(root.getChildren());
            if (found != null)
            {
                return found;
            }
        }
        return null;
    }

    private static Widget findMagicWidgetInChildren(Widget[] children)
    {
        if (children == null)
        {
            return null;
        }
        for (Widget child : children)
        {
            if (child == null || child.isHidden())
            {
                continue;
            }
            String name = child.getName();
            if (name != null && (name.contains("Magic") || name.contains("Spellbook")))
            {
                return child;
            }
            String[] actions = child.getActions();
            if (actions != null)
            {
                for (String act : actions)
                {
                    if ("Magic".equalsIgnoreCase(act))
                    {
                        return child;
                    }
                }
            }
        }
        return null;
    }

    public void clearCache()
    {
        spriteOutlineCache.clear();
        spriteAuraCache.clear();
        spriteFillMaskCache.clear();
    }

    private BufferedImage getSpriteFillMask(int widgetId, int spriteId, Color tint)
    {
        long key = ((((long) (widgetId > 0 ? widgetId : spriteId)) << 32)) | (tint.getRGB() & 0xFFFFFFFFL);
        BufferedImage cached = spriteFillMaskCache.get(key);
        if (cached != null)
        {
            return cached;
        }
        BufferedImage sprite = null;
        if (widgetId > 0 && client.getWidgetSpriteOverrides() != null)
        {
            SpritePixels wOverride = client.getWidgetSpriteOverrides().get(widgetId);
            if (wOverride != null)
            {
                sprite = wOverride.toBufferedImage();
            }
        }
        if (sprite == null && client.getSpriteOverrides() != null)
        {
            SpritePixels override = client.getSpriteOverrides().get(spriteId);
            if (override != null)
            {
                sprite = override.toBufferedImage();
            }
        }
        if (sprite == null)
        {
            sprite = spriteManager.getSprite(spriteId, 0);
        }
        if (sprite == null)
        {
            return null;
        }
        int w = sprite.getWidth();
        int h = sprite.getHeight();
        BufferedImage mask = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int argb = tint.getRGB();
        for (int y = 0; y < h; y++)
        {
            for (int x = 0; x < w; x++)
            {
                if (((sprite.getRGB(x, y) >>> 24) & 0xFF) > 25)
                {
                    mask.setRGB(x, y, argb);
                }
            }
        }
        spriteFillMaskCache.put(key, mask);
        return mask;
    }

    private void drawIconAuraAndOutline(Graphics2D g, Rectangle bounds, int widgetId, int spriteId, Color base, double pulse, float fade)
    {
        drawIconAuraAndOutline(g, bounds, widgetId, spriteId, base, pulse, fade, settings.get().spellBorder);
    }

    private void drawIconAuraAndOutline(Graphics2D g, Rectangle bounds, int widgetId, int spriteId, Color base, double pulse, float fade, BorderStyle style)
    {
        drawIconAuraAndOutline(g, bounds, widgetId, spriteId, base, pulse, fade, style, false);
    }

    /** @param fillsBounds the game stretches this sprite over {@code bounds}, so the glow is stretched with it */
    private void drawIconAuraAndOutline(Graphics2D g, Rectangle bounds, int widgetId, int spriteId, Color base, double pulse, float fade, BorderStyle style, boolean fillsBounds)
    {
        if (style == BorderStyle.NONE)
        {
            return;
        }
        BufferedImage outline = spriteId > 0 && style.usesOutline() ? getSpriteOutline(widgetId, spriteId, base) : null;
        BufferedImage aura = spriteId > 0 && style.usesAura() ? getSpriteAura(widgetId, spriteId, base) : null;
        float scale = 1f;
        if (fillsBounds && (outline != null || aura != null))
        {
            int spriteSize = outline != null
                ? Math.max(outline.getWidth(), outline.getHeight())
                : Math.max(aura.getWidth(), aura.getHeight()) - 2 * ItemOutlineCache.AURA_PAD;
            scale = spellIconScale(bounds.width, spriteSize);
        }
        CooldownRenderer.drawStyledGlow(g, bounds, outline, aura, base, style, pulse, fade, System.nanoTime(), settings.get(), scale);
    }

    /**
     * How much the game enlarges a spell icon: with few spells shown (spellbook filtering) it draws them at 40 px
     * instead of 24. Sprites that are already larger than the small size are drawn as they are.
     */
    public static float spellIconScale(int boundsWidth, int spriteSize)
    {
        return boundsWidth > SPELL_ICON_SIZE && spriteSize <= SPELL_ICON_SIZE ? boundsWidth / (float) SPELL_ICON_SIZE : 1f;
    }

    private BufferedImage resolveSprite(int widgetId, int spriteId)
    {
        BufferedImage sprite = null;
        if (widgetId > 0 && client.getWidgetSpriteOverrides() != null)
        {
            SpritePixels wOverride = client.getWidgetSpriteOverrides().get(widgetId);
            if (wOverride != null)
            {
                sprite = wOverride.toBufferedImage();
            }
        }
        if (sprite == null && client.getSpriteOverrides() != null)
        {
            SpritePixels override = client.getSpriteOverrides().get(spriteId);
            if (override != null)
            {
                sprite = override.toBufferedImage();
            }
        }
        if (sprite == null)
        {
            sprite = spriteManager.getSprite(spriteId, 0);
        }
        return sprite;
    }

    private BufferedImage getSpriteOutline(int widgetId, int spriteId, Color color)
    {
        long key = (((long) (widgetId > 0 ? widgetId : spriteId)) << 32) | (color.getRGB() & 0xFFFFFFFFL);
        BufferedImage cached = spriteOutlineCache.get(key);
        if (cached != null)
        {
            return cached;
        }
        BufferedImage sprite = resolveSprite(widgetId, spriteId);
        if (sprite == null)
        {
            return null;
        }
        BufferedImage outline = ItemOutlineCache.buildOutline(sprite, new Color(color.getRed(), color.getGreen(), color.getBlue(), 215));
        spriteOutlineCache.put(key, outline);
        return outline;
    }

    private BufferedImage getSpriteAura(int widgetId, int spriteId, Color color)
    {
        long key = (((long) (widgetId > 0 ? widgetId : spriteId)) << 32) | (color.getRGB() & 0xFFFFFFFFL);
        BufferedImage cached = spriteAuraCache.get(key);
        if (cached != null)
        {
            return cached;
        }
        BufferedImage sprite = resolveSprite(widgetId, spriteId);
        if (sprite == null)
        {
            return null;
        }
        BufferedImage aura = ItemOutlineCache.buildOutwardAura(sprite, color, ItemOutlineCache.AURA_PAD);
        spriteAuraCache.put(key, aura);
        return aura;
    }
}

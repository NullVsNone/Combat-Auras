package com.combatauras;

import com.combatauras.config.CombatAurasConfig;
import com.combatauras.model.BorderStyle;
import com.combatauras.model.HunterHealStyle;
import com.combatauras.model.CombatSpell;
import com.combatauras.model.Cooldown;
import com.combatauras.model.GlowColorMode;
import com.combatauras.model.ShowerStartLocation;
import com.combatauras.model.StatusEffect;
import com.combatauras.overlay.StatusOverlay;
import com.combatauras.overlay.InventoryCooldownOverlay;
import com.combatauras.overlay.SpellCooldownOverlay;
import com.combatauras.render.CooldownRenderer;
import com.combatauras.render.ItemOutlineCache;
import com.combatauras.render.Motion;
import com.combatauras.render.ProceduralRenderer;
import com.combatauras.settings.SettingsSnapshot;
import com.combatauras.tracker.HeartCooldownTracker;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.runelite.client.config.ConfigSection;
import java.lang.reflect.Field;
import javax.inject.Singleton;
import net.runelite.client.config.ConfigItem;
import org.junit.Assert;
import org.junit.Test;

public class RendererAndConfigTest
{
    @Test
    public void testCooldownMathAndFormatting()
    {
        Cooldown cd = Cooldown.active(50, 100);
        Assert.assertFalse(cd.isReady());
        Assert.assertEquals(0.5f, cd.getRemainingFraction(), 0.001f);
        Assert.assertEquals(30.0f, cd.getRemainingSeconds(), 0.01f);

        Assert.assertEquals("5.4", CooldownRenderer.formatSeconds(5.4f));
        Assert.assertEquals("15", CooldownRenderer.formatSeconds(15.0f));
        Assert.assertEquals("1:05", CooldownRenderer.formatSeconds(65.0f));
        Assert.assertEquals("0.6", CooldownRenderer.formatSeconds(0.6f));
        Assert.assertEquals("10.0", CooldownRenderer.formatSeconds(9.96f));
        Assert.assertEquals("tick labels match the seconds formatter", "5.4", CooldownRenderer.formatTicks(9));
        Assert.assertSame("tick labels are cached", CooldownRenderer.formatTicks(9), CooldownRenderer.formatTicks(9));
        Assert.assertEquals("10:00", CooldownRenderer.formatTicks(1000));
        Assert.assertEquals("beyond the cache still formats", "61:00", CooldownRenderer.formatTicks(6100));

        Assert.assertSame("ready() is a shared instance (no allocation)", Cooldown.READY, Cooldown.ready());
        Assert.assertSame(Cooldown.READY, Cooldown.active(0, 10));
        Assert.assertEquals(0f, Cooldown.READY.getRemainingFraction(), 0.001f);
    }

    private static float[] sev(StatusEffect e, float v)
    {
        float[] s = new float[StatusEffect.values().length];
        s[e.ordinal()] = v;
        return s;
    }

    private static BufferedImage renderGlow(CombatAurasConfig cfg, float[] severities, int[] colors, int frames)
    {
        ProceduralRenderer renderer = new ProceduralRenderer();
        BufferedImage canvas = null;
        long t = 1_000_000_000L;
        for (int i = 0; i < frames; i++)
        {
            canvas = new BufferedImage(400, 300, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = canvas.createGraphics();
            renderer.render(g, 400, 300, t, com.combatauras.settings.SettingsSnapshot.of(cfg), null, null, null, severities, colors,
                0, new int[0], new float[0], new float[0], 0, new int[0], new int[0], 0, new int[0], new int[0]);
            g.dispose();
            t += 50_000_000L;
        }
        return canvas;
    }

    @Test
    public void pulsingLowHealthDoesNotRebuildGradientsEveryFrame()
    {
        float[] sev = new float[StatusEffect.values().length];
        sev[StatusEffect.LOW_HEALTH.ordinal()] = 0.9f;
        sev[StatusEffect.POISON.ordinal()] = 0.6f;
        int[] colors = new int[StatusEffect.values().length];
        colors[StatusEffect.LOW_HEALTH.ordinal()] = 0xD2C3161A;
        colors[StatusEffect.POISON.ordinal()] = 0xC336B23E;
        ProceduralRenderer renderer = new ProceduralRenderer();
        com.combatauras.settings.SettingsSnapshot s = com.combatauras.settings.SettingsSnapshot.of(new CombatAurasConfig() {});
        long t = 1_000_000_000L;
        for (int i = 0; i < 40; i++)
        {
            BufferedImage canvas = new BufferedImage(200, 150, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = canvas.createGraphics();
            renderer.render(g, 200, 150, t, s, null, null, null, sev, colors,
                0, new int[0], new float[0], new float[0], 0, new int[0], new int[0], 0, new int[0], new int[0]);
            g.dispose();
            t += 16_000_000L; // 60 fps across a full heartbeat
        }
        Assert.assertEquals("blended colour is stable while the pulse animates", 1, renderer.getPaintBuilds());
    }

    @Test
    public void transparentColoursFadeTheGlowInsteadOfFreezingIt()
    {
        int[] colors = new int[StatusEffect.values().length];
        colors[StatusEffect.LOW_HEALTH.ordinal()] = 0x00FF0000; // alpha 0
        BufferedImage img = renderGlow(new CombatAurasConfig() {}, sev(StatusEffect.LOW_HEALTH, 1f), colors, 5);
        Assert.assertEquals(0, (img.getRGB(0, 150) >>> 24) & 0xFF);
    }

    @Test
    public void keyedCacheEvictsOnlyTheLeastRecentlyUsedOfAFullSet()
    {
        // Capacity 4 = one set of four ways, so every key competes for the same slots
        com.combatauras.render.KeyedCache<String> cache = new com.combatauras.render.KeyedCache<>(4);
        Assert.assertEquals(4, cache.capacity());
        for (long k = 1; k <= 4; k++)
        {
            cache.put(k, "v" + k);
        }
        cache.get(1); // touch: 2 is now the oldest
        cache.put(5, "v5");
        Assert.assertFalse(cache.contains(2));
        Assert.assertTrue(cache.contains(1) && cache.contains(3) && cache.contains(4) && cache.contains(5));
        Assert.assertEquals("v5", cache.get(5));

        cache.put(9, null);
        Assert.assertTrue("null values are cacheable", cache.contains(9));
        Assert.assertNull(cache.get(9));
        cache.put(5, "again");
        Assert.assertEquals("re-put replaces in place", "again", cache.get(5));

        cache.clear();
        Assert.assertFalse(cache.contains(1));
        Assert.assertEquals(256, new com.combatauras.render.KeyedCache<String>(250).capacity());
    }

    @Test
    public void snapshotInvariantsCoverEveryEnumEntry()
    {
        com.combatauras.settings.SettingsSnapshot s = com.combatauras.settings.SettingsSnapshot.of(new CombatAurasConfig() {});
        for (StatusEffect e : StatusEffect.values())
        {
            Assert.assertNotNull(e.name(), s.statusNotification(e.ordinal()));
        }
        for (CombatSpell spell : CombatSpell.values())
        {
            Assert.assertNotNull(spell.name(), s.spellAwtColor(spell.ordinal()));
            Assert.assertNotNull(spell.name(), s.spellNotification(spell.ordinal()));
        }
        for (com.combatauras.model.ReminderFamily f : com.combatauras.model.ReminderFamily.values())
        {
            Assert.assertNotNull(f.name(), s.familyNotification(f.ordinal()));
        }
        for (com.combatauras.model.PotionEffect e : com.combatauras.model.PotionEffect.values())
        {
            Assert.assertTrue(e.name(), s.potionLeadTicks(e.ordinal()) >= 0);
        }
        // The status overlay's item buffer holds every pipeline reminder plus the debug previews
        Assert.assertTrue(com.combatauras.tracker.ReminderPipeline.MAX_ITEMS >= 2);
    }

    @Test
    public void glowEdgesCanBeAnyCombination()
    {
        int[] colors = new int[StatusEffect.values().length];
        colors[StatusEffect.LOW_HEALTH.ordinal()] = 0xFFFF0000;
        CombatAurasConfig onlyBottom = new CombatAurasConfig()
        {
            @Override
            public boolean glowTop() { return false; }

            @Override
            public boolean glowLeft() { return false; }

            @Override
            public boolean glowRight() { return false; }

            @Override
            public int screenTint() { return 0; }
        };
        BufferedImage img = renderGlow(onlyBottom, sev(StatusEffect.LOW_HEALTH, 1f), colors, 5);
        Assert.assertEquals("top edge off", 0, (img.getRGB(200, 1) >>> 24) & 0xFF);
        Assert.assertEquals("left edge off", 0, (img.getRGB(1, 150) >>> 24) & 0xFF);
        Assert.assertTrue("bottom edge on", ((img.getRGB(200, 298) >>> 24) & 0xFF) > 0);
        Assert.assertTrue("bottom strip runs through the corner (no hard cut)", ((img.getRGB(1, 298) >>> 24) & 0xFF) > 0);
        Assert.assertEquals("top-left corner stays empty", 0, (img.getRGB(1, 1) >>> 24) & 0xFF);

        Assert.assertEquals("both edges: radial corner", "corner",
            com.combatauras.render.ProceduralRenderer.pickCornerPaint(true, true, "corner", "h", "v"));
        Assert.assertEquals("h", com.combatauras.render.ProceduralRenderer.pickCornerPaint(true, false, "corner", "h", "v"));
        Assert.assertEquals("v", com.combatauras.render.ProceduralRenderer.pickCornerPaint(false, true, "corner", "h", "v"));
        Assert.assertNull(com.combatauras.render.ProceduralRenderer.pickCornerPaint(false, false, "corner", "h", "v"));
    }

    @Test
    public void everyEnumEntryHasASettingsBinding()
    {
        Assert.assertEquals(CombatSpell.values().length, com.combatauras.settings.Bindings.SPELLS.size());
        Assert.assertEquals(StatusEffect.values().length, com.combatauras.settings.Bindings.STATUSES.size());
        Assert.assertEquals(com.combatauras.model.ReminderFamily.values().length, com.combatauras.settings.Bindings.FAMILIES.size());
        Assert.assertEquals(com.combatauras.model.PotionFamily.values().length, com.combatauras.settings.Bindings.POTIONS.size());
        // Building a snapshot from the defaults exercises every binding
        Assert.assertNotNull(com.combatauras.settings.SettingsSnapshot.of(new CombatAurasConfig() {}));
    }

    @Test
    public void vignetteCornersAreSeamlessNotDoubled()
    {
        CombatAurasConfig cfg = new CombatAurasConfig()
        {
            @Override
            public int screenTint() { return 0; }

            @Override
            public boolean glowTop() { return true; }
        };
        int[] colors = new int[StatusEffect.values().length];
        colors[StatusEffect.LOW_HEALTH.ordinal()] = 0xFFFF0000;
        BufferedImage img = renderGlow(cfg, sev(StatusEffect.LOW_HEALTH, 1f), colors, 40);

        int corner = (img.getRGB(0, 0) >>> 24) & 0xFF;
        int topEdge = (img.getRGB(200, 0) >>> 24) & 0xFF;
        int leftEdge = (img.getRGB(0, 150) >>> 24) & 0xFF;
        Assert.assertTrue(topEdge > 100);
        // Old renderer overlapped strips in the corners (~2x alpha). Corner must match the edges.
        Assert.assertTrue("corner " + corner + " vs edge " + topEdge, Math.abs(corner - topEdge) <= 6);
        Assert.assertTrue(Math.abs(corner - leftEdge) <= 6);
        Assert.assertEquals("centre stays clear", 0, (img.getRGB(200, 150) >>> 24) & 0xFF);
        // Falloff is monotonic from edge to centre
        int a1 = (img.getRGB(200, 5) >>> 24) & 0xFF;
        int a2 = (img.getRGB(200, 25) >>> 24) & 0xFF;
        int a3 = (img.getRGB(200, 50) >>> 24) & 0xFF;
        Assert.assertTrue(a1 >= a2 && a2 >= a3);
    }

    @Test
    public void strongestColourModeUsesDominantWarning()
    {
        CombatAurasConfig cfg = new CombatAurasConfig()
        {
            @Override
            public GlowColorMode glowColorMode() { return GlowColorMode.STRONGEST; }

            @Override
            public int screenTint() { return 0; }

            @Override
            public boolean glowTop() { return true; }
        };
        float[] s = new float[StatusEffect.values().length];
        int[] colors = new int[StatusEffect.values().length];
        s[StatusEffect.LOW_HEALTH.ordinal()] = 1f;
        colors[StatusEffect.LOW_HEALTH.ordinal()] = 0xFFFF0000;
        s[StatusEffect.LOW_PRAYER.ordinal()] = 0.3f;
        colors[StatusEffect.LOW_PRAYER.ordinal()] = 0xFF0000FF;
        int px = renderGlow(cfg, s, colors, 20).getRGB(200, 0);
        Assert.assertTrue("red dominant", ((px >>> 16) & 0xFF) > 200);
        Assert.assertTrue("no blue mixed in", (px & 0xFF) < 10);
    }

    @Test
    public void testProceduralRendererAllShowerEdgesAndCombinedGlow()
    {
        for (ShowerStartLocation loc : ShowerStartLocation.values())
        {
            CombatAurasConfig cfg = new CombatAurasConfig()
            {
                @Override
                public ShowerStartLocation showerStartLocation() { return loc; }

                @Override
                public int showerScreenPercent() { return 75; }

                @Override
                public boolean debugLowHealth() { return true; }

                @Override
                public boolean debugLowPrayer() { return true; }

                @Override
                public boolean debugFreeze() { return true; }
            };

            ProceduralRenderer renderer = new ProceduralRenderer();
            BufferedImage canvas = new BufferedImage(400, 300, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = canvas.createGraphics();

            float[] severities = new float[StatusEffect.values().length];
            int[] colors = new int[StatusEffect.values().length];
            severities[StatusEffect.LOW_HEALTH.ordinal()] = 0.8f;
            colors[StatusEffect.LOW_HEALTH.ordinal()] = cfg.lowHealthColor().getRGB();
            severities[StatusEffect.LOW_PRAYER.ordinal()] = 0.7f;
            colors[StatusEffect.LOW_PRAYER.ordinal()] = cfg.lowPrayerColor().getRGB();
            severities[StatusEffect.FREEZE.ordinal()] = 0.6f;
            colors[StatusEffect.FREEZE.ordinal()] = cfg.freezeColor().getRGB();
            severities[StatusEffect.IDLE.ordinal()] = 0.5f;
            colors[StatusEffect.IDLE.ordinal()] = cfg.idleColor().getRGB();
            severities[StatusEffect.SPEC_READY.ordinal()] = 0.65f;
            colors[StatusEffect.SPEC_READY.ordinal()] = cfg.specColor().getRGB();

            int[] spriteIds = new int[]{
                CombatSpell.RESURRECT_THRALL.getFallbackSpriteId(),
                CombatSpell.DEATH_CHARGE.getFallbackSpriteId(),
                328,
                201
            };
            int[] spriteCols = new int[]{
                cfg.spellThrallColor().getRGB(),
                cfg.spellDeathChargeColor().getRGB(),
                cfg.freezeColor().getRGB(),
                cfg.lowPrayerColor().getRGB()
            };
            int[] itemIds = new int[]{HeartCooldownTracker.SATURATED_HEART_ID, 23685};
            int[] itemCols = new int[]{cfg.heartReminderColor().getRGB(), cfg.buffReminderColor().getRGB()};

            renderer.render(
                g, 400, 300, System.nanoTime(), com.combatauras.settings.SettingsSnapshot.of(cfg),
                null, null, null,
                severities, colors,
                spriteIds.length, spriteCols, new float[spriteIds.length], fullFade(spriteIds.length),
                spriteIds.length, spriteIds, spriteCols,
                itemIds.length, itemIds, itemCols
            );
            g.dispose();

            int edgeAlpha = (canvas.getRGB(2, 2) >>> 24) & 0xFF;
            Assert.assertTrue("Expected edge glow alpha > 0 for " + loc, edgeAlpha > 0);
            int rightEdgeAlpha = (canvas.getRGB(397, 150) >>> 24) & 0xFF;
            Assert.assertTrue("Expected right edge glow alpha > 0 for " + loc, rightEdgeAlpha > 0);
        }
    }

    @Test
    public void testTightCropIconScalingUniformSize()
    {
        // 36x32 padded sprite with only a 12x12 opaque square in the center
        BufferedImage padded = new BufferedImage(36, 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D pg = padded.createGraphics();
        pg.setColor(Color.MAGENTA);
        pg.fillRect(12, 10, 12, 12);
        pg.dispose();

        BufferedImage scaled = ProceduralRenderer.scalePreserveAspect(padded, 26);
        Assert.assertEquals(26, scaled.getWidth());
        Assert.assertEquals(26, scaled.getHeight());
        // Pixel at (2, 13) should be opaque after tight-cropping and scaling to 24x24
        int alpha = (scaled.getRGB(2, 13) >>> 24) & 0xFF;
        Assert.assertTrue("Expected tight-cropped artwork to fill target box", alpha > 200);
    }

    @Test
    public void testConfigMappingsAndProxySafety()
    {
        CombatAurasConfig cfg = new CombatAurasConfig() {};
        Assert.assertEquals(9, CombatSpell.values().length);
        for (CombatSpell spell : CombatSpell.values())
        {
            Assert.assertNotNull(com.combatauras.settings.SettingsSnapshot.of(cfg).spellAwtColor(spell.ordinal()));
            Assert.assertFalse(com.combatauras.settings.SettingsSnapshot.of(cfg).spellDebug(spell.ordinal()));
            Assert.assertTrue(com.combatauras.settings.SettingsSnapshot.of(cfg).spellGlow(spell.ordinal()));
            Assert.assertTrue(com.combatauras.settings.SettingsSnapshot.of(cfg).spellShower(spell.ordinal()));
            Assert.assertTrue(com.combatauras.settings.SettingsSnapshot.of(cfg).spellbookGlow(spell.ordinal()));
        }

        Set<String> sections = new HashSet<>();
        for (Field f : CombatAurasConfig.class.getDeclaredFields())
        {
            if (f.isAnnotationPresent(ConfigSection.class))
            {
                try
                {
                    sections.add((String) f.get(null));
                }
                catch (IllegalAccessException e)
                {
                    throw new AssertionError(e);
                }
            }
        }

        Set<String> keys = new HashSet<>();
        Map<String, String> positions = new HashMap<>();
        for (Method m : CombatAurasConfig.class.getDeclaredMethods())
        {
            if (Modifier.isStatic(m.getModifiers()))
            {
                continue;
            }
            ConfigItem item = m.getAnnotation(ConfigItem.class);
            Assert.assertNotNull("Config method missing @ConfigItem: " + m.getName(), item);
            Assert.assertTrue("Duplicate keyName " + item.keyName(), keys.add(item.keyName()));
            Assert.assertEquals("keyName should match method name", m.getName(), item.keyName());
            Assert.assertFalse("Empty description: " + item.keyName(), item.description().isEmpty());
            Assert.assertTrue("Unknown section for " + item.keyName(), item.section().isEmpty() || sections.contains(item.section()));
            String slot = item.section() + "#" + item.position();
            String clash = positions.put(slot, item.keyName());
            Assert.assertNull("Position clash in " + item.section() + ": " + clash + " / " + item.keyName(), clash);
        }
    }

    @Test
    public void globalAllowTogglesGateEveryEffect()
    {
        CombatAurasConfig noGlow = new CombatAurasConfig()
        {
            @Override
            public boolean allowScreenGlows() { return false; }
        };
        CombatAurasConfig noIcons = new CombatAurasConfig()
        {
            @Override
            public boolean allowIconShowers() { return false; }
        };
        CombatAurasConfig noItemGlow = new CombatAurasConfig()
        {
            @Override
            public boolean allowItemGlows() { return false; }
        };
        for (CombatSpell spell : CombatSpell.values())
        {
            Assert.assertFalse(com.combatauras.settings.SettingsSnapshot.of(noGlow).spellGlow(spell.ordinal()));
            Assert.assertTrue("glow off must not disable icons", com.combatauras.settings.SettingsSnapshot.of(noGlow).spellShower(spell.ordinal()));
            Assert.assertFalse(com.combatauras.settings.SettingsSnapshot.of(noIcons).spellShower(spell.ordinal()));
            Assert.assertTrue("icons off must not disable glow", com.combatauras.settings.SettingsSnapshot.of(noIcons).spellGlow(spell.ordinal()));
            Assert.assertFalse(com.combatauras.settings.SettingsSnapshot.of(noItemGlow).spellbookGlow(spell.ordinal()));
        }

        // Every spell has its own glow/shower/spellbook toggle (previously 4 spells were hard-wired on)
        CombatAurasConfig veilOff = new CombatAurasConfig()
        {
            @Override
            public boolean spellShadowVeilGlow() { return false; }

            @Override
            public boolean spellCorruptionShower() { return false; }

            @Override
            public boolean spellChargeSpellbook() { return false; }

            @Override
            public boolean spellVengeanceOtherGlow() { return false; }
        };
        Assert.assertFalse(com.combatauras.settings.SettingsSnapshot.of(veilOff).spellGlow(CombatSpell.SHADOW_VEIL.ordinal()));
        Assert.assertFalse(com.combatauras.settings.SettingsSnapshot.of(veilOff).spellShower(CombatSpell.CORRUPTION.ordinal()));
        Assert.assertFalse(com.combatauras.settings.SettingsSnapshot.of(veilOff).spellbookGlow(CombatSpell.CHARGE.ordinal()));
        Assert.assertFalse(com.combatauras.settings.SettingsSnapshot.of(veilOff).spellGlow(CombatSpell.VENGEANCE_OTHER.ordinal()));
        Assert.assertTrue(com.combatauras.settings.SettingsSnapshot.of(veilOff).spellShower(CombatSpell.SHADOW_VEIL.ordinal()));

        // With zero master intensity the renderer draws nothing at the screen edge
        int[] colors = new int[StatusEffect.values().length];
        colors[StatusEffect.LOW_HEALTH.ordinal()] = 0xFFFF0000;
        CombatAurasConfig zeroIntensity = new CombatAurasConfig()
        {
            @Override
            public int effectIntensity() { return 0; }
        };
        Assert.assertEquals(0, (renderGlow(zeroIntensity, sev(StatusEffect.LOW_HEALTH, 1f), colors, 5).getRGB(0, 150) >>> 24) & 0xFF);
    }

    @Test
    public void testCooldownRendererAllBorderStylesAndSingletons() throws Exception
    {
        CombatAurasConfig cfg = new CombatAurasConfig() {};
        CooldownRenderer cr = new CooldownRenderer();
        BufferedImage canvas = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = canvas.createGraphics();
        Rectangle bounds = new Rectangle(10, 10, 32, 32);

        SettingsSnapshot snap = SettingsSnapshot.of(cfg);
        cr.renderItemCooldown(g, bounds, 23685, Cooldown.active(10, 20), snap, null, System.nanoTime(), 0f, 1f);
        cr.renderItemCooldown(g, bounds, 23685, Cooldown.ready(), snap, null, System.nanoTime(), 1f, 1f);
        BufferedImage sprite = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 5; y < 11; y++)
        {
            for (int x = 5; x < 11; x++)
            {
                sprite.setRGB(x, y, 0xFFFFFFFF);
            }
        }
        BufferedImage outline = ItemOutlineCache.buildOutline(sprite, Color.CYAN);
        BufferedImage aura = ItemOutlineCache.buildOutwardAura(sprite, Color.CYAN, ItemOutlineCache.AURA_PAD);
        Assert.assertEquals(0, (outline.getRGB(8, 8) >>> 24) & 0xFF);
        Assert.assertTrue(((outline.getRGB(4, 8) >>> 24) & 0xFF) > 0);
        Assert.assertEquals(0, (aura.getRGB(8 + ItemOutlineCache.AURA_PAD, 8 + ItemOutlineCache.AURA_PAD) >>> 24) & 0xFF);
        Assert.assertTrue(((aura.getRGB(3 + ItemOutlineCache.AURA_PAD, 8 + ItemOutlineCache.AURA_PAD) >>> 24) & 0xFF) > 0);

        for (BorderStyle bs : BorderStyle.values())
        {
            CooldownRenderer.drawStyledGlow(g, bounds, outline, aura, cfg.readyColor(), bs, 0.8, 1f, System.nanoTime(), snap);
        }
        g.dispose();

        Assert.assertNotNull(SpellCooldownOverlay.class.getDeclaredMethod("renderDebugSpellGrid", Graphics2D.class, double.class));
        Assert.assertTrue(StatusOverlay.class.isAnnotationPresent(Singleton.class));
        Assert.assertTrue(InventoryCooldownOverlay.class.isAnnotationPresent(Singleton.class));
        Assert.assertTrue(SpellCooldownOverlay.class.isAnnotationPresent(Singleton.class));
    }

    // ---------------------------------------------------------------- shared motion, glow strength, shower opacity

    @Test
    public void motionPulseIsSteadyAtZeroAndBoundedAtFull()
    {
        long t = 777_000_000L;
        Assert.assertEquals(1f, Motion.pulse(t, Motion.ICON_PULSE_RATE, 0.1f, 0f), 0.0001f);
        for (long n = 0; n < 4_000_000_000L; n += 50_000_000L)
        {
            float p = Motion.pulse(n, Motion.ICON_PULSE_RATE, 0.1f, 1f);
            Assert.assertTrue(p >= 0.1f - 1e-4f && p <= 1f + 1e-4f);
        }
        // Same curve the screen glow used before it moved here
        double timeSec = t / 1_000_000_000.0;
        float m = 0.65f;
        float legacy = 0.72f + 0.28f * (float) (0.5 + 0.5 * Math.sin(timeSec * 3.4)) * m + (1f - m) * 0.28f;
        Assert.assertEquals(legacy, Motion.pulse(t, Motion.SCREEN_PULSE_RATE, 0.72f, m), 0.0001f);
    }

    @Test
    public void everyIconAuraHasAPulseOrSteadyOption()
    {
        long t = 123_456_789L;
        Assert.assertEquals(1f, Motion.iconGlow(com.combatauras.model.GlowAnimation.STEADY, t, 1f), 0f);
        Assert.assertEquals(Motion.pulse(t, Motion.ICON_PULSE_RATE, 0.10f, 1f),
            Motion.iconGlow(com.combatauras.model.GlowAnimation.PULSE, t, 1f), 0f);

        CombatAurasConfig cfg = new CombatAurasConfig() {};
        SettingsSnapshot s = SettingsSnapshot.of(cfg);
        Assert.assertEquals(com.combatauras.model.GlowAnimation.PULSE, s.spellGlowAnimation);
        Assert.assertEquals(com.combatauras.model.GlowAnimation.PULSE, s.specOrbAnimation);
        Assert.assertEquals(com.combatauras.model.GlowAnimation.PULSE, s.lowPrayerGlowAnimation);
    }

    private static float[] fullFade(int n)
    {
        float[] f = new float[n];
        java.util.Arrays.fill(f, 1f);
        return f;
    }

    private static int centreAlphaAfterOutline(int strengthPercent)
    {
        return centreAlphaAfterOutline(strengthPercent, 1f);
    }

    private static int centreAlphaAfterOutline(int strengthPercent, float fade)
    {
        CombatAurasConfig cfg = new CombatAurasConfig()
        {
            @Override
            public int iconGlowStrength() { return strengthPercent; }
        };
        BufferedImage outline = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
        outline.setRGB(4, 4, 0xFF00FFFF);
        BufferedImage canvas = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = canvas.createGraphics();
        CooldownRenderer.drawStyledGlow(g, new Rectangle(0, 0, 8, 8), outline, null, new Color(0, 255, 255, 120),
            BorderStyle.ITEM_OUTLINE, 1.0, fade, 0L, SettingsSnapshot.of(cfg));
        g.dispose();
        return canvas.getRGB(4, 4) >>> 24;
    }

    @Test
    public void iconGlowStrengthScalesGlowAlpha()
    {
        int weak = centreAlphaAfterOutline(25);
        int normal = centreAlphaAfterOutline(100);
        int strong = centreAlphaAfterOutline(200);
        Assert.assertTrue("25% is dimmer than 100%", weak < normal);
        Assert.assertTrue("200% is brighter than 100%", strong > normal);
        Assert.assertEquals(100, new CombatAurasConfig() {}.iconGlowStrength());
    }

    /** Rows of a 36x32 slot where the draining heal outline is drawn at full strength. */
    private static int brightHealRows(BufferedImage outline, int[] rows, float frac)
    {
        BufferedImage canvas = new BufferedImage(36, 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = canvas.createGraphics();
        CooldownRenderer.drawHealOutline(g, new Rectangle(0, 0, 36, 32), outline, rows, frac);
        g.dispose();
        int bright = 0;
        for (int y = 0; y < 32; y++)
        {
            int alpha = 0;
            for (int x = 0; x < 36; x++)
            {
                alpha = Math.max(alpha, canvas.getRGB(x, y) >>> 24);
            }
            bright += alpha > 150 ? 1 : 0;
        }
        return bright;
    }

    @Test
    public void healOutlineDrainsEveryTickEvenOnFlatSprites()
    {
        // A flat, meat-like sprite: rows 9-22 of a 32px tall image
        BufferedImage sprite = new BufferedImage(36, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 9; y <= 22; y++)
        {
            for (int x = 4; x < 32; x++)
            {
                sprite.setRGB(x, y, 0xFF804020);
            }
        }
        BufferedImage outline = ItemOutlineCache.buildOutline(sprite, Color.ORANGE);
        int[] rows = ItemOutlineCache.visibleRows(outline);
        Assert.assertArrayEquals("outline sits one pixel outside the sprite", new int[]{8, 24}, rows);
        int previous = brightHealRows(outline, rows, 1f);
        Assert.assertEquals("full outline at the start", 16, previous);
        for (int ticks = 6; ticks >= 1; ticks--)
        {
            int bright = brightHealRows(outline, rows, ticks / 7f);
            Assert.assertTrue("drains with " + ticks + " ticks left", bright < previous && bright > 0);
            previous = bright;
        }
        Assert.assertArrayEquals("blank image", new int[]{0, 8},
            ItemOutlineCache.visibleRows(new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB)));
    }

    @Test
    public void healBarShrinksEvenlyTowardItsCenter()
    {
        int previous = Integer.MAX_VALUE;
        for (int ticks = 7; ticks >= 1; ticks--)
        {
            BufferedImage canvas = new BufferedImage(36, 32, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = canvas.createGraphics();
            CooldownRenderer.drawHealBar(g, new Rectangle(0, 0, 36, 32), ticks / 7f);
            g.dispose();
            int first = -1;
            int last = -1;
            for (int x = 0; x < 36; x++)
            {
                if ((canvas.getRGB(x, 29) & 0xFF0000) != 0)
                {
                    first = first < 0 ? x : first;
                    last = x;
                }
            }
            Assert.assertTrue("still visible with " + ticks + " ticks left", first >= 0);
            Assert.assertEquals("centered", 35, first + last);
            Assert.assertTrue("shrinks every tick", last - first < previous);
            previous = last - first;
        }
    }

    @Test
    public void healStyleIsOffWhenTheHealTimerIsOff()
    {
        Assert.assertEquals(HunterHealStyle.OUTLINE, SettingsSnapshot.of(new CombatAurasConfig() {}).hunterHealStyle);
        CombatAurasConfig off = new CombatAurasConfig()
        {
            @Override
            public boolean hunterMeatHealRing() { return false; }
        };
        Assert.assertNull(SettingsSnapshot.of(off).hunterHealStyle);
    }

    @Test
    public void showerOpacityDefaultsToTwoThirds()
    {
        CombatAurasConfig cfg = new CombatAurasConfig() {};
        Assert.assertEquals(66, cfg.showerOpacity());
        Assert.assertEquals(0.66f, SettingsSnapshot.of(cfg).showerOpacity, 0.0001f);
    }

    // ---------------------------------------------------------------- one-tick fade-in, heartbeat everywhere

    @Test
    public void fadeInEasesFromZeroToFullOverOneTick()
    {
        long since = 5_000_000_000L;
        Assert.assertEquals(0f, Motion.fadeIn(since, since), 0f);
        float early = Motion.fadeIn(since, since + 150_000_000L);
        float mid = Motion.fadeIn(since, since + 300_000_000L);
        Assert.assertTrue(early > 0f && early < mid);
        Assert.assertEquals("smoothstep is half way at half time", 0.5f, mid, 0.001f);
        Assert.assertEquals(1f, Motion.fadeIn(since, since + Motion.FADE_IN_NANOS), 0f);
        Assert.assertEquals("untracked shows at once", 1f, Motion.fadeIn(0L, since), 0f);

        Assert.assertEquals("nothing drawn at the start of a fade", 0, centreAlphaAfterOutline(100, 0f));
        Assert.assertTrue("half faded is dimmer", centreAlphaAfterOutline(100, 0.5f) < centreAlphaAfterOutline(100, 1f));
    }

    @Test
    public void heartbeatPulseIsAvailableOnEveryScreenGlow()
    {
        CombatAurasConfig cfg = new CombatAurasConfig()
        {
            @Override
            public int spellThrallPulse() { return 80; }

            @Override
            public int poisonPulse() { return 50; }

            @Override
            public int heartPulse() { return 30; }
        };
        SettingsSnapshot s = SettingsSnapshot.of(cfg);
        Assert.assertEquals("Low Health keeps its heartbeat", 0.6f, s.statusPulse(StatusEffect.LOW_HEALTH.ordinal()), 0.001f);
        Assert.assertEquals(0.5f, s.statusPulse(StatusEffect.POISON.ordinal()), 0.001f);
        Assert.assertEquals(0.8f, s.spellPulse(CombatSpell.RESURRECT_THRALL.ordinal()), 0.001f);
        Assert.assertEquals(0.3f, s.familyPulse(com.combatauras.model.ReminderFamily.HEART.ordinal()), 0.001f);
        Assert.assertEquals("off by default elsewhere", 0f, SettingsSnapshot.of(new CombatAurasConfig() {})
            .spellPulse(CombatSpell.VENGEANCE.ordinal()), 0f);
        Assert.assertEquals("hit flashes have no pulse", 0f, s.statusPulse(StatusEffect.DAMAGE.ordinal()), 0f);

        // A heartbeat on a spell glow changes the edge alpha over time
        ProceduralRenderer renderer = new ProceduralRenderer();
        int[] extra = {0xC8A050FF};
        float[] pulse = {1f};
        java.util.Set<Integer> alphas = new java.util.HashSet<>();
        long t = 1_000_000_000L;
        for (int i = 0; i < 60; i++)
        {
            BufferedImage canvas = new BufferedImage(200, 150, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = canvas.createGraphics();
            renderer.render(g, 200, 150, t, s, null, null, null, new float[StatusEffect.values().length],
                new int[StatusEffect.values().length], 1, extra, pulse, fullFade(1),
                0, new int[0], new int[0], 0, new int[0], new int[0]);
            g.dispose();
            alphas.add((canvas.getRGB(1, 75) >>> 24) & 0xFF);
            t += 50_000_000L;
        }
        Assert.assertTrue("heartbeat animates the spell glow", alphas.size() > 3);
    }
}

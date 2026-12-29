package com.combatauras;

import com.combatauras.config.CombatAurasConfig;
import com.combatauras.render.ProceduralRenderer;
import com.combatauras.render.ScreenEffects;
import com.combatauras.settings.SettingsSnapshot;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import org.junit.Assert;
import org.junit.Test;

public class ScreenEffectsTest
{
    private static final long MS = 1_000_000L;
    private static final long FRAME = 20 * MS;
    private final ScreenEffects effects = new ScreenEffects();
    private final ProceduralRenderer renderer = new ProceduralRenderer();
    private final SettingsSnapshot s = SettingsSnapshot.of(new CombatAurasConfig() { });
    private long now = 1_000 * MS;

    @Test
    public void anEndedEffectIsGoneAfterExactlyOneTickAndNotBefore()
    {
        for (int i = 0; i <= 30; i++)
        {
            frame(1);
        }
        Assert.assertEquals("fully in after 0.6 s", 1f, effects.find(1).fade(), 0.0001f);
        float last = 1f;
        for (int i = 1; i < 30; i++)
        {
            frame();
            float fade = effects.find(1).fade();
            Assert.assertTrue("fades a little every frame", fade < last && fade > 0f);
            Assert.assertTrue(effects.find(1).isLeaving());
            last = fade;
        }
        frame();
        Assert.assertEquals("gone after 0.6 s", 0, effects.size());
    }

    @Test
    public void comingBackMidFadeTurnsAroundWithoutAJump()
    {
        for (int i = 0; i <= 30; i++)
        {
            frame(1);
        }
        for (int i = 0; i < 15; i++)
        {
            frame();
        }
        float half = effects.find(1).fade();
        Assert.assertEquals(0.5f, half, 0.01f);
        frame(1);
        float back = effects.find(1).fade();
        Assert.assertTrue(back > half && back - half < 0.1f);
    }

    @Test
    public void screenGlowDimsSmoothlyToNothing()
    {
        for (int i = 0; i < 80; i++)
        {
            frame(1);
        }
        int previous = edgeAlpha(frame(1));
        Assert.assertTrue("clearly visible first", previous > 60);
        int biggestStep = 0;
        for (int i = 0; i < 31; i++)
        {
            int alpha = edgeAlpha(frame());
            Assert.assertTrue("never brightens", alpha <= previous);
            biggestStep = Math.max(biggestStep, previous - alpha);
            previous = alpha;
        }
        Assert.assertEquals("nothing left after 0.6 s", 0, previous);
        Assert.assertTrue("no sudden drop, got " + biggestStep, biggestStep < 20);
    }

    @Test
    public void hitFlashesStartAtFullStrength()
    {
        effects.begin(now);
        effects.show(1, 0xFFFF0000, 0).glow(true, 1f, 0f, false).instant();
        effects.end();
        Assert.assertEquals(1f, effects.find(1).fade(), 0f);
    }

    @Test
    public void showeringIconsFadeOutAndOthersKeepTheirPlace()
    {
        // Two icons share the shower; with no sprites loaded each draws as a dot of its own color
        int red = 0xFFFF0000;
        int blue = 0xFF0000FF;
        for (int i = 0; i < 250; i++)
        {
            icons(red, blue);
        }
        BufferedImage both = icons(red, blue);
        Assert.assertTrue(count(both, red) > 0);
        int blueBefore = count(both, blue);
        Assert.assertTrue(blueBefore > 0);

        int biggestJump = 0;
        for (int i = 0; i < 31; i++)
        {
            int blueNow = count(icons(blue), blue);
            biggestJump = Math.max(biggestJump, blueNow - blueBefore);
            blueBefore = blueNow;
        }
        Assert.assertEquals("red is gone", 0, count(icons(blue), red));
        Assert.assertTrue("blue does not take over red's icons in mid-air, got " + biggestJump, biggestJump < 600);
    }

    /** One frame with a glow for each key. */
    private BufferedImage frame(int... keys)
    {
        effects.begin(now);
        for (int key : keys)
        {
            effects.show(key, 0xFFFF0000, 0).glow(true, 1f, 0f, false);
        }
        effects.end();
        return draw();
    }

    private BufferedImage icons(int... colors)
    {
        effects.begin(now);
        for (int color : colors)
        {
            effects.show(color & 0xFFFFFF, color, 0).icon(1, 0);
        }
        effects.end();
        return draw();
    }

    private BufferedImage draw()
    {
        BufferedImage canvas = new BufferedImage(400, 300, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = canvas.createGraphics();
        renderer.render(g, 400, 300, now, s, null, null, null, effects);
        g.dispose();
        now += FRAME;
        return canvas;
    }

    private static int edgeAlpha(BufferedImage image)
    {
        return image.getRGB(1, 150) >>> 24;
    }

    /** Pixels of mostly this color. */
    private static int count(BufferedImage image, int argb)
    {
        List<Integer> hits = new ArrayList<>();
        for (int y = 0; y < image.getHeight(); y++)
        {
            for (int x = 0; x < image.getWidth(); x++)
            {
                int p = image.getRGB(x, y);
                int red = (p >>> 16) & 0xFF;
                int blue = p & 0xFF;
                if (p >>> 24 > 20 && ((argb & 0xFF) != 0 ? blue > 200 && red < 60 : red > 200 && blue < 60))
                {
                    hits.add(p);
                }
            }
        }
        return hits.size();
    }
}

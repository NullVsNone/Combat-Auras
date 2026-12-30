package com.combatauras;

import com.combatauras.config.CombatAurasConfig;
import com.combatauras.model.CombatSpell;
import com.combatauras.model.ReminderFamily;
import com.combatauras.model.ShowerStartLocation;
import com.combatauras.model.StatusEffect;
import com.combatauras.render.ProceduralRenderer;
import com.combatauras.render.ScreenEffects;
import com.combatauras.settings.SettingsSnapshot;
import com.combatauras.style.StyleSet;
import com.combatauras.style.StyleUse;
import com.combatauras.style.VisualStyle;
import com.combatauras.style.VisualStyles;
import com.google.gson.Gson;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;
import org.junit.Assert;
import org.junit.Test;

public class VisualStylesTest
{
    @Test
    public void newPlayersStartWithADefaultStyleAndThreeMore()
    {
        VisualStyles styles = load(new FakeStorage());
        VisualStyle d = styles.defaultStyle();
        Assert.assertEquals("Default", d.name);
        Assert.assertFalse(d.top);
        Assert.assertTrue(d.bottom && d.left && d.right);
        Assert.assertEquals(66, d.showerOpacity);
        Assert.assertEquals(3, styles.all().size());
        Assert.assertEquals("Style 1", styles.find(1).name);
        Assert.assertEquals(100, styles.find(1).depth);
        Assert.assertFalse(styles.find(2).left);
        Assert.assertEquals(ShowerStartLocation.RIGHT, styles.find(3).showerStart);
        Assert.assertEquals(1, styles.styleOf(StyleUse.IDLE).id);
        Assert.assertEquals(3, styles.styleOf(StyleUse.SHADOW_VEIL).id);
        Assert.assertSame(d, styles.styleOf(StyleUse.LOW_HEALTH));
    }

    @Test
    public void theOldStyleSectionsAndDropdownsCarryOver()
    {
        FakeStorage store = new FakeStorage();
        store.data.put("style2GlowLeft", "true");
        store.data.put("style2Intensity", "80");
        store.data.put("style2ShowerStart", "LEFT");
        store.data.put("style2ShowerPercent", "90");
        store.data.put("lowHealthVisualStyle", "STYLE_2");
        store.data.put("spellThrallVisualStyle", "STYLE_4");
        store.data.put("idleVisualStyle", "GLOBAL");
        store.data.put("style4Intensity", "75"); // RuneLite saves every default
        VisualStyles styles = load(store);
        VisualStyle two = styles.find(2);
        Assert.assertTrue(two.left);
        Assert.assertFalse("never changed: keeps its old default", two.right);
        Assert.assertEquals(80, two.intensity);
        Assert.assertEquals(ShowerStartLocation.LEFT, two.showerStart);
        Assert.assertEquals(90, two.showerDistance);
        Assert.assertSame(two, styles.styleOf(StyleUse.LOW_HEALTH));
        Assert.assertEquals(4, styles.styleOf(StyleUse.THRALL).id);
        Assert.assertSame("set to the shared look on purpose", styles.defaultStyle(), styles.styleOf(StyleUse.IDLE));

        for (int id = 1; id <= 4; id++)
        {
            styles.remove(styles.find(id));
        }
        Assert.assertTrue("deleted ones do not come back", load(store).all().isEmpty());
    }

    /** It used to be the General Display section of the settings page, saved next to styles that had no default one. */
    @Test
    public void theOldGeneralDisplayBecomesTheDefaultStyle()
    {
        for (String saved : new String[]{null, "{\"styles\":[{\"id\":1}],\"uses\":{\"IDLE\":1}}"})
        {
            FakeStorage store = new FakeStorage();
            if (saved != null)
            {
                store.data.put("visualStyles", saved);
            }
            store.data.put("glowTop", "true");
            store.data.put("glowLeft", "false");
            store.data.put("effectIntensity", "40");
            store.data.put("motionStrength", "0");
            store.data.put("showerStartLocation", "TOP");
            store.data.put("showerScreenPercent", "80");
            store.data.put("spellShowerSpeed", "150");
            VisualStyles styles = load(store);
            VisualStyle d = styles.defaultStyle();
            Assert.assertTrue(d.top && d.bottom && d.right);
            Assert.assertFalse(d.left);
            Assert.assertEquals(40, d.intensity);
            Assert.assertEquals("never changed", 20, d.depth);
            Assert.assertEquals(ShowerStartLocation.TOP, d.showerStart);
            Assert.assertEquals(80, d.showerDistance);
            Assert.assertEquals(150, d.showerSpeed);
            Assert.assertEquals(1, styles.styleOf(StyleUse.IDLE).id);
            if (saved != null)
            {
                store.data.put("edgeDepth", "55");
                Assert.assertTrue("a profile with the same styles but other old settings", styles.load());
                Assert.assertEquals(55, styles.defaultStyle().depth);
                d = styles.defaultStyle();
            }
            Assert.assertEquals("also for glows on items and spells", 0f,
                SettingsSnapshot.of(new CombatAurasConfig() { }, styles.compiled()).motionStrength, 0f);

            d.intensity = 90;
            styles.save();
            VisualStyles later = load(store);
            Assert.assertEquals("the old settings no longer count", 90, later.defaultStyle().intensity);
            Assert.assertTrue(later.defaultStyle().isDefault());

            later.resetDefault();
            Assert.assertEquals("reset is for good", 75, load(store).defaultStyle().intensity);
            Assert.assertFalse(load(store).defaultStyle().top);
        }
    }

    @Test
    public void anyNumberOfStylesSurviveARestart()
    {
        FakeStorage store = new FakeStorage();
        VisualStyles first = load(store);
        VisualStyle mine = null;
        for (int i = 0; i < 40; i++)
        {
            mine = first.add();
        }
        mine.name = "Boss";
        mine.motion = 12;
        first.setStyle(StyleUse.VENGEANCE, mine);
        first.save();
        Assert.assertFalse("our own save is not news to the panel", first.load());

        VisualStyles second = load(store);
        Assert.assertEquals(43, second.all().size());
        Assert.assertEquals("Boss", second.styleOf(StyleUse.VENGEANCE).name);
        SettingsSnapshot s = SettingsSnapshot.of(new CombatAurasConfig() { }, second.compiled());
        Assert.assertEquals(0.12f, s.profile(s.spellStyle(CombatSpell.VENGEANCE.ordinal())).motion, 0.001f);
        Assert.assertEquals(44, s.profileCount());
    }

    @Test
    public void deletingAStyleReturnsItsUsersToTheDefaultOne()
    {
        VisualStyles styles = load(new FakeStorage());
        styles.setStyle(StyleUse.POISON, styles.find(2));
        styles.setStyle(StyleUse.HEART, styles.find(1));
        styles.save();
        styles.remove(styles.find(2));

        SettingsSnapshot s = SettingsSnapshot.of(new CombatAurasConfig() { }, styles.compiled());
        Assert.assertEquals(StyleSet.DEFAULT, s.statusStyle(StatusEffect.POISON.ordinal()));
        Assert.assertEquals(StyleSet.DEFAULT, s.statusStyle(StatusEffect.POISON_TICK.ordinal()));
        Assert.assertEquals("a deleted style's message", StyleSet.DEFAULT, s.styleIndex(2));
        Assert.assertEquals("others keep theirs", s.styleIndex(1), s.familyStyle(ReminderFamily.HEART.ordinal()));
        Assert.assertEquals(1f, s.profile(s.styleIndex(1)).intensity, 0.001f);
    }

    @Test
    public void damagedOrNewerDataIsTolerated()
    {
        FakeStorage store = new FakeStorage();
        store.data.put("visualStyles", "{\"styles\":[{\"id\":2,\"name\":\" \",\"depth\":0,\"showerSpeed\":9999,"
            + "\"showerStart\":\"DIAGONAL\",\"later\":1},null,{\"id\":2}],"
            + "\"uses\":{\"IDLE\":2,\"FUTURE\":2,\"VENOM\":99,\"POISON\":null}}");
        VisualStyles styles = load(store);
        Assert.assertEquals(2, styles.all().size());
        VisualStyle s = styles.all().get(0);
        Assert.assertEquals("Style 2", s.name);
        Assert.assertEquals(10, s.depth);
        Assert.assertEquals(250, s.showerSpeed);
        Assert.assertEquals(ShowerStartLocation.BOTTOM, s.showerStart);
        Assert.assertEquals("a duplicate ID is replaced", 3, styles.all().get(1).id);
        Assert.assertSame(s, styles.styleOf(StyleUse.IDLE));
        Assert.assertSame(styles.defaultStyle(), styles.styleOf(StyleUse.VENOM));
        Assert.assertSame(styles.defaultStyle(), styles.styleOf(StyleUse.POISON));

        store.data.put("visualStyles", "not json");
        Assert.assertTrue(styles.load());
        Assert.assertTrue(styles.all().isEmpty());
        Assert.assertEquals("unreadable data is left alone", "not json", store.data.get("visualStyles"));
    }

    /** Everything drawn on screen can be given a style, and each has its own old dropdown to carry over. */
    @Test
    public void everyWarningSpellAndReminderFollowsItsUse()
    {
        VisualStyles styles = load(new FakeStorage());
        VisualStyle mine = styles.add();
        for (StyleUse use : StyleUse.values())
        {
            styles.setStyle(use, mine);
        }
        styles.save();
        SettingsSnapshot s = SettingsSnapshot.of(new CombatAurasConfig() { }, styles.compiled());
        Set<Integer> used = new HashSet<>();
        for (StatusEffect e : StatusEffect.values())
        {
            used.add(s.statusStyle(e.ordinal()));
        }
        for (CombatSpell e : CombatSpell.values())
        {
            used.add(s.spellStyle(e.ordinal()));
        }
        for (ReminderFamily e : ReminderFamily.values())
        {
            used.add(s.familyStyle(e.ordinal()));
        }
        Assert.assertEquals(Set.of(s.styleIndex(mine.id)), used);
    }

    @Test
    public void stylesCanBeAddedAndDeletedWhileTheirGlowIsUp()
    {
        VisualStyles styles = load(new FakeStorage());
        VisualStyle mine = styles.add();
        ProceduralRenderer renderer = new ProceduralRenderer();
        ScreenEffects effects = new ScreenEffects();
        long now = 1_000_000_000L;
        for (int frame = 0; frame < 60; frame++)
        {
            if (frame == 20)
            {
                styles.add();
            }
            if (frame == 40)
            {
                while (!styles.all().isEmpty())
                {
                    styles.remove(styles.all().get(0));
                }
            }
            SettingsSnapshot s = SettingsSnapshot.of(new CombatAurasConfig() { }, styles.compiled());
            BufferedImage canvas = new BufferedImage(200, 150, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = canvas.createGraphics();
            effects.begin(now);
            if (frame < 40) // then it fades away on the index it had
            {
                effects.show(1, 0xFFFF0000, s.styleIndex(mine.id)).glow(true, 1f, 0f, false).icon(0, 1);
            }
            effects.end();
            renderer.render(g, 200, 150, now, s, null, null, null, effects);
            g.dispose();
            if (frame == 39)
            {
                Assert.assertTrue((canvas.getRGB(100, 0) >>> 24) > 0);
            }
            now += 50_000_000L;
        }
        Assert.assertEquals(0, effects.size());
    }

    private static VisualStyles load(FakeStorage store)
    {
        VisualStyles styles = new VisualStyles(store, new Gson());
        styles.load();
        return styles;
    }
}

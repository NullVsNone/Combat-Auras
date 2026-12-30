package com.combatauras;

import com.combatauras.message.CustomMessage;
import com.combatauras.message.CustomMessages;
import com.combatauras.share.Sharing;
import com.combatauras.style.StyleUse;
import com.combatauras.style.VisualStyle;
import com.combatauras.style.VisualStyles;
import com.combatauras.tracker.ChatTriggers;
import com.google.gson.Gson;
import java.util.Collections;
import java.util.List;
import org.junit.Assert;
import org.junit.Test;

public class SharingTest
{
    /** One player's messages and styles. */
    private static final class Player
    {
        final VisualStyles styles = new VisualStyles(new FakeStorage(), new Gson());
        final FakeStorage messageStore = new FakeStorage();
        final CustomMessages messages = new CustomMessages(messageStore, new Gson());
        final Sharing sharing = new Sharing(messages, styles, new Gson());

        Player()
        {
            styles.load();
            messages.load();
        }

        CustomMessage message(String name, int styleId)
        {
            CustomMessage m = messages.add();
            m.name = name;
            m.styleId = styleId;
            messages.save();
            return m;
        }

        void receive(String text)
        {
            sharing.add(sharing.read(text));
        }
    }

    @Test
    public void aGroupOfMessagesArrivesWithTheStylesItUses()
    {
        Player a = new Player();
        VisualStyle boss = a.styles.add();
        boss.name = "Boss";
        boss.depth = 77;
        a.styles.save();
        CustomMessage olm = a.message("Olm", boss.id);
        olm.phrases = "crystal, *acid*";
        CustomMessage plain = a.message("Plain", 0);
        a.message("Not shared", 1);

        Player b = new Player();
        CustomMessage own = b.message("Mine", 2);
        b.receive(a.sharing.exportMessages(List.of(olm, plain)));

        Assert.assertEquals(3, b.messages.all().size());
        Assert.assertSame("nothing of theirs is replaced", own, b.messages.all().get(0));
        Assert.assertEquals(1, own.slot);
        CustomMessage got = b.messages.all().get(1);
        Assert.assertEquals("Olm", got.name);
        Assert.assertEquals("crystal, *acid*", got.phrases);
        Assert.assertEquals("a new number", 2, got.slot);
        Assert.assertEquals(77, b.styles.find(got.styleId).depth);
        Assert.assertEquals(0, b.messages.all().get(2).styleId);
        Assert.assertEquals("only the style that is used", 4, b.styles.all().size());
        Assert.assertTrue("saved", b.messageStore.data.get("customMessages").contains("Olm"));
    }

    @Test
    public void aStyleTheyAlreadyHaveIsNotAddedAgain()
    {
        Player a = new Player();
        Player b = new Player();
        String same = a.sharing.exportStyles(a.styles.all());
        Assert.assertTrue(b.sharing.read(same).isEmpty());
        b.receive(a.sharing.exportMessages(List.of(a.message("Uses style 3", 3))));
        Assert.assertEquals(3, b.styles.all().size());
        Assert.assertEquals("linked to their own copy", 3, b.messages.all().get(0).styleId);

        a.styles.find(2).tint = 50;
        a.styles.save();
        String changed = a.sharing.exportStyles(List.of(a.styles.find(2)));
        b.receive(changed);
        Assert.assertEquals(4, b.styles.all().size());
        Assert.assertEquals("Style 2 (imported)", b.styles.find(4).name);
        Assert.assertEquals("theirs is untouched", 0, b.styles.find(2).tint);
        Assert.assertTrue("importing it twice adds it once", b.sharing.read(changed).isEmpty());
        Assert.assertSame("nothing starts using it by itself", b.styles.defaultStyle(), b.styles.styleOf(StyleUse.LOW_HEALTH));
    }

    @Test
    public void theDefaultStyleArrivesAsAnotherStyle()
    {
        Player a = new Player();
        Player b = new Player();
        Assert.assertTrue("the same as theirs", b.sharing.read(a.sharing.exportStyles(List.of(a.styles.defaultStyle()))).isEmpty());
        a.styles.defaultStyle().depth = 60;
        a.styles.save();
        b.receive(a.sharing.exportStyles(List.of(a.styles.defaultStyle())));
        Assert.assertEquals(20, b.styles.defaultStyle().depth);
        Assert.assertEquals("Default (imported)", b.styles.find(4).name);
        Assert.assertEquals(60, b.styles.find(4).depth);
    }

    @Test
    public void exportingDoesNotChangeAnything()
    {
        Player a = new Player();
        CustomMessage m = a.message("Olm", 2);
        String saved = a.messageStore.data.get("customMessages");
        a.sharing.exportMessages(a.messages.all());
        a.messages.save();
        Assert.assertEquals(saved, a.messageStore.data.get("customMessages"));
        Assert.assertEquals(1, m.slot);
    }

    @Test
    public void otherTextIsRefused()
    {
        Sharing sharing = new Player().sharing;
        for (String text : new String[]{null, "", "hello", "[]", "{}", "{\"messages\":[{}]}", "{\"combatAuras\":0}", "{\"combatAuras\":1,",
            "{\"combatAuras\":1,\"messages\":5}", "[{\"regionId\":1}]",
            "{\"combatAuras\":1,\"x\":\"" + String.join("", Collections.nCopies(200_000, "a")) + "\"}"})
        {
            Assert.assertNull(sharing.read(text));
        }
        Assert.assertTrue(sharing.read("{\"combatAuras\":1,\"messages\":null,\"styles\":[null]}").isEmpty());
        Assert.assertEquals("from a later version", 1, sharing.read(" {\"combatAuras\":9,\"new\":{},\"messages\":[{\"later\":1}]}\n").messages.size());
    }

    @Test
    public void textFromStrangersIsMadeSafe()
    {
        Player b = new Player();
        String html = "<HTML> <html><img src='http://example.com/x.png'>";
        b.receive("{\"combatAuras\":1,\"messages\":[{\"slot\":2147483647,\"name\":\"" + html + "\",\"styleId\":99,"
            + "\"durationSeconds\":999999,\"iconId\":-5,\"sources\":null},{\"slot\":-4,\"name\":\"a\\nb\"}],"
            + "\"styles\":[{\"id\":-1,\"name\":\"" + html + "\",\"depth\":5000}]}");
        CustomMessage m = b.messages.all().get(0);
        Assert.assertEquals("<img src='http://example.com/x.png'>", m.name);
        Assert.assertFalse(b.styles.find(4).name.toLowerCase().startsWith("<html>"));
        Assert.assertEquals(100, b.styles.find(4).depth);
        Assert.assertEquals(1, m.slot);
        Assert.assertEquals(0, m.styleId);
        Assert.assertEquals(CustomMessage.MAX_DURATION_SECONDS, m.durationSeconds);
        Assert.assertEquals(0, m.iconId);
        Assert.assertEquals("a b", b.messages.all().get(1).name);
        Assert.assertEquals(2, b.messages.all().get(1).slot);
    }

    @Test(timeout = 5000)
    public void aPhraseFullOfWildcardsCannotStallTheGame()
    {
        String phrase = String.join("*", Collections.nCopies(60, "a")) + "*b";
        String line = String.join("", Collections.nCopies(400, "a"));
        Assert.assertFalse(ChatTriggers.matchesForTest(phrase, line));
        Assert.assertTrue(ChatTriggers.matchesForTest(phrase, line + "b"));
        Assert.assertTrue("a later start still counts", ChatTriggers.matchesForTest("ab*ac", "ab ad ab ac"));
        Assert.assertTrue(ChatTriggers.matchesForTest("*need * heals*", "I need some heals now"));
        Assert.assertFalse("in that order only", ChatTriggers.matchesForTest("heals*need", "need heals"));
    }
}

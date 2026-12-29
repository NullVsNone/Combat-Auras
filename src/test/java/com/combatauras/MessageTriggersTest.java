package com.combatauras;

import com.combatauras.config.CombatAurasConfig;
import com.combatauras.message.CustomMessage;
import com.combatauras.message.CustomMessages;
import com.combatauras.message.IconType;
import com.combatauras.message.MessageTrigger;
import com.combatauras.model.MessageSource;
import com.combatauras.model.VisualStyle;
import com.combatauras.settings.Settings;
import com.combatauras.tracker.ChatTriggers;
import com.google.gson.Gson;
import java.awt.Color;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.runelite.api.ChatMessageType;
import org.junit.Assert;
import org.junit.Test;

public class MessageTriggersTest
{
    private static final long SEC = 1_000_000_000L;

    @Test
    public void phrasesAreCommaSeparatedCaseInsensitiveWithWildcards()
    {
        String phrases = "You have been poisoned, the *ground shakes*,  ";
        Assert.assertTrue(ChatTriggers.matchesForTest(phrases, "You have been poisoned!"));
        Assert.assertTrue(ChatTriggers.matchesForTest(phrases, "YOU HAVE BEEN POISONED"));
        Assert.assertTrue(ChatTriggers.matchesForTest(phrases, "Suddenly the cave ground shakes violently."));
        Assert.assertFalse(ChatTriggers.matchesForTest(phrases, "The ground is quiet."));
        Assert.assertFalse("regex characters are literal", ChatTriggers.matchesForTest("a.b", "axb"));
        Assert.assertFalse("blank list matches nothing", ChatTriggers.matchesForTest("", "anything"));
        Assert.assertFalse("a lone * would match every line, so it is ignored", ChatTriggers.matchesForTest("*", "anything"));
    }

    @Test
    public void chatTypesMapToTheirTabs()
    {
        Assert.assertEquals(MessageSource.GAME, MessageSource.of(ChatMessageType.GAMEMESSAGE));
        Assert.assertEquals(MessageSource.GAME, MessageSource.of(ChatMessageType.SPAM));
        Assert.assertEquals(MessageSource.PUBLIC, MessageSource.of(ChatMessageType.PUBLICCHAT));
        Assert.assertEquals(MessageSource.CLAN, MessageSource.of(ChatMessageType.CLAN_CHAT));
        Assert.assertEquals(MessageSource.FRIENDS_CHAT, MessageSource.of(ChatMessageType.FRIENDSCHAT));
        Assert.assertEquals(MessageSource.NPC, MessageSource.of(ChatMessageType.NPC_SAY));
        Assert.assertNull("your own outgoing PMs never trigger", MessageSource.of(ChatMessageType.PRIVATECHATOUT));
    }

    @Test
    public void matchingMessageShowsForItsDurationOnItsChosenChannelsOnly()
    {
        CustomMessage olm = message(2, m ->
        {
            m.phrases = "special attack, *olm*";
            m.sources = EnumSet.of(MessageSource.CLAN, MessageSource.GAME);
            m.durationSeconds = 3;
        });
        List<MessageTrigger> list = triggers(message(1, m -> m.phrases = "something else"), olm);
        MessageTrigger t2 = list.get(1);
        ChatTriggers triggers = new ChatTriggers();
        long t = 50 * SEC;

        triggers.onChatMessage(ChatMessageType.PUBLICCHAT, "spec special attack now", list, t);
        Assert.assertFalse("public chat is not one of its channels", triggers.isShowing(t2, t));

        triggers.onChatMessage(ChatMessageType.CLAN_CHAT, "Great Olm is up", list, t);
        Assert.assertTrue(triggers.isShowing(t2, t + SEC));
        Assert.assertFalse("other messages stay off", triggers.isShowing(list.get(0), t + SEC));
        Assert.assertFalse(triggers.isShowing(t2, t + 3 * SEC));

        triggers.onChatMessage(ChatMessageType.GAMEMESSAGE, "Your special attack is ready", list, t + 10 * SEC);
        triggers.onChatMessage(ChatMessageType.GAMEMESSAGE, "Your special attack is ready", list, t + 12 * SEC);
        Assert.assertTrue("a repeat match restarts the duration", triggers.isShowing(t2, t + 14 * SEC));

        olm.enabled = false;
        List<MessageTrigger> off = triggers(olm);
        Assert.assertFalse("switching it off ends it", triggers.isShowing(off.get(0), t + 14 * SEC));
        triggers.onChatMessage(ChatMessageType.GAMEMESSAGE, "special attack", off, t + 20 * SEC);
        Assert.assertFalse(triggers.isShowing(off.get(0), t + 20 * SEC));
    }

    @Test
    public void pluginMessagesNameAMessageByNumber()
    {
        Assert.assertEquals(1, ChatTriggers.requestedSlot("combatauras", "notify", Map.of("slot", 1)));
        Assert.assertEquals("any number of messages", 40, ChatTriggers.requestedSlot("combatauras", "notify", Map.of("slot", 40)));
        Assert.assertEquals("unknown keys are ignored", 2,
            ChatTriggers.requestedSlot("combatauras", "notify", Map.of("slot", 2, "later", "x")));
        Assert.assertEquals("JSON numbers arrive as doubles (Watchdog's Plugin Message)", 1,
            ChatTriggers.requestedSlot("combatauras", "notify", Map.of("slot", 1.0)));
        Assert.assertEquals(3, ChatTriggers.requestedSlot("combatauras", "notify", Map.of("slot", 3L)));

        Assert.assertEquals("another plugin's message", -1, ChatTriggers.requestedSlot("dink", "notify", Map.of("slot", 1)));
        Assert.assertEquals("unknown name", -1, ChatTriggers.requestedSlot("combatauras", "other", Map.of("slot", 1)));
        Assert.assertEquals("no slot", -1, ChatTriggers.requestedSlot("combatauras", "notify", Collections.emptyMap()));
        Assert.assertEquals(-1, ChatTriggers.requestedSlot("combatauras", "notify", null));
        for (Object bad : new Object[]{0, -1, Integer.MIN_VALUE, "1", 1.5, 0.9, 3.1, Double.NaN,
            Double.POSITIVE_INFINITY, (1L << 32) + 1, true})
        {
            Assert.assertEquals("slot " + bad, -1, ChatTriggers.requestedSlot("combatauras", "notify", Map.of("slot", bad)));
        }
    }

    @Test
    public void pluginRequestShowsOnlyMessagesThatAreOnAndAllowIt()
    {
        List<MessageTrigger> list = triggers(message(1, m -> m.durationSeconds = 3), message(2, m -> m.fromPlugins = false),
            message(3, m -> m.enabled = false));
        ChatTriggers triggers = new ChatTriggers();
        long t = 50 * SEC;
        for (int slot = 1; slot <= 4; slot++)
        {
            triggers.onPluginRequest(slot, list, t);
        }
        Assert.assertTrue("no phrases needed", triggers.isShowing(list.get(0), t + SEC));
        Assert.assertFalse("not allowed", triggers.isShowing(list.get(1), t + SEC));
        Assert.assertFalse("switched off", triggers.isShowing(list.get(2), t + SEC));

        triggers.onPluginRequest(1, list, t + 2 * SEC);
        Assert.assertTrue("sending again restarts the duration", triggers.isShowing(list.get(0), t + 4 * SEC));
        Assert.assertFalse("ends after the message's own duration", triggers.isShowing(list.get(0), t + 5 * SEC));
    }

    @Test
    public void previewShowsEvenASwitchedOffMessageOnce()
    {
        MessageTrigger off = triggers(message(1, m -> m.enabled = false)).get(0);
        ChatTriggers triggers = new ChatTriggers();
        triggers.preview(1, SEC);
        Assert.assertTrue(triggers.isPreviewing(off));
        Assert.assertTrue(triggers.isShowing(off, 3 * SEC));
        Assert.assertFalse(triggers.isShowing(off, 7 * SEC));
        Assert.assertFalse(triggers.isPreviewing(off));
    }

    // ---------------------------------------------------------------- saving, profiles, the old sections

    @Test
    public void messagesSurviveARestartWithTheirSettings()
    {
        FakeStorage store = new FakeStorage();
        CustomMessages first = messages(store, true);
        first.load();
        Assert.assertTrue("starts empty", first.all().isEmpty());
        CustomMessage m = first.add();
        m.name = "Olm";
        m.phrases = "crystal, *acid*";
        m.sources = EnumSet.of(MessageSource.NPC, MessageSource.CLAN);
        m.color = 0x80112233;
        m.style = VisualStyle.STYLE_2;
        m.iconType = IconType.ITEM;
        m.iconId = 23685;
        first.save();
        Assert.assertFalse("our own save is not news to the panel", first.load());

        CustomMessages second = messages(store, true);
        Assert.assertTrue(second.load());
        CustomMessage read = second.all().get(0);
        Assert.assertEquals("Olm", read.name);
        Assert.assertEquals("crystal, *acid*", read.phrases);
        Assert.assertEquals(EnumSet.of(MessageSource.NPC, MessageSource.CLAN), read.sources);
        Assert.assertEquals(0x80112233, read.color);
        MessageTrigger t = second.triggers().get(0);
        Assert.assertEquals(VisualStyle.STYLE_2.ordinal(), t.style);
        Assert.assertEquals(23685, t.itemId);
        Assert.assertEquals("an item icon is not also a sprite", 0, t.spriteId);
        CustomMessages off = messages(store, false);
        off.load();
        Assert.assertTrue("switched off: nothing listens", off.triggers().isEmpty());
        Assert.assertEquals("but they are kept", 1, off.all().size());
    }

    @Test
    public void numbersAreNotReusedWhileAHigherOneExists()
    {
        CustomMessages messages = messages(new FakeStorage(), true);
        messages.load();
        messages.add();
        CustomMessage two = messages.add();
        messages.add();
        messages.remove(two);
        Assert.assertEquals(4, messages.add().slot);
    }

    @Test
    public void damagedOrNewerDataIsTolerated()
    {
        FakeStorage store = new FakeStorage();
        store.data.put("customMessages", "[{\"slot\":1,\"name\":null,\"sources\":[\"GAME\",\"FUTURE\"],"
            + "\"style\":\"STYLE_99\",\"durationSeconds\":-4,\"later\":true},null,{\"slot\":1}]");
        CustomMessages messages = messages(store, true);
        messages.load();
        Assert.assertEquals(2, messages.all().size());
        CustomMessage m = messages.all().get(0);
        Assert.assertEquals("Message 1", m.name);
        Assert.assertEquals(EnumSet.of(MessageSource.GAME), m.sources);
        Assert.assertEquals(VisualStyle.GLOBAL, m.style);
        Assert.assertEquals(1, m.durationSeconds);
        Assert.assertEquals("missing settings keep their default", 5, messages.all().get(1).durationSeconds);
        Assert.assertEquals("a duplicate number is replaced", 2, messages.all().get(1).slot);

        store.data.put("customMessages", "not json");
        Assert.assertTrue(messages.load());
        Assert.assertTrue(messages.all().isEmpty());
        Assert.assertEquals("unreadable data is left alone", "not json", store.data.get("customMessages"));
    }

    @Test
    public void theOldMessageSectionsCarryOver()
    {
        FakeStorage store = new FakeStorage();
        store.data.put("message2Enabled", "true");
        store.data.put("message2Text", "need heals");
        store.data.put("message2Sources", "[\"CLAN\",\"PUBLIC\"]");
        store.data.put("message2Color", String.valueOf(0x64FF0000));
        store.data.put("message2VisualStyle", "STYLE_3");
        store.data.put("message3Text", "kept but off");
        CustomMessages messages = messages(store, true);
        messages.load();
        Assert.assertEquals("untouched sections are not carried over", 2, messages.all().size());
        CustomMessage m = messages.all().get(0);
        Assert.assertEquals("keeps its number for other plugins", 2, m.slot);
        Assert.assertTrue(m.enabled);
        Assert.assertEquals("need heals", m.phrases);
        Assert.assertEquals(EnumSet.of(MessageSource.CLAN, MessageSource.PUBLIC), m.sources);
        Assert.assertEquals(0x64FF0000, m.color);
        Assert.assertEquals(VisualStyle.STYLE_3, m.style);
        Assert.assertFalse(messages.all().get(1).enabled);
        Assert.assertEquals("the feature is switched on for them", "true", store.data.get("customMessagesPanel"));

        store.data.clear();
        store.data.put("message1Enabled", "true");
        CustomMessages defaults = messages(store, true);
        defaults.load();
        Assert.assertEquals("a setting never changed keeps its old default",
            EnumSet.of(MessageSource.PUBLIC, MessageSource.FRIENDS_CHAT), defaults.all().get(0).sources);

        defaults.remove(defaults.all().get(0));
        CustomMessages later = messages(store, true);
        later.load();
        Assert.assertTrue("deleted ones do not come back", later.all().isEmpty());
    }

    private static CustomMessage message(int slot, Consumer<CustomMessage> edit)
    {
        CustomMessage m = new CustomMessage();
        m.slot = slot;
        edit.accept(m);
        return m;
    }

    private static List<MessageTrigger> triggers(CustomMessage... messages)
    {
        return Arrays.stream(messages).map(MessageTrigger::new).collect(Collectors.toList());
    }

    private static CustomMessages messages(FakeStorage store, boolean on)
    {
        return new CustomMessages(store, new Settings(new CombatAurasConfig()
        {
            @Override
            public boolean customMessagesPanel() { return on; }
        }), new Gson());
    }

    /** Config values as RuneLite stores them: text, numbers for colors, names for enums, JSON for sets. */
    private static final class FakeStorage implements CustomMessages.Storage
    {
        private final Map<String, String> data = new HashMap<>();

        @Override
        @SuppressWarnings({"unchecked", "rawtypes"})
        public <T> T get(String key, Class<T> type)
        {
            String value = data.get(key);
            if (value == null || type == String.class)
            {
                return (T) value;
            }
            if (type == Color.class)
            {
                return (T) new Color(Integer.parseInt(value), true);
            }
            if (type.isEnum())
            {
                return (T) Enum.valueOf((Class) type, value);
            }
            return new Gson().fromJson(value, type);
        }

        @Override
        public <T> void set(String key, T value)
        {
            data.put(key, String.valueOf(value));
        }
    }
}

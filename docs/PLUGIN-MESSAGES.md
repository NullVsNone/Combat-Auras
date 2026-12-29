# Showing custom messages from other plugins

Other RuneLite plugins can show the custom messages you set up in Combat Auras.

- [Using it with Watchdog](#using-it-with-watchdog): no coding needed
- [For plugin developers](#for-plugin-developers): the message format

## Using it with Watchdog

A [Watchdog](https://github.com/adamk33n3r/runelite-watchdog) alert can show a custom message, with no coding:

1. In Combat Auras' settings, turn on *Enable custom messages (sidepanel)*.
2. Open the Combat Auras button in the sidebar, pick **Messages**, click the **+**, and note the message's *Slot number*.
3. In Watchdog, add a **Plugin Message** action (under *Advanced*) to your alert.
4. Set *Namespace* to `combatauras`, *Method* to `notify` and *Data (JSON)* to `{"slot": 1}`, with your slot number.

## For plugin developers

Your plugin can show one of the user's **custom messages** by posting RuneLite's
[`PluginMessage`](https://github.com/runelite/runelite/blob/master/runelite-client/src/main/java/net/runelite/client/events/PluginMessage.java)
event. You don't need a dependency on Combat Auras; if it isn't installed, nothing happens.

```java
@Inject
private EventBus eventBus;

// Shows the custom message with slot number 1
eventBus.post(new PluginMessage("combatauras", "notify", Map.of("slot", 1)));
```

| Part | Value |
| --- | --- |
| Namespace | `combatauras` |
| Name | `notify` |
| `slot` (required) | Whole number, 1 or higher: the message's *Slot number* in the side panel |

Imports: `net.runelite.client.eventbus.EventBus`, `net.runelite.client.events.PluginMessage` and `java.util.Map`.

**What your users need to do:** turn on *Enable custom messages (sidepanel)*, which is off by default, then add a
message in the side panel and give your plugin its *Slot number*. *Allow other plugins* is on by default. No
words to watch for are needed.

**How it behaves**

- The user's settings decide the color, icon, duration, pulse and visual style. A message can't change them.
- Sending again while the message is up restarts its duration. Post when something happens, not on every tick.
- You can post from any thread.
- A message only shows while logged in, and is cleared by a login or world hop.
- You get no reply. A wrong `slot` is ignored and logged at debug level; a slot with no message, or one that is off
  or doesn't allow other plugins, is ignored silently.
- Let your users choose the slot, since every user's messages are their own. A message keeps its number for as long as it exists.

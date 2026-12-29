package com.combatauras.panel;

import com.combatauras.message.IconType;
import com.combatauras.render.ProceduralRenderer;
import java.awt.image.BufferedImage;
import java.util.function.BiConsumer;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.util.AsyncBufferedImage;

/** Looks up the icon behind an item or sprite ID for the panel's preview. */
@Singleton
public class IconLoader
{
    static final int SIZE = 28;

    private final Client client;
    private final ClientThread clientThread;
    private final ItemManager itemManager;
    private final SpriteManager spriteManager;

    @Inject
    public IconLoader(Client client, ClientThread clientThread, ItemManager itemManager, SpriteManager spriteManager)
    {
        this.client = client;
        this.clientThread = clientThread;
        this.itemManager = itemManager;
        this.spriteManager = spriteManager;
    }

    /** @param result gets the icon (null when the ID has none) and its name, on the Swing thread */
    void load(IconType type, int id, BiConsumer<BufferedImage, String> result)
    {
        clientThread.invokeLater(() ->
        {
            if (type == IconType.ITEM && id > 0 && id < client.getItemCount())
            {
                String name = itemManager.getItemComposition(id).getName();
                AsyncBufferedImage image = itemManager.getImage(id);
                image.onLoaded(() -> deliver(image, name, result));
            }
            else if (type == IconType.SPRITE && id > 0)
            {
                BufferedImage image = spriteManager.getSprite(id, 0);
                deliver(image, image == null ? "No such sprite" : "Sprite " + id, result);
            }
            else
            {
                deliver(null, id <= 0 ? "Enter an ID" : "No such item", result);
            }
        });
    }

    private static void deliver(BufferedImage image, String name, BiConsumer<BufferedImage, String> result)
    {
        BufferedImage scaled = image == null ? null : ProceduralRenderer.scalePreserveAspect(image, SIZE);
        SwingUtilities.invokeLater(() -> result.accept(scaled, name));
    }
}

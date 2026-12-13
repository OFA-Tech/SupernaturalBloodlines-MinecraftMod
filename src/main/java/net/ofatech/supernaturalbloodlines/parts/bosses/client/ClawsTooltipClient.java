package net.ofatech.supernaturalbloodlines.parts.bosses.client;

import net.minecraft.client.Minecraft;
import net.ofatech.supernaturalbloodlines.parts.bosses.item.MemoryClawsItem;

/** Tells the Memory Claws' tooltip who reads it (the client's player). Client only: a dedicated server must never load the client player class. */
public final class ClawsTooltipClient {
    private ClawsTooltipClient() {
    }

    public static void install() {
        MemoryClawsItem.viewer(() -> Minecraft.getInstance().player);
    }
}

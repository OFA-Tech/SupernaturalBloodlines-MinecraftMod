package net.ofatech.supernaturalbloodlines.parts.mimicry.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import net.ofatech.supernaturalbloodlines.parts.mimicry.net.MimicNet;
import net.ofatech.supernaturalbloodlines.shared.hub.HubHooks;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicClientView;

/** Client side of the mimicry part. Only named from a client. */
public final class MimicryClient {
    private MimicryClient() {
    }

    public static void register(IEventBus modBus) {
        MimicClientView.installSender(text -> PacketDistributor.sendToServer(new MimicNet.AssumeRequest(text)));
        MimicClientView.installOpener(() -> {
            if (!HubHooks.openAppearance()) {
                Minecraft.getInstance().gui.setOverlayMessage(Component.translatable("supernaturalbloodlines.mimicry.no_hub"), false);
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> MimicClientView.clear());
    }
}

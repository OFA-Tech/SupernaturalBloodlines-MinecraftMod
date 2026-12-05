package net.ofatech.supernaturalbloodlines.parts.raceforms.client;

import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.parts.raceforms.net.FormNet;
import net.ofatech.supernaturalbloodlines.shared.raceform.FormClientView;

/** Client side of the race forms part. Only named from a client. */
public final class RaceFormsClient {
    private RaceFormsClient() {
    }

    public static void register() {
        FormClientView.installSender(form -> PacketDistributor.sendToServer(new FormNet.SwitchRequest((byte) (form == Form.HUMAN ? 1 : 0))));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> FormClientView.clear());
    }
}

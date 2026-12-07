package net.ofatech.supernaturalbloodlines.compat.voicechat;

import de.maxhenkel.voicechat.api.ForgeVoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.Part;
import net.ofatech.supernaturalbloodlines.parts.artifacts.AshDagger;
import net.ofatech.supernaturalbloodlines.parts.species.original.Downed;

/**
 * Simple Voice Chat (optional, its plugin API is meant to be compiled against): a snapped, dying, downed or Desiccated player says nothing (R721). Voice chat finds
 * the plugin by its own annotation scan, so this class loads only with it; a microphone packet is dropped on the server before anyone hears it.
 */
@ForgeVoicechatPlugin
public final class SbVoicechatPlugin implements VoicechatPlugin {
    @Override
    public String getPluginId() {
        return SupernaturalBloodlines.MODID;
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        if (!ModList.get().isLoaded("voicechat")) {
            return;
        }
        registration.registerEvent(MicrophonePacketEvent.class, SbVoicechatPlugin::onMicrophone);
    }

    private static void onMicrophone(MicrophonePacketEvent e) {
        VoicechatConnection sender = e.getSenderConnection();
        if (sender == null || sender.getPlayer() == null || !(sender.getPlayer().getPlayer() instanceof ServerPlayer p)) {
            return;
        }
        boolean downed = EnabledParts.isEnabled(Part.SPECIES.configKey()) && Downed.isDowned(p);
        boolean desiccated = EnabledParts.isEnabled(Part.ARTIFACTS.configKey()) && AshDagger.isDesiccated(p);
        if (VoiceRules.silent(downed, desiccated)) {
            e.cancel();
        }
    }
}

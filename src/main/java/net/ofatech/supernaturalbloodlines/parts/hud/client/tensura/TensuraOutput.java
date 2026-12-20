package net.ofatech.supernaturalbloodlines.parts.hud.client.tensura;

import dev.architectury.networking.NetworkManager;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.storage.ability.AbilitySlot;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.parts.hud.client.HudSend;
import net.ofatech.supernaturalbloodlines.parts.hud.tensura.SkillScroll;
import org.jetbrains.annotations.Nullable;

/**
 * The client half of the skill output key: sends ManasCore's scroll packet for the skill in a Tensura-mode slot, after the same {@code canScroll} check ManasCore's own scroll
 * listener makes. Linked to Tensura: reached only after {@code ModList.isLoaded("tensura")}.
 */
public final class TensuraOutput {
    private static final String KEY = "supernaturalbloodlines.hud.output.";

    private TensuraOutput() {
    }

    /** @return the action-bar note when nothing was sent, null when the packet went */
    @Nullable
    public static Component scroll(LocalPlayer p, int hudSlot, int notches) {
        if (hudSlot < 0 || RaceSlot.pinned(hudSlot)) {
            return Component.translatable(KEY + "no_slot");
        }
        AbilitySlot slot = TensuraSlots.slot(p, hudSlot);
        if (slot == null || slot.isEmpty() || slot.getSkill() == null) {
            return Component.translatable(KEY + "no_slot");
        }
        ManasSkillInstance inst = SkillAPI.getSkillsFrom(p).getSkill(slot.getSkill()).orElse(null);
        if (inst == null || !SkillScroll.declares(inst.getSkill())) {
            return Component.translatable(KEY + "none", slot.getSkill().getName());
        }
        if (!inst.canScroll(p, slot.getMode())) {
            return Component.translatable(KEY + "not_now", slot.getSkill().getName());
        }
        if (HudSend.connected()) {
            NetworkManager.sendToServer(SkillScroll.packet(inst.getSkillId(), slot.getMode(), notches));
        }
        return null;
    }
}

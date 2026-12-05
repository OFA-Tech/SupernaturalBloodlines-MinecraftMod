package net.ofatech.supernaturalbloodlines.compat.jade;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.block.CocoonBlock;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FormService;
import net.ofatech.supernaturalbloodlines.shared.compat.JadeShare;

/** The cocoon line of the viewer: whether the form that route opens is already theirs. Only with the race forms part on. */
final class CocoonSource {
    private CocoonSource() {
    }

    static CompoundTag collect(ServerPlayer viewer) {
        return JadeShare.writeCocoon(FormService.state(viewer).humanUnlocked().contains(CocoonBlock.ROUTE));
    }
}

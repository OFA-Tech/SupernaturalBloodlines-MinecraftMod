package net.ofatech.supernaturalbloodlines.parts.mimicry;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicRules;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicState;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicSaved;

/** The black mist: while a form is held it soaks damage before health does. Damage that bypasses invulnerability (the void, a kill command) is not soaked. */
public final class MistShield {
    private MistShield() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                float rest = soak(p, e.getSource(), e.getAmount());
                if (rest <= 0.0f) {
                    e.setCanceled(true);
                } else {
                    e.setAmount(rest);
                }
            }
        });
    }

    /** Takes what the mist can of the blow and returns what is left for the player's health. */
    public static float soak(ServerPlayer p, DamageSource source, float amount) {
        MimicState s = p.getData(MimicSaved.STATE);
        if (s.current().isEmpty() || s.shield() <= 0.0 || amount <= 0.0f || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return amount;
        }
        MimicRules.Soak k = MimicRules.soak(s.shield(), amount);
        boolean gone = k.shieldLeft() <= 0.0;
        p.setData(MimicSaved.STATE, gone ? MimicRules.afterShieldGone(s, p.level().getGameTime()) : s.withShield(k.shieldLeft(), s.mistEndedAt()));
        if (gone) {
            p.displayClientMessage(Component.translatable("supernaturalbloodlines.mimicry.mist_gone"), true);
        }
        return (float) k.remaining();
    }
}

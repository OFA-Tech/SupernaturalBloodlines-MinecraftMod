package net.ofatech.supernaturalbloodlines.mixin.supernatural;

import java.lang.reflect.Method;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.ofatech.supernaturalbloodlines.core.skillmap.ShowLocks;
import net.ofatech.supernaturalbloodlines.parts.supernatural.skill.ModSkillService;
import net.ofatech.supernaturalbloodlines.parts.supernatural.vampireside.VampireSide;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * R520: Vampirism's unlock click ({@code ServerboundUnlockSkillPacket}, which names no faction) always lands on the sender's current faction player. A hybrid type is
 * in the Werewolves faction, so a click on a vampire skill in the vampire tree would find no such skill. This takes that one case over: a vampire-faction skill from a
 * player whose current faction is not the vampires goes to {@link VampireSide#unlock}; every other click is Vampirism's, untouched. The skill id decides, so there is
 * nothing to remember between the screen and the click. The packet class is not in the API jar, so it is read through its {@code skillId()} accessor.
 * R561: with {@code show_accurate_skills} on, every click is taken over and sent through {@link ModSkillService#unlockAny}, so a locked skill cannot be bought from Vampirism's
 * own screen either.
 */
@Mixin(targets = "de.teamlapen.vampirism.server.ServerPayloadHandler")
public abstract class SkillUnlockMixin {
    private static volatile Method skillIdMethod;

    @Inject(method = "handleUnlockSkillPacket", at = @At("HEAD"), cancellable = true, require = 0)
    private void supernaturalbloodlines$hybridUnlock(@Coerce Object packet, IPayloadContext context, CallbackInfo ci) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        ResourceLocation id = skillId(packet);
        if (id != null && ShowLocks.on()) {
            // R561-R562: with show_accurate_skills on every click goes through our unlock route, which asks the same handlers (a locked skill is refused, a child of a locked parent is allowed)
            context.enqueueWork(() -> {
                ModSkillService.unlockAny(player, id.toString());
            });
            ci.cancel();
        } else if (id != null && VampireSide.claims(player, id)) {
            context.enqueueWork(() -> {
                VampireSide.unlock(player, id);
            });
            ci.cancel();
        }
    }

    private static ResourceLocation skillId(Object packet) {
        try {
            Method m = skillIdMethod;
            if (m == null) {
                m = packet.getClass().getMethod("skillId");
                skillIdMethod = m;
            }
            return (ResourceLocation) m.invoke(packet);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null; // not a packet we know: Vampirism handles it
        }
    }
}

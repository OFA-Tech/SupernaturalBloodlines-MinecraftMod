package net.ofatech.supernaturalbloodlines.parts.speciesrites.rite;

import net.ofatech.supernaturalbloodlines.shared.rite.RiteTell;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Optional;
import net.favouriteless.enchanted.api.circle_magic.RiteFactory;
import net.favouriteless.enchanted.common.enchanted.circle_magic.rites.Rite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineContext;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineEvent;
import net.ofatech.supernaturalbloodlines.core.bloodline.MagicGenes;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalAccess;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalState;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineRules;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Outcome;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesContext;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.rite.RiteTargets;

/**
 * Rite of Ancestral Calling (R60, R511): the player on the circle becomes a witch or a siphoner. With no magic gene it is the old roll, a siphoner
 * with the config chance {@code siphoner_chance}, else a witch, so nobody is locked out. A carrier of the Witch or the Siphoner gene gets that
 * result for sure, and a small bonus ({@link #CARRIER_SP} skill point). The roll uses the level's random; the rules decide who may (no vampires,
 * no hunters, no second species), and a refusal is shown to the caster before anything changes.
 */
public record AncestralCallingRiteFactory() implements RiteFactory {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "ancestral_calling");
    public static final MapCodec<AncestralCallingRiteFactory> CODEC = MapCodec.unit(AncestralCallingRiteFactory::new);
    /** Lead's pick: the small bonus of answering the call with the gene for it. */
    public static final int CARRIER_SP = 1;

    public static BloodlineEvent pick(RandomSource random, MagicGenes genes, double siphonerChance) {
        return MagicGenes.calling(genes, random.nextDouble(), siphonerChance);
    }

    /** Whether {@code before} carried the gene of the species the rite made: the bonus is for them. */
    static boolean carried(BloodlineState before, BloodlineEvent event) {
        return event == BloodlineEvent.ANCESTRAL_CALLING_WITCH ? before.magic().witch() : before.magic().siphoner();
    }

    private static void bonus(ServerPlayer target) {
        if (EnabledParts.isEnabled("supernatural")) {
            SupernaturalState s = SupernaturalAccess.get(target);
            SupernaturalAccess.set(target, s.toBuilder().sp(s.sp() + CARRIER_SP).spEarned(s.spEarned() + CARRIER_SP).build());
        }
    }

    @Override
    public Rite create(Rite.BaseRiteParams base, Rite.RiteParams params) {
        return new AncestralCallingRite(base, params);
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public List<ItemStack> getOutputs() {
        return List.of();
    }

    private static final class AncestralCallingRite extends Rite {
        AncestralCallingRite(BaseRiteParams base, RiteParams params) {
            super(base, params);
        }

        @Override
        protected boolean onStart(RiteParams params) {
            Optional<ServerPlayer> found = RiteTargets.centrePlayerOrCaster(this, params, level);
            if (found.isEmpty()) {
                return cancel(); // silent: no player on the centre
            }
            ServerPlayer target = found.get();
            BloodlineState before = BloodlineAccess.get(target);
            BloodlineEvent event = pick(level.random, before.magic(), SpeciesConfig.siphonerChance());
            BloodlineContext ctx = SpeciesContext.of(target, null);
            Outcome preview = BloodlineRules.apply(before, event, ctx);
            if (preview.refused()) {
                ServerPlayer caster = RiteTargets.performer(findEntity(params.caster), params.caster, target).orElse(null);
            if (caster == null) {
                return cancel(); // silent: the performer left: only the performer may stand for themselves, so nobody is asked and nobody is changed
            }
                RiteTargets.refuseAbout(caster, target, preview.refusalKey()); // what the one on the centre already is stays theirs to hear
                return cancel();
            }
            BloodlineAccess.applyEvent(target, event, ctx);
            if (carried(before, event)) {
                bonus(target);
            }
            return false;
        }
    }
}

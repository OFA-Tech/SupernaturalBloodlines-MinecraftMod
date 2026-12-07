package net.ofatech.supernaturalbloodlines.parts.speciesrites.rite;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import java.util.List;
import java.util.Optional;
import net.favouriteless.enchanted.api.circle_magic.RiteFactory;
import net.favouriteless.enchanted.common.enchanted.circle_magic.rites.Rite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.hunter.PhoenixRules;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.phoenix.EightLivesRuntime;
import net.ofatech.supernaturalbloodlines.parts.species.phoenix.PhoenixRegistries;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.rite.RiteTargets;
import net.ofatech.supernaturalbloodlines.shared.rite.RiteTell;

/**
 * The two hunter rites (R827, R828): {@code forge_phoenix_sword} (the performer must be a Vampirism hunter; the sword appears above the circle) and
 * {@code eight_lives} (the one on the centre, the caster if nobody stands there, must be a hunter of level {@value PhoenixRules#EIGHT_LIVES_MIN_LEVEL} or
 * more, with no lives yet; someone else on the centre must sneak to accept). A refusal gives the ingredients back.
 */
public record HunterRiteFactory(String action) implements RiteFactory {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "hunter_rite");
    public static final String FORGE = PhoenixRules.FORGE;
    public static final String GIVEN = "supernaturalbloodlines.rite.phoenix.given";
    public static final MapCodec<HunterRiteFactory> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.fieldOf("action").forGetter(HunterRiteFactory::action)).apply(i, HunterRiteFactory::new));

    @Override
    public Rite create(Rite.BaseRiteParams base, Rite.RiteParams params) {
        return new HunterRite(base, params, action);
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public List<ItemStack> getOutputs() {
        return FORGE.equals(action) ? List.of(new ItemStack(PhoenixRegistries.PHOENIX_SWORD.get())) : List.of();
    }

    private static String refusalFor(String action, ServerPlayer p) {
        var handler = VampirismAPI.factionPlayerHandler(p);
        return PhoenixRules.gate(action, handler.isInFaction(VReference.HUNTER_FACTION), handler.getCurrentLevel(), PhoenixRegistries.lives(p),
                FORGE.equals(action) ? SpeciesConfig.phoenixSword() : SpeciesConfig.eightLives());
    }

    private static final class HunterRite extends Rite {
        private final String action;

        HunterRite(BaseRiteParams base, RiteParams params, String action) {
            super(base, params);
            this.action = action;
        }

        @Override
        protected boolean onStart(RiteParams params) {
            Optional<ServerPlayer> found = RiteTargets.centrePlayerOrCaster(this, params, level);
            if (found.isEmpty()) {
                return cancel(); // silent: no player on the centre
            }
            ServerPlayer target = found.get();
            ServerPlayer caster = RiteTargets.performer(findEntity(params.caster), params.caster, target).orElse(null);
            if (caster == null) {
                return cancel(); // silent: the performer left
            }
            if (FORGE.equals(action)) {
                String refusal = refusalFor(action, caster);
                if (refusal != null) {
                    RiteTell.refuse(caster, refusal);
                    return cancel();
                }
                level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, new ItemStack(PhoenixRegistries.PHOENIX_SWORD.get())));
                return false;
            }
            RiteTargets.Told asked = RiteTargets.consentAnswer(caster == target, target.isShiftKeyDown(), RiteTargets.SNEAK_TO_ACCEPT);
            if (asked != null) {
                RiteTargets.tell(caster, target, asked);
                return cancel();
            }
            String refusal = refusalFor(action, target);
            if (refusal != null) {
                RiteTargets.refuseAbout(caster, target, refusal);
                return cancel();
            }
            EightLivesRuntime.grant(target);
            RiteTell.say(target, GIVEN);
            return false;
        }
    }
}

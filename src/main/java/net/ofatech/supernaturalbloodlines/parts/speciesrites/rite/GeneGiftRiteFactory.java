package net.ofatech.supernaturalbloodlines.parts.speciesrites.rite;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.favouriteless.enchanted.api.circle_magic.RiteFactory;
import net.favouriteless.enchanted.common.enchanted.circle_magic.rites.Rite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.core.bloodline.WolfState;
import net.ofatech.supernaturalbloodlines.core.moon.MoonRule;
import net.ofatech.supernaturalbloodlines.core.rite.GeneGiftRules;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;
import net.ofatech.supernaturalbloodlines.parts.species.item.BloodStamp;
import net.ofatech.supernaturalbloodlines.parts.species.item.SiresBloodItem;
import net.ofatech.supernaturalbloodlines.parts.species.sireline.SireCall;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.rite.FactionRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.rite.RiteTargets;
import net.ofatech.supernaturalbloodlines.shared.rite.RiteTell;

/**
 * The rites that give a gene (R513, R515): Kindred Magic (Witch), the Drained Vessel (Siphoner), the Moonblood (werewolf) and the Old Blood (Vampire
 * lineage). The player on the centre is the subject (a subject who is not the caster must sneak to accept); the caster's kind, the gene the subject
 * already holds and (for the Moonblood and the Old Blood) the blood decide whether it goes ahead, in {@link GeneGiftRules}. A refusal returns the ingredients and changes nothing; what it says about the
 * subject goes to the subject only. A success gives the gene, reveals it to the subject and tells them. The doppelgänger and the Ripper are not
 * giftable.
 */
public record GeneGiftRiteFactory(String gene, boolean requiresFullMoon) implements RiteFactory {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "gene_gift");
    public static final String GIVEN = "supernaturalbloodlines.gene.gift.";
    public static final MapCodec<GeneGiftRiteFactory> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.fieldOf("gene").forGetter(GeneGiftRiteFactory::gene),
            // unlike the faction rites, a gift needs no full moon unless its file says so: the cost is in the ingredients and the power
            Codec.BOOL.optionalFieldOf("requires_full_moon", false).forGetter(GeneGiftRiteFactory::requiresFullMoon)
    ).apply(i, GeneGiftRiteFactory::new));

    @Override
    public Rite create(Rite.BaseRiteParams base, Rite.RiteParams params) {
        return new GeneGiftRite(base, params, gene, requiresFullMoon);
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public List<ItemStack> getOutputs() {
        return List.of();
    }

    /** A werewolf of any rank, or a hybrid: someone whose blood carries the moon. */
    static boolean isWerewolf(BloodlineState s) {
        return s.wolf().lineage() != WolfState.Lineage.NONE || s.species().hybridType();
    }

    private static final class GeneGiftRite extends Rite {
        private final String gene;
        private final boolean requiresFullMoon;

        GeneGiftRite(BaseRiteParams base, RiteParams params, String gene, boolean requiresFullMoon) {
            super(base, params);
            this.gene = gene;
            this.requiresFullMoon = requiresFullMoon;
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
            if (!GeneGiftRules.giftable(gene)) {
                return refuse(caster, GeneGiftRules.WRONG_CASTER); // a datapack naming a lore-locked gene gives nothing
            }
            if (requiresFullMoon && !MoonRule.nightFor(true, level.dimensionType().hasFixedTime(), level.getMoonPhase(), level.getDayTime(),
                    net.ofatech.supernaturalbloodlines.shared.moon.EclipseFeed.active(level.getServer()))) {
                return refuse(caster, FactionRiteFactory.NEEDS_FULL_MOON);
            }
            BloodlineState casterState = BloodlineAccess.get(caster);
            if (!GeneGiftRules.casterMay(gene, casterState.species(), isWerewolf(casterState))) {
                return refuse(caster, GeneGiftRules.WRONG_CASTER);
            }
            if (Genes.WEREWOLF.equals(gene) && !moonBlood(params)) {
                return refuse(caster, GeneGiftRules.NO_BLOOD);
            }
            if (Genes.VAMPIRE_LINEAGE.equals(gene) && !oldBlood(params)) {
                return refuse(caster, GeneGiftRules.NOT_OLD_ENOUGH); // says nothing of what the bottle is
            }
            boolean forced = ForcedRites.forces(caster, target); // someone who cannot resist is not asked (R516)
            RiteTargets.Told asked = RiteTargets.consentAnswer(caster == target, target.isShiftKeyDown() || forced, RiteTargets.SNEAK_TO_ACCEPT);
            if (asked != null) {
                RiteTargets.tell(caster, target, asked);
                return cancel();
            }
            String refusal = GeneGiftRules.refusal(gene, BloodlineAccess.get(target));
            if (refusal != null) {
                RiteTargets.refuseAbout(caster, target, refusal); // what the subject holds is theirs to hear
                return cancel();
            }
            BloodlineAccess.set(target, GeneGiftRules.give(gene, BloodlineAccess.get(target)));
            RiteTell.say(target, GIVEN + gene);
            if (forced) {
                ForcedRites.tellVictim(target, ForcedRites.riteOfGene(gene)); // which rite, never who cast it
            }
            return false;
        }

        /** The Sire's Blood on the circle is the blood of a werewolf who is here: the moon passes on through it. */
        private boolean moonBlood(RiteParams params) {
            UUID source = params.consumedItems.stream().filter(s -> s.is(SpeciesRegistries.SIRES_BLOOD.get())).map(SiresBloodItem::sourceOf)
                    .filter(java.util.Objects::nonNull).findFirst().orElse(null);
            ServerPlayer giver = source == null ? null : SireCall.player(level.getServer(), source);
            return giver != null && isWerewolf(BloodlineAccess.get(giver));
        }

        /** The Vampire Blood on the circle is sealed with an Original's kind (an Original or an Original hybrid, an NPC Original's drop too). */
        private boolean oldBlood(RiteParams params) {
            return params.consumedItems.stream().anyMatch(s -> s.is(SpeciesRegistries.VAMPIRE_BLOOD.get()) && GeneGiftRules.oldEnough(BloodStamp.kindOf(s)));
        }

        private boolean refuse(ServerPlayer caster, String key) {
            RiteTell.refuse(caster, key);
            return cancel();
        }
    }
}

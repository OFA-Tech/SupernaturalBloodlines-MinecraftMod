package net.ofatech.supernaturalbloodlines.parts.speciesrites.pack;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import java.util.List;
import net.favouriteless.enchanted.api.circle_magic.RiteFactory;
import net.favouriteless.enchanted.common.enchanted.circle_magic.rites.Rite;
import net.favouriteless.enchanted.common.enchanted.circle_magic.RiteType;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesHub;
import net.ofatech.supernaturalbloodlines.parts.species.pack.AlphaTrials;
import net.ofatech.supernaturalbloodlines.shared.rite.RiteTell;

/**
 * The Alpha Trial rite (R147): a medium circle on a full-moon night. The performer is a transformed werewolf Beta or Omega at or above
 * {@code alpha_trial_min_level}; the rite calls the trial boss ({@code AlphaTrialBoss}) at the edge of the circle. A Beta or Omega whose path to True Alpha
 * is still open is <b>refused once</b> and sent the warning ({@code TrueAlphaWarning}, shown by the hub): winning ends that path for good, so no spark is
 * taken before they have chosen. Their answer lets the rite start within two minutes ({@code TrialConfirmLedger}). Every refusal cancels the rite, so
 * Enchanted gives the ingredients back. The gate, the warning and the boss are {@link AlphaTrials}, which the species part keeps.
 */
public record AlphaTrialRiteFactory(String faction, boolean requiresFullMoon) implements RiteFactory {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "alpha_trial");
    /** {@code faction} is no longer read by anything (the Rites page it listed the rite on is gone) (the factory reads no faction from it). */
    public static final MapCodec<AlphaTrialRiteFactory> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.mapCodec(i -> i.group(
            com.mojang.serialization.Codec.STRING.optionalFieldOf("faction", "werewolf").forGetter(AlphaTrialRiteFactory::faction),
            net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.rite.FactionRiteFactory.fullMoonByDefault().forGetter(AlphaTrialRiteFactory::requiresFullMoon)
    ).apply(i, AlphaTrialRiteFactory::new));

    @Override
    public Rite create(Rite.BaseRiteParams base, Rite.RiteParams params) {
        return new AlphaTrialRite(base, params, requiresFullMoon);
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public List<ItemStack> getOutputs() {
        return List.of();
    }

    /** The rite's own {@code requires_full_moon}, read back from the loaded rite (true when the rite is not loaded or its file does not say). */
    public static boolean needsFullMoon(ServerLevel level) {
        var registry = level.registryAccess().registryOrThrow(net.favouriteless.enchanted.common.init.EData.RITE_TYPES_REGISTRY);
        var type = registry.get(ID);
        return type == null || SpeciesHub.requiresFullMoon(factoryOf(level.registryAccess(), type));
    }

    /** The factory and its settings have no getters: read them back through Enchanted's own codec (a factory that cannot encode shows none). */
    private static JsonObject factoryOf(HolderLookup.Provider registries, RiteType rite) {
        var ops = RegistryOps.create(JsonOps.INSTANCE, registries);
        return RiteType.CODEC.encodeStart(ops, rite).result().filter(JsonElement::isJsonObject).map(JsonElement::getAsJsonObject)
                .filter(j -> j.has("factory") && j.get("factory").isJsonObject()).map(j -> j.getAsJsonObject("factory")).orElse(new JsonObject());
    }

    private static final class AlphaTrialRite extends Rite {
        private final boolean requiresFullMoon;

        AlphaTrialRite(BaseRiteParams base, RiteParams params, boolean requiresFullMoon) {
            super(base, params);
            this.requiresFullMoon = requiresFullMoon;
        }

        @Override
        protected boolean onStart(RiteParams params) {
            if (!ModList.get().isLoaded("werewolves")) {
                RiteTell.refuse(level.getPlayerByUUID(params.caster), RiteTell.NEEDS_WEREWOLVES);
                return cancel();
            }
            // the challenger is the CASTER and nobody else: whoever stands on the centre cannot be given a boss, or a warning, by someone else's rite
            if (!(level.getPlayerByUUID(params.caster) instanceof ServerPlayer caster)) {
                return cancel(); // silent: the performer left
            }
            if (!AlphaTrials.othersOnCentre(level, getPos(), caster).isEmpty()) {
                RiteTell.refuse(caster, AlphaTrials.KEY + "not_alone");
                return cancel();
            }
            String refusal = AlphaTrials.tryStart(level, getPos(), caster, AlphaTrials.transformed(caster), requiresFullMoon);
            if (refusal != null) {
                RiteTell.refuse(caster, refusal, SpeciesConfig.trial().minLevel());
                return cancel();
            }
            return false;
        }
    }
}

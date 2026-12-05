package net.ofatech.supernaturalbloodlines.parts.enchantedtensura.rite;

import com.mojang.serialization.MapCodec;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ep.IExistence;
import java.util.List;
import net.favouriteless.enchanted.api.circle_magic.RiteFactory;
import net.favouriteless.enchanted.common.enchanted.circle_magic.rites.Rite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.spirit.CommunionRules;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.EnchantedTensuraConfig;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.spirit.SpiritCommunion;
import net.ofatech.supernaturalbloodlines.shared.rite.RiteTell;

/**
 * The six contracts, thrown on one circle, become a Hero Egg (R375). Tensura has no Hero Egg item: the egg is a state of the player
 * ({@code IExistence.setHeroEgg}), and what awakens a True Hero from it is Tensura's own. A caster who is already an egg or a True Hero is told and the circle
 * gives the contracts back.
 */
public record HeroEggRiteFactory() implements RiteFactory {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "hero_egg");
    public static final MapCodec<HeroEggRiteFactory> CODEC = MapCodec.unit(new HeroEggRiteFactory());

    @Override
    public Rite create(Rite.BaseRiteParams base, Rite.RiteParams params) {
        return new HeroEggRite(base, params);
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public List<ItemStack> getOutputs() {
        return List.of();
    }

    /** The first reason this player cannot be given the egg, or empty. */
    public static java.util.Optional<Component> refusal(ServerPlayer caster) {
        if (!EnchantedTensuraConfig.enabled()) {
            return java.util.Optional.of(Component.translatable(SpiritCommunion.KEY + "closed"));
        }
        if (!CommunionRules.casterAllowed(BloodlineAccess.get(caster).species(), EnabledParts.isEnabled("species"))) {
            return java.util.Optional.of(Component.translatable(SpiritCommunion.KEY + "not_witch"));
        }
        IExistence existence = TensuraStorages.getExistenceFrom(caster);
        if (existence.isTrueHero() || existence.isHeroEgg()) {
            return java.util.Optional.of(Component.translatable(SpiritCommunion.KEY + "forge.already"));
        }
        return java.util.Optional.empty();
    }

    public static void give(ServerPlayer caster) {
        IExistence existence = TensuraStorages.getExistenceFrom(caster);
        existence.setHeroEgg(true);
        existence.markDirty();
        RiteTell.say(caster, SpiritCommunion.KEY + "forge.done");
        caster.sendSystemMessage(Component.translatable(SpiritCommunion.KEY + "forge.done"));
    }

    private static final class HeroEggRite extends Rite {
        HeroEggRite(BaseRiteParams base, RiteParams params) {
            super(base, params);
        }

        @Override
        protected boolean onStart(RiteParams params) {
            if (!(findEntity(params.caster) instanceof ServerPlayer caster)) {
                return cancel(); // silent: the performer left
            }
            var refused = refusal(caster);
            if (refused.isPresent()) {
                RiteTell.refuse(caster, refused.get());
                return cancel();
            }
            give(caster);
            return false;
        }
    }
}

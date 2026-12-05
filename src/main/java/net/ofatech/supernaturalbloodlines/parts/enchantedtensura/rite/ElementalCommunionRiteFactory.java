package net.ofatech.supernaturalbloodlines.parts.enchantedtensura.rite;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.favouriteless.enchanted.api.circle_magic.RiteFactory;
import net.favouriteless.enchanted.common.enchanted.circle_magic.rites.Rite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.spirit.Spirit;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.spirit.SpiritCommunion;
import net.ofatech.supernaturalbloodlines.shared.rite.RiteTell;

/**
 * The Rite of Elemental Communion for one spirit (R370): when the circle starts, a caster who may call the spirit sees it stand in the circle; any other
 * caster is told why and the circle gives the reagents back. The reagents are the rite file's items, so they are taken only by a circle that meant to
 * start.
 */
public record ElementalCommunionRiteFactory(Spirit spirit) implements RiteFactory {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "elemental_communion");
    public static final MapCodec<ElementalCommunionRiteFactory> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.comapFlatMap(id -> Spirit.byId(id).map(DataResult::success).orElseGet(() -> DataResult.error(() -> "no spirit " + id)), Spirit::id)
                    .fieldOf("spirit").forGetter(ElementalCommunionRiteFactory::spirit)
    ).apply(i, ElementalCommunionRiteFactory::new));

    @Override
    public Rite create(Rite.BaseRiteParams base, Rite.RiteParams params) {
        return new CommunionRite(base, params, spirit);
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public List<ItemStack> getOutputs() {
        return List.of();
    }

    private static final class CommunionRite extends Rite {
        private final Spirit spirit;

        CommunionRite(BaseRiteParams base, RiteParams params, Spirit spirit) {
            super(base, params);
            this.spirit = spirit;
        }

        @Override
        protected boolean onStart(RiteParams params) {
            if (!(findEntity(params.caster) instanceof ServerPlayer caster)) {
                return cancel(); // silent: the performer left
            }
            Optional<Component> refused = SpiritCommunion.summon(level, pos, caster, spirit);
            if (refused.isPresent()) {
                RiteTell.refuse(caster, refused.get());
                return cancel();
            }
            return false;
        }
    }
}

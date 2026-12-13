package net.ofatech.supernaturalbloodlines.parts.artifacts.rite;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.rite.FactionHelpers;

import net.ofatech.supernaturalbloodlines.shared.rite.RiteTell;
import net.ofatech.supernaturalbloodlines.shared.supernatural.TaskSignals;
import net.minecraft.core.registries.BuiltInRegistries;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.teamlapen.vampirism.api.VampirismAPI;
import java.util.List;
import java.util.Optional;
import net.favouriteless.enchanted.api.circle_magic.RiteFactory;
import net.favouriteless.enchanted.common.enchanted.circle_magic.rites.Rite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;
import net.ofatech.supernaturalbloodlines.parts.artifacts.jewellery.JewelleryTags;
import net.ofatech.supernaturalbloodlines.parts.artifacts.jewellery.MetalTable;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.rite.FactionRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.rite.FactionRiteFactory.Faction;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.rite.RiteTargets;

/**
 * Takes the {@code input} item among the rite's consumed items and drops {@code output} bound to the player on the
 * circle (else the caster). {@code faction} is the faction that player has to be in (default: any). When the rite
 * cannot work the caster is told and Enchanted gives every ingredient back. An input that is already bound is refused,
 * so a stolen ring cannot be turned into one's own, and a ring that is bound keeps its components (a Resurrection Ring its charges). With no {@code input}
 * the rite makes a new {@code output} from its materials (the Ward of Return's Resurrection Ring, the forged Sun and Moon Rings), bound the same way.
 */
public record BindItemRiteFactory(Optional<Item> input, Item output, Faction faction) implements RiteFactory {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "bind_item");
    public static final String NO_ITEM = "supernaturalbloodlines.rite.bind_no_item";
    public static final String ALREADY_BOUND = "supernaturalbloodlines.rite.bind_already_bound";
    public static final MapCodec<BindItemRiteFactory> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("input").forGetter(BindItemRiteFactory::input),
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("output").forGetter(BindItemRiteFactory::output),
            FactionRiteFactory.enumCodec(Faction.class).optionalFieldOf("faction", Faction.NONE).forGetter(BindItemRiteFactory::faction)
    ).apply(i, BindItemRiteFactory::new));

    @Override
    public Rite create(Rite.BaseRiteParams base, Rite.RiteParams params) {
        return new BindItemRite(base, params, this);
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public List<ItemStack> getOutputs() {
        return List.of(new ItemStack(output));
    }

    private static final class BindItemRite extends Rite {
        private final BindItemRiteFactory factory;

        BindItemRite(BaseRiteParams base, RiteParams params, BindItemRiteFactory factory) {
            super(base, params);
            this.factory = factory;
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
                return cancel(); // silent: the performer left: only the performer may stand for themselves, so nobody is asked and nobody is changed
            }

            Optional<ItemStack> source = Optional.empty();
            if (factory.input.isPresent()) {
                Item input = factory.input.get();
                // master-tag-aware: a sun_necklace fills ward_of_daylight (which names sun_ring) because both share #sunlight_ring;
                // fall back to exact match so existing rites still work
                TagKey<Item> masterTag = masterTagOf(input);
                source = params.consumedItems.stream()
                        .filter(s -> s.is(input) || (masterTag != null && s.is(masterTag)))
                        .findFirst();
                if (source.isEmpty()) {
                    RiteTell.refuse(caster, NO_ITEM, input.getDescription());
                    return cancel();
                }
                if (source.get().get(ArtifactItems.BOUND_TO.get()) != null) {
                    RiteTell.refuse(caster, ALREADY_BOUND);
                    return cancel();
                }
            }
            if (!factory.faction.accepts(FactionHelpers.baseFaction(VampirismAPI.factionPlayerHandler(target)))) {
                RiteTargets.refuseAbout(caster, target, FactionRiteFactory.WRONG_FACTION); // the faction of the one on the centre is theirs to hear
                return cancel();
            }
            // a ring that is bound keeps what it had (a Resurrection Ring its charges); a ring the rite makes is new;
            // when a bind-only ward matches via tag substitution (sun_necklace for sun_ring), keep the input item's identity
            ItemStack bound = source.map(s -> s.is(factory.output) ? s.transmuteCopy(factory.output, 1) : s.copyWithCount(1))
                    .orElseGet(() -> new ItemStack(factory.output));
            // craft-and-bind rites set metal from the first ingot among the consumed items
            if (source.isEmpty()) {
                MetalTable.first(params.consumedItems).ifPresent(m -> bound.set(ArtifactItems.METAL.get(), m));
            }
            bound.set(ArtifactItems.BOUND_TO.get(), target.getUUID());
            level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, bound));
            if (BuiltInRegistries.ITEM.getKey(factory.output).getPath().equals("sun_ring")) {
                TaskSignals.fire(target, "sun_ring_bound", 1);
            }
            return false;
        }
    }

    private static TagKey<Item> masterTagOf(Item item) {
        if (item == ArtifactItems.SUN_RING.get()) return JewelleryTags.SUNLIGHT;
        if (ArtifactItems.MOON_RING != null && item == ArtifactItems.MOON_RING.get()) return JewelleryTags.MOONLIGHT;
        if (item == ArtifactItems.VERVAIN_RING.get()) return JewelleryTags.VERVAIN;
        if (item == ArtifactItems.RESURRECTION_RING.get()) return JewelleryTags.RESURRECTION;
        return null;
    }
}

package net.ofatech.supernaturalbloodlines.parts.enchantedtensura.rite;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ep.IExistence;
import java.util.List;
import net.favouriteless.enchanted.api.circle_magic.RiteFactory;
import net.favouriteless.enchanted.common.enchanted.circle_magic.rites.Rite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.PartBlocks;
import net.ofatech.supernaturalbloodlines.parts.raceforms.catches.CarvedBodyCatch;
import net.ofatech.supernaturalbloodlines.core.raceform.FamilyTable.Resolved;
import net.ofatech.supernaturalbloodlines.core.raceform.FormCost;
import net.ofatech.supernaturalbloodlines.core.raceform.FormRules;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FormService;
import net.ofatech.supernaturalbloodlines.parts.raceforms.RaceFormsConfig;
import net.ofatech.supernaturalbloodlines.shared.rite.RiteTell;

/**
 * The family rites of the race forms: one factory, one rite per family, each opening the human form for the caster whose family it serves. The
 * rites are open to everyone who has the book; this refuses the wrong family and says why (through {@link RiteTell}, which also puts it in chat), and
 * Enchanted returns the ingredients. A family that reaches human form by evolving may use the slower rite (second shape) at double cost. The cost is
 * magicule taken from the caster, only when the rite works.
 */
public record FormRiteFactory(String rite) implements RiteFactory {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "form");
    public static final MapCodec<FormRiteFactory> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.fieldOf("rite").forGetter(FormRiteFactory::rite)).apply(i, FormRiteFactory::new));

    public static final String REFUSAL = "supernaturalbloodlines.raceform.refusal.";
    public static final String OFF = REFUSAL + "off";
    public static final String NO_FORM = REFUSAL + "no_form";
    public static final String WRONG_FAMILY = REFUSAL + "wrong_family";
    public static final String NAMING = REFUSAL + "naming";
    public static final String ALREADY_OPEN = REFUSAL + "already_open";
    public static final String SHORT_EP = REFUSAL + "short_ep";
    public static final String NO_LOG = REFUSAL + "no_log";
    public static final String NO_ROOM = REFUSAL + "no_room";

    @Override
    public Rite create(Rite.BaseRiteParams base, Rite.RiteParams params) {
        return new FormRite(base, params, rite);
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public List<ItemStack> getOutputs() {
        return List.of();
    }

    /** The route id a rite opens. */
    public static String routeId(String rite) {
        return "rite:" + rite;
    }

    private static final class FormRite extends Rite {
        private final String rite;

        FormRite(BaseRiteParams base, RiteParams params, String rite) {
            super(base, params);
            this.rite = rite;
        }

        @Override
        protected boolean onStart(RiteParams params) {
            if (!(findEntity(params.caster) instanceof ServerPlayer caster)) {
                return cancel(); // silent: the performer left
            }
            if (!RaceFormsConfig.enabled()) {
                return refuse(caster, OFF);
            }
            java.util.Optional<Resolved> found = FormService.familyOf(caster);
            if (found.isEmpty() || found.get().family().unchanged()) {
                return refuse(caster, NO_FORM);
            }
            Resolved family = found.get();
            FormRules.Serve serve = FormRules.serve(family.family(), rite);
            switch (serve) {
                case NONE -> {
                    return refuse(caster, NO_FORM);
                }
                case WRONG -> {
                    return refuse(caster, WRONG_FAMILY);
                }
                case NAMING -> {
                    return refuse(caster, NAMING);
                }
                default -> {
                }
            }
            if (FormService.state(caster).humanUnlocked().contains(routeId(rite))) {
                return refuse(caster, ALREADY_OPEN);
            }
            long cost = FormCost.ep(RaceFormsConfig.epBase(rite), family.tier(), serve == FormRules.Serve.SLOW);
            IExistence existence = TensuraStorages.getExistenceFrom(caster);
            if (existence.getMagicule() < cost) {
                return refuse(caster, SHORT_EP, cost);
            }
            BlockPos spot = pos.above();
            if (rite.equals("carved_body") && CarvedBodyCatch.nearestLog(level, pos).isEmpty()) {
                return refuse(caster, NO_LOG);
            }
            if (rite.equals("cocoon") && !level.getBlockState(spot).canBeReplaced()) {
                return refuse(caster, NO_ROOM);
            }
            existence.setMagicule(existence.getMagicule() - cost);
            existence.markDirty();
            switch (rite) {
                // the form opens later: in a log that must keep standing, and after a night in a cocoon
                case "carved_body" -> {
                    FormService.unlock(caster, routeId(rite));
                    CarvedBodyCatch.tie(caster, level, pos);
                }
                case "cocoon" -> level.setBlockAndUpdate(spot, PartBlocks.COCOON.get().defaultBlockState());
                default -> FormService.unlock(caster, routeId(rite));
            }
            return false;
        }

        private boolean refuse(ServerPlayer caster, String key, Object... args) {
            RiteTell.refuse(caster, key, args);
            return cancel();
        }
    }
}

package net.ofatech.supernaturalbloodlines.mixin.racemerge;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.manascore.race.api.ManasRaceInstance;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.ofatech.supernaturalbloodlines.parts.racemerge.EvolutionFilter;
import org.spongepowered.asm.mixin.Mixin;

/**
 * The next-evolution list and the default evolution of every race instance, after any other mod's hook on them (the apex offer of species_tensura included): a merged race
 * is replaced by its kept stage, the table's extra edges are added (R572). The awakening and harvest-festival targets live on Tensura's race classes, which
 * {@code RaceHelper} calls directly; they are caught when they are set ({@code RaceRedirect}).
 */
@Mixin(ManasRaceInstance.class)
public abstract class EvolutionListMixin {
    @WrapMethod(method = "getNextEvolutions(Lnet/minecraft/world/entity/LivingEntity;)Ljava/util/List;", require = 0)
    private List<ManasRace> supernaturalbloodlines$mergedNext(LivingEntity entity, Operation<List<ManasRace>> original) {
        return EvolutionFilter.next((ManasRaceInstance) (Object) this, original.call(entity));
    }

    @WrapMethod(method = "getDefaultEvolution(Lnet/minecraft/world/entity/LivingEntity;)Lio/github/manasmods/manascore/race/api/ManasRace;", require = 0)
    private ManasRace supernaturalbloodlines$mergedDefault(LivingEntity entity, Operation<ManasRace> original) {
        return EvolutionFilter.defaultEvolution((ManasRaceInstance) (Object) this, original.call(entity));
    }
}

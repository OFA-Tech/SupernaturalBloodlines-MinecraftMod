package net.ofatech.supernaturalbloodlines.mixin.racemerge;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.tensura.menu.ReincarnationMenu;
import java.util.List;
import net.ofatech.supernaturalbloodlines.parts.racemerge.StartPool;
import org.spongepowered.asm.mixin.Mixin;

/**
 * The start pool and the random pool, whichever of the six config lists the menu reads: the races that are not the first stage of their line are taken out
 * (R570). A wrap of the whole method, not a RETURN hook: Ascension's hook at the RETURN of the same methods cancels with its own list and skips every hook
 * placed after it, so only a wrap sees what Ascension and Horizons added.
 */
@Mixin(ReincarnationMenu.class)
public abstract class ReincarnationMenuMixin {
    @WrapMethod(method = "getRacePool()Ljava/util/List;", require = 0)
    private List<ManasRace> supernaturalbloodlines$withoutMergedStarts(Operation<List<ManasRace>> original) {
        return StartPool.filter(original.call());
    }

    @WrapMethod(method = "getRandomRacePool()Ljava/util/List;", require = 0)
    private List<ManasRace> supernaturalbloodlines$withoutMergedStartsRandom(Operation<List<ManasRace>> original) {
        return StartPool.filter(original.call());
    }
}

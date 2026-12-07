package net.ofatech.supernaturalbloodlines.mixin;

import net.ofatech.supernaturalbloodlines.core.Part;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Applies the race_merge mixins when Tensura is installed and the raceMerge part is on, and checks in {@link #postApply} that each hook landed ({@code require = 0}
 * would skip a renamed method silently).
 */
public final class RaceMergeMixinPlugin extends PartMixinPlugin {
    private static volatile boolean poolHooked;
    private static volatile boolean evolutionHooked;

    public RaceMergeMixinPlugin() {
        super(Part.RACE_MERGE);
    }

    /** Both pool getters of the reincarnation menu really carry our filter. */
    public static boolean poolHooked() {
        return poolHooked;
    }

    /** {@code ManasRaceInstance.getNextEvolutions} and {@code getDefaultEvolution} really carry our list. */
    public static boolean evolutionHooked() {
        return evolutionHooked;
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (mixinClassName.endsWith(".ReincarnationMenuMixin")) {
            // a MixinExtras wrap keeps the target method and adds the handler as a method of the class
            poolHooked = targetClass.methods.stream().filter(m -> m.name.contains("withoutMergedStarts")).count() >= 2;
            if (poolHooked) {
                log.info("ReincarnationMenuMixin: both pool hooks in place");
            } else {
                log.warn("ReincarnationMenuMixin: a pool hook is MISSING (a Tensura update?): the start pool keeps its mid-line races; a pick is still redirected");
            }
        } else if (mixinClassName.endsWith(".EvolutionListMixin")) {
            evolutionHooked = targetClass.methods.stream().filter(m -> m.name.contains("mergedNext") || m.name.contains("mergedDefault")).count() >= 2;
            if (evolutionHooked) {
                log.info("EvolutionListMixin: next and default evolution hooks in place");
            } else {
                log.warn("EvolutionListMixin: a hook is MISSING (a ManasCore update?): merged races may be listed; an evolution into one is still redirected");
            }
        }
    }
}

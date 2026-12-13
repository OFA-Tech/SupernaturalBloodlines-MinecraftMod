package net.ofatech.supernaturalbloodlines.mixin;

import java.util.List;
import java.util.Set;
import java.util.stream.StreamSupport;
import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * The Sword Blocking Mechanics mixin (an item with its own right-click keeps it instead of SBM's block) is applied only when SBM is installed. Not a part: it belongs
 * to no part's switch, as {@link SilverMixinPlugin}. {@link #postApply} checks the redirect landed in all four of SBM's tag checks ({@code require = 0} skips a
 * renamed method silently).
 */
public final class SwordBlockingMixinPlugin implements IMixinConfigPlugin {
    private static final Logger LOG = LoggerFactory.getLogger(SwordBlockingMixinPlugin.class);
    static final List<String> CHECKS = List.of("onUseItem", "onUseItemStart", "onUseItemStop", "isActiveItemStackBlocking");
    private boolean apply;

    @Override
    public void onLoad(String mixinPackage) {
        apply = LoadingModList.get().getModFileById("swordblockingmechanics") != null;
        LOG.info("Sword Blocking Mechanics mixin {}", apply ? "applied" : "NOT applied (SBM is not installed)");
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return apply;
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        List<String> missing = CHECKS.stream().filter(m -> targetClass.methods.stream().filter(n -> n.name.equals(m))
                .noneMatch(n -> StreamSupport.stream(n.instructions.spliterator(), false)
                        .anyMatch(i -> i instanceof MethodInsnNode call && call.name.contains("swordAbilityWins")))).toList();
        if (missing.isEmpty()) {
            LOG.info("SwordBlockingHandlerMixin hook in place ({} tag checks)", CHECKS.size());
        } else {
            LOG.warn("SwordBlockingHandlerMixin hook MISSING in {} (an SBM update?): swords with their own right-click may block instead of using it", missing);
        }
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}

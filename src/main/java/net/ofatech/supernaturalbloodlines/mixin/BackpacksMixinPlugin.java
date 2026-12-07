package net.ofatech.supernaturalbloodlines.mixin;

import java.util.List;
import java.util.Map;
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
 * The Sophisticated Backpacks compat's mixins (R571, R572; the compat is not a part). They are applied only when both Backpacks and its library Core are
 * installed. {@link #postApply} checks that each hook landed, since {@code require = 0} skips a renamed method silently: a Backpacks update that renames one
 * leaves a warning in the log and a failing GameTest, not a crash.
 */
public final class BackpacksMixinPlugin implements IMixinConfigPlugin {
    private static final Logger LOG = LoggerFactory.getLogger(BackpacksMixinPlugin.class);

    /** mixin class (simple name) to the method of its target that must call the handler. */
    private static final Map<String, String> HOOKS = Map.of(
            "BackpackPickupMixin", "onItemPickup",
            "MagnetUpgradeMixin", "canNotPickup",
            "FeedingUpgradeMixin", "isEdible");

    private boolean apply;

    @Override
    public void onLoad(String mixinPackage) {
        LoadingModList mods = LoadingModList.get();
        apply = mods.getModFileById("sophisticatedbackpacks") != null && mods.getModFileById("sophisticatedcore") != null;
        LOG.info("Sophisticated Backpacks mixins {}", apply ? "applied" : "NOT applied (Backpacks and Core are not both installed)");
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return apply;
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        String method = HOOKS.get(mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1));
        boolean hooked = method != null && targetClass.methods.stream().filter(m -> m.name.equals(method))
                .anyMatch(m -> StreamSupport.stream(m.instructions.spliterator(), false)
                        .anyMatch(i -> i instanceof MethodInsnNode call && call.name.contains("supernaturalbloodlines$")));
        if (hooked) {
            LOG.info("{}: the hook in {}.{} is in place", mixinClassName, targetClassName, method);
        } else {
            LOG.warn("{}: the hook in {}.{} was not found (a Sophisticated Backpacks update?): its rule does not hold", mixinClassName, targetClassName, method);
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

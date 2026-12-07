package net.ofatech.supernaturalbloodlines.mixin;

import java.util.List;
import java.util.Set;
import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * The silver ingredient mixin (any silver fills Werewolves' silver in a rite or on the wheel) is applied only when Enchanted and Werewolves are both installed:
 * only then does a file of ours ask for Werewolves silver. {@link #postApply} checks the hook landed ({@code require = 0} skips a renamed method silently).
 */
public final class SilverMixinPlugin implements IMixinConfigPlugin {
    private static final Logger LOG = LoggerFactory.getLogger(SilverMixinPlugin.class);
    private boolean apply;

    @Override
    public void onLoad(String mixinPackage) {
        LoadingModList mods = LoadingModList.get();
        apply = mods.getModFileById("enchanted") != null && mods.getModFileById("werewolves") != null;
        LOG.info("Silver ingredient mixin {}", apply ? "applied" : "NOT applied (Enchanted and Werewolves are not both installed)");
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return apply;
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        boolean hooked = targetClass.methods.stream().filter(m -> m.name.equals("isSameItemPartial"))
                .anyMatch(m -> java.util.stream.StreamSupport.stream(m.instructions.spliterator(), false)
                        .anyMatch(i -> i instanceof org.objectweb.asm.tree.MethodInsnNode call && call.name.contains("supernaturalbloodlines$")));
        if (hooked) {
            LOG.info("SilverIngredientMixin hook in place");
        } else {
            LOG.warn("SilverIngredientMixin hook MISSING (an Enchanted update?): the rites and the silver poppet take only the Werewolves silver, not the pack's unified silver");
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

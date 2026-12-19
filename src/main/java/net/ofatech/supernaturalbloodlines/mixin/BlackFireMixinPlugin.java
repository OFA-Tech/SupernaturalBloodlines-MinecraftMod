package net.ofatech.supernaturalbloodlines.mixin;

import java.util.List;
import java.util.Set;
import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** The black fire spread hook is applied only with Tensura (the black fire) and Burnt Additions (the soul fire it copies); {@link #postApply} checks it landed. */
public final class BlackFireMixinPlugin implements IMixinConfigPlugin {
    private static final Logger LOG = LoggerFactory.getLogger(BlackFireMixinPlugin.class);
    private boolean apply;

    @Override
    public void onLoad(String mixinPackage) {
        LoadingModList mods = LoadingModList.get();
        apply = mods.getModFileById("tensura") != null && mods.getModFileById("burnt_additions") != null;
        LOG.info("Black fire spread mixin {}", apply ? "applied" : "NOT applied (needs Tensura and Burnt Additions)");
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return apply;
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (PartMixinPlugin.calls(targetClass, "tick", "supernaturalbloodlines$")) {
            LOG.info("BlackFireTickMixin hook in place");
        } else {
            LOG.warn("BlackFireTickMixin hook MISSING (a Tensura update?): black fire does not spread like soul fire");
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

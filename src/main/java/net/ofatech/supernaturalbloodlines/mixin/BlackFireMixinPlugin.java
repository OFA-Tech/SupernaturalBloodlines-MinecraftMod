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
    private boolean spread;
    private boolean smouldered;

    @Override
    public void onLoad(String mixinPackage) {
        LoadingModList mods = LoadingModList.get();
        boolean tensura = mods.getModFileById("tensura") != null;
        // Burnt Additions ships inside Burnt and needs it; both are checked so the spread code's Burnt classes are always there
        spread = tensura && mods.getModFileById("burnt") != null && mods.getModFileById("burnt_additions") != null;
        smouldered = tensura && mods.getModFileById("smouldered") != null;
        LOG.info("Black fire spread mixin {}; Smouldered black fire mixins {}", spread ? "applied" : "NOT applied (needs Tensura and Burnt Additions)",
                smouldered ? "applied" : "NOT applied (needs Tensura and Smouldered)");
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return mixinClassName.contains(".client.Smouldered") ? smouldered : spread;
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        String method = mixinClassName.endsWith("BlackFireTickMixin") ? "tick" : mixinClassName.endsWith("KeepsBlackFireMixin") ? "convertPlantsAbove" : mixinClassName.endsWith("TrackerMixin") ? "hurt"
                : mixinClassName.endsWith("DrawMixin") ? "glow" : "colour";
        String simple = mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1);
        if (PartMixinPlugin.calls(targetClass, method, "supernaturalbloodlines$")) {
            LOG.info("{} hook in place", simple);
        } else {
            LOG.warn("{} hook MISSING (a Tensura or Smouldered update?): black fire compat is off there", simple);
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

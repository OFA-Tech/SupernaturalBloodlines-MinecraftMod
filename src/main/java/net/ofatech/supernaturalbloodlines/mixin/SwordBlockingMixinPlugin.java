package net.ofatech.supernaturalbloodlines.mixin;

import java.util.List;
import java.util.Map;
import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * The sword blocking compat's client mixin (budget 1, 1 used: SBM's onUseItem gives way to items with their own right-click). Applied only when Sword Blocking
 * Mechanics is installed; {@link #postApply} checks the hook landed, since {@code require = 0} skips a renamed method silently.
 */
public final class SwordBlockingMixinPlugin extends PartMixinPlugin {
    private static final Map<String, List<String>> REQUIRED_MODS = Map.of(
            "SwordBlockingHandlerMixin", List.of("swordblockingmechanics"));

    public SwordBlockingMixinPlugin() {
        super(null);
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        String simple = mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1);
        LoadingModList mods = LoadingModList.get();
        return REQUIRED_MODS.getOrDefault(simple, List.of()).stream().allMatch(id -> mods.getModFileById(id) != null);
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (mixinClassName.endsWith(".SwordBlockingHandlerMixin")) {
            if (calls(targetClass, "onUseItem", "supernaturalbloodlines$swordAbilityWins")) {
                log.info("SwordBlockingHandlerMixin hook in place");
            } else {
                log.warn("SwordBlockingHandlerMixin hook MISSING (an SBM update?): Tensura swords with abilities will block instead of using their skill");
            }
        }
    }
}
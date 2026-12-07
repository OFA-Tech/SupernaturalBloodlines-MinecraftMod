package net.ofatech.supernaturalbloodlines.mixin;

import net.neoforged.fml.loading.LoadingModList;
import net.ofatech.supernaturalbloodlines.core.Part;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Applies the rite mixin only when the part is on and Enchanted is installed (it targets Enchanted's {@code Rite}; the part itself only needs
 * Vampirism), and the unlock mixin (R520, Vampirism's {@code ServerPayloadHandler}) only when the part is on and Vampirism is installed. Every mixin is
 * {@code require = 0}, so {@link #postApply} checks that the hooks really landed.
 */
public final class SupernaturalMixinPlugin extends PartMixinPlugin {
    private static volatile boolean riteHooked;
    private static volatile boolean unlockHooked;
    private boolean enchanted;
    private boolean vampirism;

    public SupernaturalMixinPlugin() {
        super(Part.SUPERNATURAL);
    }

    /** Both hooks of {@code RiteCompleteMixin} really carry our call: a rite that worked is signalled. */
    public static boolean riteHooked() {
        return riteHooked;
    }

    /** R520: the unlock hook of {@code SkillUnlockMixin} really carries our call, so a hybrid can unlock a vampire skill. */
    public static boolean unlockHooked() {
        return unlockHooked;
    }

    @Override
    public void onLoad(String mixinPackage) {
        super.onLoad(mixinPackage);
        enchanted = LoadingModList.get().getModFileById("enchanted") != null;
        vampirism = LoadingModList.get().getModFileById("vampirism") != null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        boolean present = mixinClassName.endsWith(".SkillUnlockMixin") ? vampirism : enchanted;
        return present && super.shouldApplyMixin(targetClassName, mixinClassName);
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (mixinClassName.endsWith(".RiteCompleteMixin")) {
            riteHooked = calls(targetClass, "start", "riteCompleted") && calls(targetClass, "cancel", "riteCancelled");
            if (riteHooked) {
                log.info("RiteCompleteMixin hooks in place");
            } else {
                log.warn("RiteCompleteMixin hooks MISSING (an Enchanted update?): rites will not count for ladder tasks, which the hub then shows as unavailable");
            }
        } else if (mixinClassName.endsWith(".SkillUnlockMixin")) {
            unlockHooked = calls(targetClass, "handleUnlockSkillPacket", "hybridUnlock");
            if (unlockHooked) {
                log.info("SkillUnlockMixin hook in place");
            } else {
                log.warn("SkillUnlockMixin hook MISSING (a Vampirism update?): a hybrid cannot unlock Vampirism vampire skills in the vampire tree");
            }
        }
    }
}

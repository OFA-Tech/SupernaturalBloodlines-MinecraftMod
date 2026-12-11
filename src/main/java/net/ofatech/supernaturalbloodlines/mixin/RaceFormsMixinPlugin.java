package net.ofatech.supernaturalbloodlines.mixin;

import net.ofatech.supernaturalbloodlines.core.Part;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * The race forms part's client mixin (budget 3, 1 used: the armour that a drawn slot asks to hide). Applied when Tensura is installed and the part is on;
 * {@link #postApply} checks the hook landed, since {@code require = 0} skips a renamed method silently.
 */
public final class RaceFormsMixinPlugin extends PartMixinPlugin {
    public RaceFormsMixinPlugin() {
        super(Part.RACE_FORMS);
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (mixinClassName.endsWith(".HideArmourMixin")) {
            if (calls(targetClass, "renderArmorPiece", "supernaturalbloodlines$hideArmour")) {
                log.info("HideArmourMixin hook in place");
            } else {
                log.warn("HideArmourMixin hook MISSING (a NeoForge or Minecraft update?): a slot's \"hide armour\" setting will not hide any armour");
            }
        }
    }
}

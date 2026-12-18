package net.ofatech.supernaturalbloodlines.mixin;

import java.util.List;
import java.util.Map;
import net.neoforged.fml.loading.LoadingModList;
import net.ofatech.supernaturalbloodlines.core.Part;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * The race forms part's client mixins (budget 3, 2 used: the armour that a drawn slot asks to hide, and Vampirism's head layer giving way to our fitted eyes and
 * fangs). Applied when Tensura is installed and the part is on;
 * {@link #postApply} checks the hook landed, since {@code require = 0} skips a renamed method silently.
 */
public final class RaceFormsMixinPlugin extends PartMixinPlugin {
    /** A mixin that targets a mod other than Tensura is applied only when that mod is installed too (by the mixin's simple class name). */
    private static final Map<String, List<String>> REQUIRED_MODS = Map.of("VampireHeadLayerMixin", List.of("vampirism"),
            "WerewolfEyesLayerMixin", List.of("werewolves"), "WerewolfSkinMixin", List.of("werewolves"), "WerewolfEarsMixin", List.of("werewolves"));

    public RaceFormsMixinPlugin() {
        super(Part.RACE_FORMS);
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (!super.shouldApplyMixin(targetClassName, mixinClassName)) {
            return false;
        }
        String simple = mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1);
        LoadingModList mods = LoadingModList.get();
        return REQUIRED_MODS.getOrDefault(simple, List.of()).stream().allMatch(id -> mods.getModFileById(id) != null);
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (mixinClassName.endsWith(".HideArmourMixin")) {
            if (calls(targetClass, "renderArmorPiece", "supernaturalbloodlines$hideArmour")) {
                log.info("HideArmourMixin hook in place");
            } else {
                log.warn("HideArmourMixin hook MISSING (a NeoForge or Minecraft update?): a slot's \"hide armour\" setting will not hide any armour");
            }
        } else if (mixinClassName.endsWith(".RowingArmsMixin")) {
            if (calls(targetClass, "renderToBuffer", "supernaturalbloodlines$row")) {
                log.info("RowingArmsMixin hook in place");
            } else {
                log.warn("RowingArmsMixin hook MISSING (a Minecraft update?): a vanilla-model race body in a boat keeps its arms still");
            }
        } else if (mixinClassName.endsWith(".VampireHeadLayerMixin")) {
            if (calls(targetClass, "render", "supernaturalbloodlines$fitted")) {
                log.info("VampireHeadLayerMixin hook in place");
            } else {
                log.warn("VampireHeadLayerMixin hook MISSING (a Vampirism update?): Vampirism's eyes and fangs are drawn by Vampirism, not fitted to the skin");
            }
        } else if (mixinClassName.endsWith(".WerewolfSkinMixin")) {
            if (calls(targetClass, "getTextureLocation", "supernaturalbloodlines$fur")) {
                log.info("WerewolfSkinMixin hook in place ({})", targetClassName);
            } else {
                log.warn("WerewolfSkinMixin hook MISSING on {} (a Werewolves update?): a werewolf's fur colour is not drawn", targetClassName);
            }
        } else if (mixinClassName.endsWith(".WerewolfEarsMixin")) {
            if (calls(targetClass, "lambda$render$1", "supernaturalbloodlines$ears")) {
                log.info("WerewolfEarsMixin hook in place");
            } else {
                log.warn("WerewolfEarsMixin hook MISSING (a Werewolves update?): the custom ears colour of a werewolf in human form is not drawn");
            }
        } else if (mixinClassName.endsWith(".WerewolfEyesLayerMixin")) {
            if (calls(targetClass, "render", "supernaturalbloodlines$painted")) {
                log.info("WerewolfEyesLayerMixin hook in place");
            } else {
                log.warn("WerewolfEyesLayerMixin hook MISSING (a Werewolves update?): a werewolf's eyes are drawn by Werewolves, not in the rank's colour");
            }
        }
    }
}

package net.ofatech.supernaturalbloodlines.mixin;

import java.util.List;
import java.util.Map;
import net.neoforged.fml.loading.LoadingModList;
import net.ofatech.supernaturalbloodlines.core.Part;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * The race forms part's client mixins (budget 3, 2 used: the armour that a drawn slot asks to hide, and Vampirism's head layer giving way to our fitted eyes and
 * fangs). Applied when Tensura is installed and the part is on;
 * {@link #postApply} checks the hook landed, since {@code require = 0} skips a renamed method silently.
 */
public final class RaceFormsMixinPlugin extends PartMixinPlugin {
    /** A mixin that targets a mod other than Tensura is applied only when that mod is installed too (by the mixin's simple class name). */
    private static final Map<String, List<String>> REQUIRED_MODS = Map.of("VampireHeadLayerMixin", List.of("vampirism"),
            "WerewolfEyesLayerMixin", List.of("werewolves"), "WerewolfSkinMixin", List.of("werewolves"), "WerewolfEarsMixin", List.of("werewolves"),
            "WerewolfHandMixin", List.of("werewolves"), "RezeroSpiritPossessionMixin", List.of("rezero_tensura"));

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
        } else if (mixinClassName.endsWith(".WerewolfHandMixin")) {
            if (guardWolfHand(targetClass)) {
                log.info("WerewolfHandMixin hook in place");
            } else {
                log.warn("WerewolfHandMixin hook MISSING (a Werewolves update?): its first-person claws may draw over the chosen claws");
            }
        } else if (mixinClassName.endsWith(".RezeroSpiritPossessionMixin")) {
            if (calls(targetClass, "onDeath", "supernaturalbloodlines$possessed")) {
                log.info("RezeroSpiritPossessionMixin hook in place ({})", targetClassName);
            } else {
                log.warn("RezeroSpiritPossessionMixin hook MISSING on {} (a Re:Zero update?): a player who takes a mob by Spirit Possession keeps their race form", targetClassName);
            }
        } else if (mixinClassName.endsWith(".WerewolfEyesLayerMixin")) {
            if (calls(targetClass, "render", "supernaturalbloodlines$painted")) {
                log.info("WerewolfEyesLayerMixin hook in place");
            } else {
                log.warn("WerewolfEyesLayerMixin hook MISSING (a Werewolves update?): a werewolf's eyes are drawn by Werewolves, not in the rank's colour");
            }
        }
    }

    private static boolean guardWolfHand(ClassNode target) {
        String descriptor = "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;"
                + "ILnet/minecraft/client/player/AbstractClientPlayer;Lnet/minecraft/client/model/geom/ModelPart;Lnet/minecraft/client/model/geom/ModelPart;"
                + "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V";
        for (var method : target.methods) {
            if (!method.name.endsWith("$werewolves$renderWerewolfLeftHand") || !method.desc.equals(descriptor) || (method.access & Opcodes.ACC_STATIC) != 0) {
                continue;
            }
            // Mixin excludes already-merged callbacks from regex injection. Guard Werewolves' callback alone, not PlayerRenderer.renderHand.
            LabelNode addonDraw = new LabelNode();
            InsnList guard = new InsnList();
            guard.add(new VarInsnNode(Opcodes.ALOAD, 4));
            guard.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "net/ofatech/supernaturalbloodlines/parts/raceforms/client/body/WolfHumanDraw",
                    "active", "(Lnet/minecraft/world/entity/player/Player;)Z"));
            guard.add(new JumpInsnNode(Opcodes.IFEQ, addonDraw));
            guard.add(new InsnNode(Opcodes.RETURN));
            guard.add(addonDraw);
            guard.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            method.instructions.insert(guard);
            return true;
        }
        return false;
    }
}

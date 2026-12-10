package net.ofatech.supernaturalbloodlines.parts.hud.bite;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.ofatech.supernaturalbloodlines.core.attachment.MobBloodStorage;
import net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments;
import net.ofatech.supernaturalbloodlines.shared.tags.OurTags;

/**
 * Owner 2026-12-10: vampire-like and werewolf creatures have blood too (an Augustine lives on vampire blood). Vampirism keeps none for them, so they get our
 * store ({@link MobBloodStorage}, twice their health, set once at their first join and kept after). A werewolf's is always laced with vervain.
 */
public final class MobBloodPools {
    private MobBloodPools() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> {
            if (!e.getLevel().isClientSide() && e.getEntity() instanceof LivingEntity living && !(living instanceof Player) && (vampire(living) || werewolf(living) || hunter(living))) {
                living.setData(ModAttachments.MOB_BLOOD, MobBloodStorage.initial(living.getData(ModAttachments.MOB_BLOOD), living.getMaxHealth()));
            }
        });
    }

    public static boolean vampire(LivingEntity e) {
        return e.getType().is(OurTags.VAMPIRE_BLOODED);
    }

    public static boolean hunter(LivingEntity e) {
        return e.getType().is(OurTags.HUNTER_BLOODED);
    }

    public static boolean werewolf(LivingEntity e) {
        return e.getType().is(OurTags.WEREWOLF_BLOODED);
    }
}

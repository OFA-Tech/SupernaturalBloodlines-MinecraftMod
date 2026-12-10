package net.ofatech.supernaturalbloodlines.parts.species.hybrid;

import de.teamlapen.vampirism.api.entity.hunter.IHunterMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.shared.tags.OurTags;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.VampirismSupernatural;

/**
 * Owner 2026-12-10: Vampirism's hunters know a hybrid for what it is, in any form, since it is part vampire. A hybrid, Original hybrid or tribrid player sits in
 * the Werewolves faction, which Vampirism's hunters do not hunt, and our vampire-like creatures outside Vampirism's vampire faction (NPC Originals, Klaus,
 * Hybrid mobs) are no faction at all; every hunter mob gets a target goal for them. Touched only with Vampirism and Werewolves.
 */
public final class HunterTargets {
    private HunterTargets() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> {
            if (!e.getLevel().isClientSide() && e.getEntity() instanceof PathfinderMob hunter && hunter instanceof IHunterMob) {
                hunter.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(hunter, LivingEntity.class, 10, true, false, HunterTargets::partVampire));
            }
        });
    }

    /**
     * A hunter's quarry Vampirism would miss: a hybrid-kind player (part vampire, any form; not in creative or spectator), a vampire-like creature Vampirism
     * does not count as a vampire. Werewolf bosses in wolf form are the bosses part's ({@code BossFactions}).
     */
    public static boolean partVampire(LivingEntity e) {
        if (e instanceof Player p) {
            return !p.isCreative() && !p.isSpectator() && HybridTraits.isHybrid(BloodlineAccess.get(p).species());
        }
        return e.getType().is(OurTags.VAMPIRE_BLOODED) && !VampirismSupernatural.isVampire(e);
    }
}

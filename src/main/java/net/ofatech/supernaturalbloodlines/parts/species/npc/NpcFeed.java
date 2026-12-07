package net.ofatech.supernaturalbloodlines.parts.species.npc;

import de.teamlapen.vampirism.api.VampirismAPI;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.blood.BloodSource;
import net.ofatech.supernaturalbloodlines.core.blood.NpcBlood;
import net.ofatech.supernaturalbloodlines.core.blood.NpcFeedRules;
import net.ofatech.supernaturalbloodlines.core.blood.NpcFeedRules.Kind;
import net.ofatech.supernaturalbloodlines.core.blood.NpcFeedRules.Rises;
import net.ofatech.supernaturalbloodlines.core.bloodline.NpcOriginal;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;
import net.ofatech.supernaturalbloodlines.parts.species.hybrid.TransitionBlood;
import net.ofatech.supernaturalbloodlines.parts.species.item.SnappedEffect;
import net.ofatech.supernaturalbloodlines.parts.species.sireline.SireRecorder;

/**
 * Force-fed creatures (R540, R541, R543): who counts as a villager or a werewolf, the blood they carry, and what a dying carrier rises as. Werewolves are
 * found by entity id, so no Werewolves class is linked.
 */
public final class NpcFeed {
    private static final Set<String> WEREWOLF_IDS = Set.of("werewolf_beast", "werewolf_survivalist", "human_werewolf", "alpha_werewolf");
    private static final ResourceLocation KLAUS = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "klaus");

    private NpcFeed() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(NpcFeed::onDeath);
    }

    public static Optional<Kind> kindOf(LivingEntity e) {
        if (e instanceof AbstractVillager v && VampirismAPI.getExtendedCreatureVampirism(v).map(c -> c.canBecomeVampire()).orElse(false)) {
            return Optional.of(Kind.VILLAGER);
        }
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType());
        return id.getNamespace().equals("werewolves") && WEREWOLF_IDS.contains(id.getPath()) ? Optional.of(Kind.WEREWOLF) : Optional.empty();
    }

    /** Leashed, a pack Brother or snapped: cannot resist at any health. */
    public static boolean restrained(LivingEntity e) {
        return e instanceof Mob m && (m.isLeashed() || NpcMembers.bondOf(m).isPresent()) || SnappedEffect.isSnapped(e);
    }

    public static void feed(LivingEntity target, BloodSource source) {
        target.setData(SpeciesRegistries.NPC_BLOOD, new NpcBlood(source.id(), source.name(), source.kind(), target.level().getGameTime() + SpeciesConfig.vampireBloodTicks()));
    }

    private static void onDeath(LivingDeathEvent e) {
        LivingEntity dead = e.getEntity();
        if (!(dead.level() instanceof ServerLevel level) || dead instanceof Player) {
            return;
        }
        Optional<Kind> kind = kindOf(dead);
        if (kind.isEmpty()) {
            return;
        }
        Rises rises = Rises.NOTHING;
        UUID sire = null;
        String sireName = null;
        if (dead.hasData(SpeciesRegistries.NPC_BLOOD) && NpcFeedRules.carrying(dead.getData(SpeciesRegistries.NPC_BLOOD).until(), level.getGameTime())) {
            NpcBlood blood = dead.getData(SpeciesRegistries.NPC_BLOOD);
            rises = NpcFeedRules.rises(kind.get(), blood.kind(), TransitionBlood.accepts(SpeciesConfig.transitionBloodAnyOriginal(), blood.kind().speciesName()));
            sire = blood.source();
            sireName = blood.name();
        } else if (kind.get() == Kind.WEREWOLF && SpeciesConfig.klausMakesHybrids() && e.getSource().getEntity() != null
                && KLAUS.equals(BuiltInRegistries.ENTITY_TYPE.getKey(e.getSource().getEntity().getType()))) {
            rises = Rises.HYBRID;
            sire = NpcOriginal.KLAUS.uuid();
            sireName = e.getSource().getEntity().getName().getString();
        }
        dead.removeData(SpeciesRegistries.NPC_BLOOD);
        switch (rises) {
            case VAMPIRE_VILLAGER -> {
                if (VampirismAPI.getExtendedCreatureVampirism((PathfinderMob) dead).isPresent()) {
                    e.setCanceled(true);
                    dead.setHealth(dead.getMaxHealth());
                    VampirismAPI.getExtendedCreatureVampirism((PathfinderMob) dead).get().makeVampire();
                }
            }
            case HYBRID -> {
                HybridMob h = HybridMobs.HYBRID_MOB.get().create(level);
                if (h != null) {
                    e.setCanceled(true);
                    h.moveTo(dead.getX(), dead.getY(), dead.getZ(), dead.getYRot(), 0f);
                    if (dead.hasCustomName()) {
                        h.setCustomName(dead.getCustomName());
                    }
                    h.setPersistenceRequired();
                    h.chooseSkin(true);
                    level.addFreshEntity(h);
                    SireRecorder.record(sire, sireName, h);
                    dead.discard();
                }
            }
            case NOTHING -> {
            }
        }
    }
}

package net.ofatech.supernaturalbloodlines.parts.supernatural.gametest;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.KillCredit;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.shared.factionguide.Bestiary;
import net.ofatech.supernaturalbloodlines.shared.factionguide.BestiaryTracker;
import net.ofatech.supernaturalbloodlines.shared.factionguide.FactionGuide;
import net.ofatech.supernaturalbloodlines.shared.factionguide.FactionGuideSaved;

/** The Bestiary's discovery and kill credit on a real server. Names no class of an optional mod: creatures are made from their ids. */
@PrefixGameTestTemplate(false)
public final class BestiaryGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private BestiaryGameTests() {
    }

    private static Optional<LivingEntity> make(GameTestHelper helper, String id) {
        Optional<EntityType<?>> type = BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.parse(id));
        if (type.isEmpty()) {
            return Optional.empty();
        }
        Entity e = type.get().create(helper.getLevel());
        if (!(e instanceof LivingEntity living)) {
            return Optional.empty();
        }
        living.setPos(helper.absoluteVec(new Vec3(3.5, 1, 3.5)));
        if (living instanceof net.minecraft.world.entity.Mob mob) {
            mob.setNoAi(true);
        }
        helper.getLevel().addFreshEntity(living);
        return Optional.of(living);
    }

    /** A creature the ordinary death listener credits in this run's mods and parts, or empty when there is none (no Vampirism, no Tensura). */
    private static Optional<LivingEntity> victim(GameTestHelper helper) {
        for (Bestiary.Entry e : Bestiary.ENTRIES) {
            String id = e.id();
            if (Bestiary.creditsKill(id, ModList.get()::isLoaded, EnabledParts::isEnabled)) {
                Optional<LivingEntity> made = make(helper, id);
                if (made.isPresent()) {
                    return made;
                }
            }
        }
        return Optional.empty();
    }

    private static String idOf(Entity e) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();
    }

    private static void die(LivingEntity victim, DamageSource by) {
        NeoForge.EVENT_BUS.post(new LivingDeathEvent(victim, by));
        victim.discard();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void nearVampireGetsMet(GameTestHelper helper) {
        if (!ModList.get().isLoaded("vampirism")) {
            helper.succeed();
            return;
        }
        ServerPlayer p = TestPlayers.create(helper);
        LivingEntity vampire = make(helper, "vampirism:vampire").orElseThrow();
        try {
            p.setGameMode(GameType.SPECTATOR);
            helper.assertTrue(!BestiaryTracker.tick(p), "a spectator met something");
            p.setGameMode(GameType.SURVIVAL);
            helper.assertTrue(BestiaryTracker.tick(p), "nothing was written near a vampire");
            helper.assertTrue(FactionGuideSaved.found(p).contains(FactionGuide.met("vampirism:vampire")), "not met: " + FactionGuideSaved.found(p));
            helper.assertTrue(!BestiaryTracker.tick(p), "a second look wrote again");
        } finally {
            vampire.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void hybridKillGivesSlain(GameTestHelper helper) {
        String id = NS + ":hybrid_mob";
        if (!Bestiary.creditsKill(id, ModList.get()::isLoaded, EnabledParts::isEnabled)) {
            helper.succeed(); // no species part, or no Werewolves: the Hybrid is not in this run
            return;
        }
        LivingEntity hybrid = make(helper, id).orElseThrow(() -> new AssertionError("the Hybrid is credited but cannot be made"));
        ServerPlayer p = TestPlayers.create(helper);
        die(hybrid, p.damageSources().playerAttack(p));
        helper.assertTrue(FactionGuideSaved.found(p).containsAll(List.of(Bestiary.slain(id), FactionGuide.met(id))), "no slain and met: " + FactionGuideSaved.found(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void tamedWolfKillCreditsOwner(GameTestHelper helper) {
        Optional<LivingEntity> v = victim(helper);
        if (v.isEmpty()) {
            helper.succeed();
            return;
        }
        ServerPlayer owner = TestPlayers.create(helper);
        Wolf wolf = EntityType.WOLF.create(helper.getLevel());
        wolf.setPos(helper.absoluteVec(new Vec3(2.5, 1, 2.5)));
        wolf.tame(owner);
        KillCredit.overridePlayers(List.of(owner));
        try {
            die(v.get(), helper.getLevel().damageSources().mobAttack(wolf));
        } finally {
            KillCredit.overridePlayers(null);
            wolf.discard();
        }
        String id = idOf(v.get());
        helper.assertTrue(FactionGuideSaved.found(owner).contains(Bestiary.slain(id)), "the owner got no credit for " + id + ": " + FactionGuideSaved.found(owner));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void voidKillCreditsNobody(GameTestHelper helper) {
        Optional<LivingEntity> first = victim(helper);
        if (first.isEmpty()) {
            helper.succeed();
            return;
        }
        ServerPlayer p = TestPlayers.create(helper);
        // the void and /kill name no attacker; the killer would come from the kill credit
        first.get().setLastHurtByPlayer(p);
        die(first.get(), helper.getLevel().damageSources().fellOutOfWorld());
        LivingEntity second = victim(helper).orElseThrow();
        second.setLastHurtByPlayer(p);
        die(second, helper.getLevel().damageSources().genericKill());
        // a bare /damage: generic, from nobody
        LivingEntity fourth = victim(helper).orElseThrow();
        fourth.setLastHurtByPlayer(p);
        die(fourth, helper.getLevel().damageSources().generic());
        helper.assertTrue(FactionGuideSaved.found(p).stream().noneMatch(s -> s.startsWith("slain:")), "a void, /kill or /damage death gave credit: " + FactionGuideSaved.found(p));
        // control: the same kill credit with a real blow counts
        LivingEntity third = victim(helper).orElseThrow();
        third.setLastHurtByPlayer(p);
        die(third, helper.getLevel().damageSources().magic());
        helper.assertTrue(FactionGuideSaved.found(p).contains(Bestiary.slain(idOf(third))), "control: the kill credit gave nothing");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void peacefulKillGivesNoSlain(GameTestHelper helper) {
        String id = NS + ":werewolf_villager";
        if (Bestiary.visible(ModList.get()::isLoaded, EnabledParts::isEnabled).stream().noneMatch(e -> e.id().equals(id))) {
            helper.succeed(); // no Werewolves: no werewolf villager in this run
            return;
        }
        LivingEntity villager = make(helper, id).orElseThrow(() -> new AssertionError("the werewolf villager is shown but cannot be made"));
        ServerPlayer p = TestPlayers.create(helper);
        die(villager, p.damageSources().playerAttack(p));
        helper.assertTrue(!FactionGuideSaved.found(p).contains(Bestiary.slain(id)), "a peaceful kill gave slain");
        helper.succeed();
    }
}

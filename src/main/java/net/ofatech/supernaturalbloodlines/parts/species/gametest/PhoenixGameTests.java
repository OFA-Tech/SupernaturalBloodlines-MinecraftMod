package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.network.GlowPayload;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.hunter.HunterEvents;
import net.ofatech.supernaturalbloodlines.parts.species.phoenix.HerbPasteItem;
import net.ofatech.supernaturalbloodlines.parts.species.phoenix.PhoenixData;
import net.ofatech.supernaturalbloodlines.parts.species.phoenix.PhoenixRegistries;
import net.ofatech.supernaturalbloodlines.parts.species.phoenix.PhoenixTracking;

/** The Phoenix Sword (R820 to R822): the X mark, who feels it, the herb paste, and the killing stab. Needs Vampirism only. */
@PrefixGameTestTemplate(false)
public final class PhoenixGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private PhoenixGameTests() {}

    @SuppressWarnings("unchecked")
    private static Mob vampireMob(GameTestHelper helper) {
        return helper.spawnWithNoFreeWill((EntityType<Mob>) BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("vampirism:vampire")), new Vec3(2.5, 1, 2.5));
    }

    private static ServerPlayer swordsman(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createDuelist(helper);
        p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(PhoenixRegistries.PHOENIX_SWORD.get()));
        return p;
    }

    private static ServerPlayer vampirePlayer(GameTestHelper helper, Species species) {
        ServerPlayer p = TestPlayers.createDuelist(helper);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(species).build());
        return p;
    }

    private static PhoenixData data(ServerPlayer p) {
        return PhoenixData.get(p.server);
    }

    private static DamageSource stab(ServerPlayer by) {
        return by.damageSources().playerAttack(by);
    }

    private static void clean(PhoenixData data, ServerPlayer... players) {
        HunterEvents.overrideOnline(null);
        GlowPayload.overrideSpy(null);
        SpeciesConfig.overridePhoenixSword(null);
        for (ServerPlayer p : players) {
            data.unmark(p.getUUID());
            data.clearHaunt(p.getUUID());
            data.takeTrap(p.getUUID(), 0);
            BloodlineAccess.set(p, BloodlineState.NONE);
        }
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aSwordHitThatLeavesAVampireAliveMarksIt(GameTestHelper helper) {
        ServerPlayer hunter = swordsman(helper);
        Mob vampire = vampireMob(helper);
        PhoenixData data = data(hunter);
        try {
            vampire.hurt(stab(hunter), 1.0F);
            helper.assertTrue(vampire.isAlive(), "the vampire died of one point");
            PhoenixData.Mark mark = data.markOf(vampire.getUUID());
            helper.assertTrue(mark != null && mark.marker().equals(hunter.getUUID()), "no mark, or the wrong marker: " + mark);
            helper.assertTrue(vampire.hasEffect(PhoenixRegistries.PHOENIX_SCAR), "the X is not on the vampire");
            helper.assertTrue(!data.takeTrap(vampire.getUUID(), 0), "a wound that did not kill trapped a soul");
        } finally {
            data.unmark(vampire.getUUID());
            vampire.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theSwordLeavesAHumanAndOtherWeaponsAlone(GameTestHelper helper) {
        ServerPlayer hunter = swordsman(helper);
        ServerPlayer plain = TestPlayers.createDuelist(helper);
        plain.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(net.minecraft.world.item.Items.IRON_SWORD));
        Mob vampire = vampireMob(helper);
        Mob villager = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(4.5, 1, 4.5));
        PhoenixData data = data(hunter);
        try {
            villager.hurt(stab(hunter), 1.0F);
            helper.assertTrue(data.markOf(villager.getUUID()) == null, "a zombie was marked");
            vampire.hurt(stab(plain), 1.0F);
            helper.assertTrue(data.markOf(vampire.getUUID()) == null, "an iron sword marked a vampire");
        } finally {
            vampire.discard();
            villager.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void withTheSwitchOffTheSwordMarksNothing(GameTestHelper helper) {
        ServerPlayer hunter = swordsman(helper);
        Mob vampire = vampireMob(helper);
        SpeciesConfig.overridePhoenixSword(false);
        try {
            vampire.hurt(stab(hunter), 1.0F);
            helper.assertTrue(data(hunter).markOf(vampire.getUUID()) == null, "the switch is off and the vampire is marked");
        } finally {
            clean(data(hunter));
            vampire.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theMarkerSensesTheMarkedAndPasteHidesIt(GameTestHelper helper) {
        ServerPlayer hunter = swordsman(helper);
        ServerPlayer prey = vampirePlayer(helper, Species.HERETIC);
        Vec3 here = helper.absoluteVec(new Vec3(3, 1, 3));
        hunter.setPos(here);
        prey.setPos(here.add(10, 0, 0));
        PhoenixData data = data(hunter);
        List<List<Integer>> seen = new ArrayList<>();
        GlowPayload.overrideSpy((who, ids) -> {
            if (who == hunter) {
                seen.add(ids);
            }
        });
        HunterEvents.overrideOnline(server -> List.of(hunter, prey));
        try {
            data.mark(prey.getUUID(), hunter.getUUID());
            PhoenixTracking.tick(hunter.server);
            helper.assertTrue(seen.size() == 1 && seen.get(0).contains(prey.getId()), "the marker did not sense the marked one: " + seen);
            helper.assertTrue(prey.hasEffect(PhoenixRegistries.PHOENIX_SCAR) && prey.getEffect(PhoenixRegistries.PHOENIX_SCAR).isVisible(), "the scar is not shown");

            helper.assertTrue(HerbPasteItem.apply(prey), "the paste found no mark");
            seen.clear();
            PhoenixTracking.tick(hunter.server);
            helper.assertTrue(seen.isEmpty(), "a hidden mark still glows: " + seen);
            helper.assertTrue(data.markOf(prey.getUUID()) != null, "the paste took the mark away");
            MobEffectInstance scar = prey.getEffect(PhoenixRegistries.PHOENIX_SCAR);
            helper.assertTrue(scar != null && !scar.isVisible(), "the hidden mark's icon is still shown");

            prey.setPos(here.add(200, 0, 0));
            data.hide(prey.getUUID(), 0);
            seen.clear();
            PhoenixTracking.tick(hunter.server);
            helper.assertTrue(seen.isEmpty(), "a mark 200 blocks away glows");
        } finally {
            clean(data, hunter, prey);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void pasteNeedsAMark(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        helper.assertTrue(!HerbPasteItem.apply(p), "the paste worked on someone with no mark");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aKillingStabOnAnNpcVampireDropsASoul(GameTestHelper helper) {
        ServerPlayer hunter = swordsman(helper);
        Mob vampire = vampireMob(helper);
        vampire.setHealth(1.0F);
        try {
            vampire.hurt(stab(hunter), 50.0F);
            helper.assertTrue(!vampire.isAlive(), "the vampire survived a killing blow");
            int souls = 0;
            for (ItemEntity i : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(vampire.blockPosition()).inflate(4))) {
                if (i.getItem().is(PhoenixRegistries.PHOENIX_SOUL.get())) {
                    souls += i.getItem().getCount();
                    i.discard();
                }
            }
            helper.assertTrue(souls == 1, "souls dropped: " + souls);
        } finally {
            vampire.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aKillingStabOnAPlayerHauntsTheRespawn(GameTestHelper helper) {
        ServerPlayer hunter = swordsman(helper);
        ServerPlayer victim = vampirePlayer(helper, Species.HERETIC);
        PhoenixData data = data(hunter);
        try {
            victim.setHealth(0.5F);
            TestPlayers.withPvp(helper.getLevel(), true, () -> victim.hurt(stab(hunter), 10.0F)); // the test player's die() posts the death
            helper.assertTrue(data.hauntedUntil(victim.getUUID()) > hunter.server.overworld().getGameTime(), "no haunting was owed after the killing stab");
            NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerRespawnEvent(victim, false));
            MobEffectInstance haunted = victim.getEffect(PhoenixRegistries.HAUNTED);
            helper.assertTrue(haunted != null && haunted.getAmplifier() == 1, "the respawn is not haunted (Weakness II level): " + haunted);
            helper.assertTrue(haunted.getDuration() > 11000 && haunted.getDuration() <= 12000, "the haunting is " + haunted.getDuration() + " ticks, not about 12000");
        } finally {
            clean(data, hunter, victim);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anOriginalIsNeverTrapped(GameTestHelper helper) {
        ServerPlayer hunter = swordsman(helper);
        ServerPlayer original = vampirePlayer(helper, Species.ORIGINAL);
        PhoenixData data = data(hunter);
        try {
            original.setHealth(0.5F);
            TestPlayers.withPvp(helper.getLevel(), true, () -> original.hurt(stab(hunter), 10.0F));
            helper.assertTrue(data.hauntedUntil(original.getUUID()) == 0, "an Original was haunted by the sword");
            NeoForge.EVENT_BUS.post(new LivingDeathEvent(original, stab(hunter)));
            helper.assertTrue(data.hauntedUntil(original.getUUID()) == 0, "an Original's death was a soul trap");
        } finally {
            clean(data, hunter, original);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHauntedPlayerWhoLogsInKeepsTheHaunting(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        PhoenixData data = data(p);
        try {
            data.haunt(p.getUUID(), p.server.overworld().getGameTime() + 6000);
            NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedInEvent(p));
            helper.assertTrue(p.hasEffect(PhoenixRegistries.HAUNTED), "a login lost the haunting");
        } finally {
            clean(data, p);
        }
        helper.succeed();
    }
}

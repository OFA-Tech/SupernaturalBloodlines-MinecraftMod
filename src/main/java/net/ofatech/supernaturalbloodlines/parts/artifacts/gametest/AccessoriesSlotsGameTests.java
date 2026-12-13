package net.ofatech.supernaturalbloodlines.parts.artifacts.gametest;

import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.api.slot.SlotReference;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactSlots;
import net.ofatech.supernaturalbloodlines.parts.artifacts.SunRing;

/** Links Accessories: registered only inside the artifacts part, which needs Vampirism, and only with Accessories loaded. The Resurrection Ring works from an Accessories slot as from Curios. */
@PrefixGameTestTemplate(false)
public final class AccessoriesSlotsGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private AccessoriesSlotsGameTests() {
    }

    private static SlotReference equip(GameTestHelper helper, ServerPlayer p, int charges) {
        ItemStack ring = new ItemStack(ArtifactItems.RESURRECTION_RING.get());
        ring.set(ArtifactItems.CHARGES.get(), charges);
        ring.set(ArtifactItems.BOUND_TO.get(), p.getUUID());
        AccessoriesCapability cap = AccessoriesCapability.get(p);
        helper.assertTrue(cap != null, "the player has no Accessories capability");
        SlotReference ref = cap.attemptToEquipAccessory(ring);
        helper.assertTrue(ref != null, "the Resurrection Ring could not be put in an Accessories slot");
        return ref;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void sunRingInAnAccessoriesSlotIsSeenForTheVignette(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        helper.assertTrue(!SunRing.wornBy(p), "control: a Sun Ring is worn with none");
        AccessoriesCapability cap = AccessoriesCapability.get(p);
        helper.assertTrue(cap != null, "the player has no Accessories capability");
        helper.assertTrue(cap.attemptToEquipAccessory(RingGameTests.ring(ArtifactItems.SUN_RING.get(), p.getUUID())) != null, "the Sun Ring could not be put in an Accessories slot");
        helper.assertTrue(SunRing.wornBy(p), "the wearer's own Sun Ring in an Accessories slot is not seen");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void resurrectionRingInAnAccessoriesSlotIsFoundAndLosesACharge(GameTestHelper helper) {
        ServerPlayer victim = TestPlayers.createMortal(helper);
        SlotReference ref = equip(helper, victim, 3);
        helper.assertTrue(ArtifactSlots.findWorn(victim, ArtifactItems.RESURRECTION_RING.get()).orElse(null) == ref.getStack(),
                "findWorn did not return the stack in the Accessories slot");
        @SuppressWarnings("unchecked")
        Mob vampire = helper.spawnWithNoFreeWill((EntityType<Mob>) BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("vampirism:vampire")), new BlockPos(1, 1, 1));
        victim.setHealth(victim.getMaxHealth());
        victim.invulnerableTime = 0;
        victim.hurt(victim.damageSources().mobAttack(vampire), 1000f);
        helper.assertTrue(victim.isAlive() && victim.getHealth() == victim.getMaxHealth(), "the ring in the Accessories slot did not save the victim: " + victim.getHealth());
        int left = ref.getStack().getOrDefault(ArtifactItems.CHARGES.get(), -1);
        helper.assertTrue(left == 2, "expected 2 charges left on the ring in the slot, got " + left);
        helper.succeed();
    }

    /** Review Focus 2: a bound Vervain Locket in an Accessories necklace slot is seen exactly once and gives compulsion immunity. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void piecesInAccessoriesSlotsSeenOnce(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        helper.assertTrue(!net.ofatech.supernaturalbloodlines.parts.artifacts.VervainRules.compulsionImmune(p), "control: immune with nothing worn");
        ItemStack locket = new ItemStack(ArtifactItems.VERVAIN_NECKLACE.get());
        locket.set(ArtifactItems.BOUND_TO.get(), p.getUUID());
        AccessoriesCapability cap = AccessoriesCapability.get(p);
        helper.assertTrue(cap != null, "the player has no Accessories capability");
        SlotReference ref = cap.attemptToEquipAccessory(locket);
        helper.assertTrue(ref != null && ref.slotName().equals("necklace"), "the Vervain Locket did not go in the Accessories necklace slot: " + (ref == null ? null : ref.slotName()));
        long seen = ArtifactSlots.slotted(p).stream().filter(s -> s.is(ArtifactItems.VERVAIN_NECKLACE.get())).count();
        helper.assertTrue(seen == 1, "the locket is seen " + seen + " times in the slots");
        helper.assertTrue(net.ofatech.supernaturalbloodlines.parts.artifacts.VervainRules.compulsionImmune(p), "a bound Vervain Locket in an Accessories slot gave no compulsion immunity");
        helper.succeed();
    }}

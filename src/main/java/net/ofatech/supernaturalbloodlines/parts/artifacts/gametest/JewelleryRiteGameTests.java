package net.ofatech.supernaturalbloodlines.parts.artifacts.gametest;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;
import net.ofatech.supernaturalbloodlines.parts.artifacts.jewellery.Metal;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.gametest.RiteTestSupport;

/** Task 4: rites that bind every form, forge each piece and fuse the black stone. */
@PrefixGameTestTemplate(false)
public final class JewelleryRiteGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private JewelleryRiteGameTests() {
    }

    // ---- bind-only wards accept any form via master tags ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void wardOfDaylightBindsANecklaceAsANecklace(GameTestHelper helper) {
        if (ArtifactsPresentGameTests.withoutEnchanted(helper)) {
            return;
        }
        ServerPlayer target = vampire(helper);
        RiteTestSupport.place(helper, target);
        try {
            ItemStack necklace = new ItemStack(ArtifactItems.SUN_NECKLACE.get());
            necklace.set(ArtifactItems.METAL.get(), Metal.GOLD);
            RiteTestSupport.start(helper, "ward_of_daylight", target, List.of(necklace));
            List<ItemStack> dropped = dropped(helper, ArtifactItems.SUN_NECKLACE.get());
            helper.assertTrue(dropped.size() == 1, "expected one necklace, got " + dropped.size());
            helper.assertTrue(dropped.get(0).is(ArtifactItems.SUN_NECKLACE.get()), "the necklace became something else");
            helper.assertTrue(ArtifactItems.metal(dropped.get(0)) == Metal.GOLD, "the metal was lost");
            helper.assertTrue(target.getUUID().equals(dropped.get(0).get(ArtifactItems.BOUND_TO.get())), "not bound to the player on the circle");
        } finally {
            RiteTestSupport.remove(helper, target);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void wardRefusesForeignNecklace(GameTestHelper helper) {
        if (ArtifactsPresentGameTests.withoutEnchanted(helper)) {
            return;
        }
        ServerPlayer owner = vampire(helper);
        ServerPlayer thief = vampire(helper);
        RiteTestSupport.place(helper, thief);
        try {
            ItemStack necklace = new ItemStack(ArtifactItems.SUN_NECKLACE.get());
            necklace.set(ArtifactItems.BOUND_TO.get(), owner.getUUID());
            RiteTestSupport.start(helper, "ward_of_daylight", thief, List.of(necklace));
            List<ItemStack> dropped = dropped(helper, ArtifactItems.SUN_NECKLACE.get());
            helper.assertTrue(dropped.size() == 1, "expected the necklace back, got " + dropped.size());
            helper.assertTrue(owner.getUUID().equals(dropped.get(0).get(ArtifactItems.BOUND_TO.get())), "a bound necklace was rebound");
        } finally {
            RiteTestSupport.remove(helper, thief);
        }
        helper.succeed();
    }

    // ---- craft-and-bind rites set metal from the ingot ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void forgedSunRingTakesGoldMetal(GameTestHelper helper) {
        if (ArtifactsPresentGameTests.withoutEnchanted(helper)) {
            return;
        }
        ServerPlayer target = vampire(helper);
        RiteTestSupport.place(helper, target);
        try {
            List<ItemStack> materials = List.of(
                    new ItemStack(net.minecraft.world.item.Items.SUNFLOWER, 2),
                    new ItemStack(net.minecraft.world.item.Items.GLOWSTONE_DUST, 4),
                    new ItemStack(net.minecraft.world.item.Items.GOLD_INGOT, 4),
                    new ItemStack(net.minecraft.world.item.Items.GLOWSTONE, 1));
            RiteTestSupport.start(helper, "bind_forge_sun_ring", target, materials);
            List<ItemStack> rings = dropped(helper, ArtifactItems.SUN_RING.get());
            helper.assertTrue(rings.size() == 1, "expected one ring, got " + rings.size());
            helper.assertTrue(ArtifactItems.metal(rings.get(0)) == Metal.GOLD, "the ring is not gold: " + ArtifactItems.metal(rings.get(0)));
            helper.assertTrue(target.getUUID().equals(rings.get(0).get(ArtifactItems.BOUND_TO.get())), "not bound");
        } finally {
            RiteTestSupport.remove(helper, target);
        }
        helper.succeed();
    }

    // ---- fusion rite makes the Black Resurrection Stone ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void fusionMakesTheStone(GameTestHelper helper) {
        if (ArtifactsPresentGameTests.withoutEnchanted(helper)) {
            return;
        }
        ServerPlayer caster = TestPlayers.createVulnerable(helper);
        RiteTestSupport.place(helper, caster);
        try {
            List<ItemStack> materials = List.of(
                    new ItemStack(net.minecraft.world.item.Items.LAPIS_LAZULI, 4),
                    new ItemStack(ArtifactItems.BLACK_KYANITE.get(), 1),
                    new ItemStack(net.minecraft.world.item.Items.NETHERITE_INGOT, 1));
            RiteTestSupport.start(helper, "fuse_resurrection_stone", caster, materials);
            List<ItemStack> stones = dropped(helper, ArtifactItems.BLACK_RESURRECTION_STONE.get());
            helper.assertTrue(stones.size() == 1, "expected one stone, got " + stones.size());
        } finally {
            RiteTestSupport.remove(helper, caster);
        }
        helper.succeed();
    }

    // ---- Ward of Return makes a netherite Gilbert signet ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void wardOfReturnMakesANetheriteSignet(GameTestHelper helper) {
        if (ArtifactsPresentGameTests.withoutEnchanted(helper)) {
            return;
        }
        ServerPlayer caster = TestPlayers.createVulnerable(helper);
        RiteTestSupport.place(helper, caster);
        try {
            List<ItemStack> materials = List.of(
                    new ItemStack(ArtifactItems.BLACK_RESURRECTION_STONE.get(), 1),
                    new ItemStack(net.minecraft.world.item.Items.NETHERITE_INGOT, 1),
                    new ItemStack(net.minecraft.world.item.Items.DIAMOND, 1));
            RiteTestSupport.start(helper, "ward_of_return", caster, materials);
            List<ItemStack> rings = dropped(helper, ArtifactItems.RESURRECTION_RING.get());
            helper.assertTrue(rings.size() == 1, "expected one ring, got " + rings.size());
            helper.assertTrue(ArtifactItems.metal(rings.get(0)) == Metal.NETHERITE, "not netherite: " + ArtifactItems.metal(rings.get(0)));
            helper.assertTrue(rings.get(0).getOrDefault(ArtifactItems.CHARGES.get(), 0) == 3, "charges not 3");
            helper.assertTrue(caster.getUUID().equals(rings.get(0).get(ArtifactItems.BOUND_TO.get())), "not bound");
        } finally {
            RiteTestSupport.remove(helper, caster);
        }
        helper.succeed();
    }

    // ---- every rite's own items start that rite and no other (Enchanted picks the first match: more shapes, then more item entries, then registry order) ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void everyJewelleryRiteIsTheOneItsOwnItemsStart(GameTestHelper helper) {
        if (ArtifactsPresentGameTests.withoutEnchanted(helper)) {
            return;
        }
        List<String> rites = new ArrayList<>(List.of("ward_of_daylight", "bind_forge_sun_ring", "bind_forge_sun_necklace", "bind_forge_sun_bracelet",
                "ward_of_vervain", "bind_forge_vervain_ring", "bind_forge_vervain_necklace", "bind_forge_vervain_bracelet", "ward_of_return", "bind_resurrection_ring"));
        if (ArtifactItems.MOON_RING != null) {
            rites.addAll(List.of("ward_of_the_moon", "bind_forge_moon_ring", "bind_forge_moon_necklace", "bind_forge_moon_bracelet"));
        }
        for (String rite : rites) {
            List<ItemStack> items = RiteTestSupport.type(helper, rite).getItems();
            var first = RiteTestSupport.firstMatching(helper, items);
            helper.assertTrue(first.filter(rite::equals).isPresent(), rite + "'s own items start " + first + " instead");
            // no other rite of ours asks for exactly these items: a tie would be settled by the registry order alone
            for (String other : rites) {
                if (!other.equals(rite)) {
                    List<ItemStack> theirs = RiteTestSupport.type(helper, other).getItems();
                    helper.assertFalse(sameItems(items, theirs), rite + " and " + other + " ask for the same items");
                }
            }
        }
        helper.succeed();
    }

    /** The ward's ring slot takes the locket or bracelet in a real circle too: Enchanted's match goes through rite_item_tags (sun_ring -> #sunlight_ring). */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aLocketOrBraceletInTheWardsCircleStartsTheWard(GameTestHelper helper) {
        if (ArtifactsPresentGameTests.withoutEnchanted(helper)) {
            return;
        }
        for (var piece : List.of(ArtifactItems.SUN_NECKLACE.get(), ArtifactItems.SUN_BRACELET.get())) {
            List<ItemStack> thrown = List.of(new ItemStack(piece), new ItemStack(net.minecraft.world.item.Items.SUNFLOWER, 2), new ItemStack(net.minecraft.world.item.Items.GLOWSTONE_DUST, 4));
            helper.assertTrue(RiteTestSupport.firstMatching(helper, thrown).filter("ward_of_daylight"::equals).isPresent(), piece + " does not start the Ward of Daylight");
        }
        for (var piece : List.of(ArtifactItems.VERVAIN_NECKLACE.get(), ArtifactItems.VERVAIN_BRACELET.get())) {
            List<ItemStack> thrown = List.of(new ItemStack(piece), new ItemStack(ArtifactItems.VERVAIN.get(), 2), new ItemStack(net.minecraft.world.item.Items.CANDLE));
            helper.assertTrue(RiteTestSupport.firstMatching(helper, thrown).filter("ward_of_vervain"::equals).isPresent(), piece + " does not start the Ward of Vervain");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void forgedSunPiecesAreMadeBoundAndGold(GameTestHelper helper) {
        if (ArtifactsPresentGameTests.withoutEnchanted(helper)) {
            return;
        }
        ServerPlayer target = vampire(helper);
        RiteTestSupport.place(helper, target);
        try {
            forges(helper, target, "bind_forge_sun_necklace", ArtifactItems.SUN_NECKLACE.get(), Metal.GOLD);
            forges(helper, target, "bind_forge_sun_bracelet", ArtifactItems.SUN_BRACELET.get(), Metal.GOLD);
        } finally {
            RiteTestSupport.remove(helper, target);
        }
        helper.succeed();
    }

    /** Vervain is anyone's: a plain human and a vampire both get their piece, iron from the rite's ingots. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void forgedVervainPiecesBindAnyFaction(GameTestHelper helper) {
        if (ArtifactsPresentGameTests.withoutEnchanted(helper)) {
            return;
        }
        for (ServerPlayer target : List.of(TestPlayers.createVulnerable(helper), vampire(helper))) {
            RiteTestSupport.place(helper, target);
            try {
                forges(helper, target, "bind_forge_vervain_ring", ArtifactItems.VERVAIN_RING.get(), Metal.IRON);
                forges(helper, target, "bind_forge_vervain_necklace", ArtifactItems.VERVAIN_NECKLACE.get(), Metal.IRON);
                forges(helper, target, "bind_forge_vervain_bracelet", ArtifactItems.VERVAIN_BRACELET.get(), Metal.IRON);
            } finally {
                RiteTestSupport.remove(helper, target);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void wardOfVervainBindsALocketAsALocket(GameTestHelper helper) {
        if (ArtifactsPresentGameTests.withoutEnchanted(helper)) {
            return;
        }
        ServerPlayer target = TestPlayers.createVulnerable(helper);
        RiteTestSupport.place(helper, target);
        try {
            ItemStack locket = new ItemStack(ArtifactItems.VERVAIN_NECKLACE.get());
            locket.set(ArtifactItems.METAL.get(), Metal.SILVER);
            RiteTestSupport.start(helper, "ward_of_vervain", target, List.of(locket, new ItemStack(ArtifactItems.VERVAIN.get(), 2), new ItemStack(net.minecraft.world.item.Items.CANDLE)));
            List<ItemStack> out = dropped(helper, ArtifactItems.VERVAIN_NECKLACE.get());
            helper.assertTrue(out.size() == 1, "expected one locket, got " + out.size());
            helper.assertTrue(ArtifactItems.metal(out.get(0)) == Metal.SILVER, "the metal was lost");
            helper.assertTrue(target.getUUID().equals(out.get(0).get(ArtifactItems.BOUND_TO.get())), "not bound to the one on the circle");
        } finally {
            RiteTestSupport.remove(helper, target);
        }
        helper.succeed();
    }

    /** The fusion only makes the stone (Enchanted's create_item): nothing is bound, and it works with nobody on the circle. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void theFusedStoneIsNotBound(GameTestHelper helper) {
        if (ArtifactsPresentGameTests.withoutEnchanted(helper)) {
            return;
        }
        ServerPlayer caster = TestPlayers.createVulnerable(helper);
        RiteTestSupport.place(helper, caster);
        try {
            RiteTestSupport.start(helper, "fuse_resurrection_stone", caster, RiteTestSupport.type(helper, "fuse_resurrection_stone").getItems());
            List<ItemStack> stones = dropped(helper, ArtifactItems.BLACK_RESURRECTION_STONE.get());
            helper.assertTrue(stones.size() == 1, "expected one stone, got " + stones.size());
            helper.assertTrue(stones.get(0).get(ArtifactItems.BOUND_TO.get()) == null, "the stone was bound");
        } finally {
            RiteTestSupport.remove(helper, caster);
        }
        helper.succeed();
    }

    /** Runs {@code rite} on its own items and checks one {@code piece} came out, bound to {@code target}, in {@code metal}. */
    static void forges(GameTestHelper helper, ServerPlayer target, String rite, net.minecraft.world.item.Item piece, Metal metal) {
        RiteTestSupport.clearDropped(helper);
        RiteTestSupport.start(helper, rite, target, RiteTestSupport.type(helper, rite).getItems());
        List<ItemStack> out = dropped(helper, piece);
        helper.assertTrue(out.size() == 1, rite + ": expected one " + piece + ", got " + out.size());
        helper.assertTrue(ArtifactItems.metal(out.get(0)) == metal, rite + ": " + ArtifactItems.metal(out.get(0)) + ", not " + metal);
        helper.assertTrue(target.getUUID().equals(out.get(0).get(ArtifactItems.BOUND_TO.get())), rite + ": not bound to the one on the circle");
        RiteTestSupport.clearDropped(helper);
    }

    private static boolean sameItems(List<ItemStack> a, List<ItemStack> b) {
        if (a.size() != b.size()) {
            return false;
        }
        return a.stream().allMatch(x -> b.stream().anyMatch(y -> ItemStack.isSameItem(x, y) && x.getCount() == y.getCount()));
    }

    // ---- helpers ----

    private static ServerPlayer vampire(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createVulnerable(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1), "could not make a vampire");
        return p;
    }

    private static List<ItemStack> dropped(GameTestHelper helper, net.minecraft.world.item.Item item) {
        List<ItemStack> out = new ArrayList<>();
        for (ItemEntity i : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(RiteTestSupport.centre(helper)).inflate(1.5))) {
            if (i.getItem().is(item)) {
                out.add(i.getItem());
            }
        }
        return out;
    }
}
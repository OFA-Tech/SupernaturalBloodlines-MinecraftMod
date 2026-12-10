package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.species.line.LineIndex;
import net.minecraft.world.effect.MobEffectInstance;
import net.ofatech.supernaturalbloodlines.parts.species.hybrid.Venom;
import net.ofatech.supernaturalbloodlines.parts.species.item.BloodDrink;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.gametest.RecordingPlayer;
import net.ofatech.supernaturalbloodlines.parts.species.item.BloodBottles;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.blood.BloodKind;
import net.ofatech.supernaturalbloodlines.core.blood.BloodSource;
import net.ofatech.supernaturalbloodlines.core.bloodline.NpcOriginal;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;
import net.ofatech.supernaturalbloodlines.parts.species.item.BloodMigration;
import net.ofatech.supernaturalbloodlines.parts.species.item.BloodStamp;

/** The one Vampire Blood item (R363): its old ids are aliases (R367), it shows only its name. Needs no Werewolves. */
@PrefixGameTestTemplate(false)
public final class VampireBloodGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final String OLD_ORIGINAL = NS + ":original_blood";
    private static final String OLD_HYBRID = NS + ":hybrid_blood";
    private static final String NAME_KEY = "item." + NS + ".vampire_blood";
    private static final UUID MIKAEL = NpcOriginal.MIKAEL.uuid();

    private VampireBloodGameTests() {
    }

    private static ItemStack sealed(BloodKind kind, UUID id, String name) {
        ItemStack s = new ItemStack(SpeciesRegistries.VAMPIRE_BLOOD.get());
        BloodStamp.write(s, new BloodSource(id, name, false, kind));
        return s;
    }

    /** Rewrites every {@code id} string that names Vampire Blood, at any depth: what a world saved with the old item ids looks like. */
    private static void asSavedBefore(Tag tag, String oldId) {
        if (tag instanceof CompoundTag c) {
            for (String key : List.copyOf(c.getAllKeys())) {
                Tag child = c.get(key);
                if ("id".equals(key) && child instanceof StringTag s && s.getAsString().equals(NS + ":vampire_blood")) {
                    c.putString("id", oldId);
                } else {
                    asSavedBefore(child, oldId);
                }
            }
        } else if (tag instanceof ListTag l) {
            for (Tag child : l) {
                asSavedBefore(child, oldId);
            }
        }
    }

    private static ItemStack decoded(GameTestHelper helper, ItemStack stack, String oldId) {
        var ra = helper.getLevel().registryAccess();
        Tag saved = stack.save(ra);
        asSavedBefore(saved, oldId);
        return ItemStack.parse(ra, saved).orElse(ItemStack.EMPTY);
    }

    private static boolean sameSeal(ItemStack stack, UUID id, BloodKind kind) {
        return stack.is(SpeciesRegistries.VAMPIRE_BLOOD.get()) && BloodStamp.read(stack).filter(s -> s.id().equals(id) && s.kind() == kind).isPresent();
    }

    // ---- R367: old ids load as Vampire Blood ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void oldOriginalBloodLoadsAsVampireBlood(GameTestHelper helper) {
        UUID id = UUID.randomUUID();
        ItemStack back = decoded(helper, sealed(BloodKind.ORIGINAL, id, "Elena"), OLD_ORIGINAL);
        helper.assertTrue(sameSeal(back, id, BloodKind.ORIGINAL), "an old Original's Blood did not load as a sealed Vampire Blood: " + back);
        helper.succeed();
    }

    /** D3: hybrid_blood is not an alias (a bare one from the first release has no seal): it loads as the hidden legacy item, which converts on its first touch. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void oldSealedHybridBloodLoadsAsTheLegacyItemAndKeepsItsSealWhenConverted(GameTestHelper helper) {
        UUID id = UUID.randomUUID();
        ItemStack back = decoded(helper, sealed(BloodKind.ORIGINAL_HYBRID, id, "Klaus"), OLD_HYBRID);
        helper.assertTrue(back.is(SpeciesRegistries.HYBRID_BLOOD.get()), "an old Hybrid's Blood did not load as the legacy item: " + back);
        ItemStack now = BloodMigration.convert(back);
        helper.assertTrue(sameSeal(now, id, BloodKind.ORIGINAL_HYBRID) && now.getCount() == back.getCount(), "the seal was not kept: " + now);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void bareOldHybridBloodConvertsToAHybridBottle(GameTestHelper helper) {
        ItemStack bare = new ItemStack(SpeciesRegistries.HYBRID_BLOOD.get(), 3);
        ItemStack now = BloodMigration.convert(bare);
        helper.assertTrue(now.is(SpeciesRegistries.VAMPIRE_BLOOD.get()) && now.getCount() == 3 && BloodStamp.kindOf(now) == BloodKind.HYBRID && BloodStamp.sealed(now),
                "a bare Hybrid's Blood did not become a sealed hybrid bottle: " + now + " " + BloodStamp.kindOf(now));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void untouchedBareHybridBloodStillCures(GameTestHelper helper) {
        RecordingPlayer p = RecordingPlayer.create(helper);
        try {
            helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1), "could not make a vampire");
            venom(p);
            helper.assertTrue(drink(helper, p, new ItemStack(SpeciesRegistries.HYBRID_BLOOD.get())), "a venomed vampire could not drink an old Hybrid's Blood");
            helper.assertTrue(!p.hasEffect(SpeciesRegistries.HYBRID_VENOM) && p.getMainHandItem().is(Items.GLASS_BOTTLE), "venom stays or no bottle back");
        } finally {
            VampirismAPI.factionPlayerHandler(p).leaveFaction(false);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void oldBottleInAChestLoads(GameTestHelper helper) {
        var ra = helper.getLevel().registryAccess();
        UUID id = UUID.randomUUID();
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, Blocks.CHEST);
        ChestBlockEntity before = (ChestBlockEntity) helper.getBlockEntity(pos);
        before.setItem(0, sealed(BloodKind.ORIGINAL, id, "Elena"));
        CompoundTag tag = before.saveWithoutMetadata(ra);
        asSavedBefore(tag, OLD_ORIGINAL);
        before.clearContent();
        before.loadWithComponents(tag, ra);
        helper.assertTrue(sameSeal(before.getItem(0), id, BloodKind.ORIGINAL), "an old bottle in a chest did not load as Vampire Blood: " + before.getItem(0));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void oldBottleInANestedShulkerLoads(GameTestHelper helper) {
        var ra = helper.getLevel().registryAccess();
        UUID id = UUID.randomUUID();
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, Blocks.CHEST);
        ChestBlockEntity chest = (ChestBlockEntity) helper.getBlockEntity(pos);
        ItemStack shulker = new ItemStack(Items.SHULKER_BOX);
        shulker.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(sealed(BloodKind.HYBRID, id, "Elena"))));
        chest.setItem(0, shulker);
        CompoundTag tag = chest.saveWithoutMetadata(ra);
        asSavedBefore(tag, OLD_ORIGINAL);
        chest.clearContent();
        chest.loadWithComponents(tag, ra);
        ItemStack inner = chest.getItem(0).getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyOne();
        helper.assertTrue(sameSeal(inner, id, BloodKind.HYBRID), "an old bottle in a shulker box in a chest did not load as Vampire Blood: " + inner);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void oldBottleOnTheGroundLoads(GameTestHelper helper) {
        UUID id = UUID.randomUUID();
        ItemEntity dropped = new ItemEntity(helper.getLevel(), 1, 2, 1, sealed(BloodKind.ORIGINAL, id, "Elena"));
        CompoundTag tag = new CompoundTag();
        dropped.saveWithoutId(tag);
        asSavedBefore(tag, OLD_ORIGINAL);
        ItemEntity loaded = EntityType.ITEM.create(helper.getLevel());
        loaded.load(tag);
        helper.assertTrue(sameSeal(loaded.getItem(), id, BloodKind.ORIGINAL), "an old bottle on the ground did not load as Vampire Blood: " + loaded.getItem());
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void oldPlainSourceStillMigrates(GameTestHelper helper) {
        var ra = helper.getLevel().registryAccess();
        UUID id = UUID.randomUUID();
        ItemStack old = new ItemStack(SpeciesRegistries.VAMPIRE_BLOOD.get());
        old.set(SpeciesRegistries.BLOOD_SOURCE_COMPONENT.get(), id);
        ItemStack back = decoded(helper, old, OLD_ORIGINAL);
        helper.assertTrue(back.is(SpeciesRegistries.VAMPIRE_BLOOD.get()) && back.has(SpeciesRegistries.BLOOD_SOURCE_COMPONENT.get()), "the old plain source was lost on load: " + back.save(ra));
        helper.assertTrue(BloodStamp.migrate(back) && sameSeal(back, id, BloodKind.ORIGINAL_HYBRID) && !back.has(SpeciesRegistries.BLOOD_SOURCE_COMPONENT.get()),
                "an old plain bottle with no species did not migrate to an Original hybrid's seal");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void unsealedOldOriginalBloodIsCommon(GameTestHelper helper) {
        ItemStack back = decoded(helper, new ItemStack(SpeciesRegistries.VAMPIRE_BLOOD.get()), OLD_ORIGINAL);
        helper.assertTrue(back.is(SpeciesRegistries.VAMPIRE_BLOOD.get()) && BloodStamp.kindOf(back) == BloodKind.COMMON_VAMPIRE, "an unsealed old Original's Blood is not common vampire blood");
        helper.succeed();
    }

    // ---- R363: the name and nothing else ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void tooltipIsOnlyTheName(GameTestHelper helper) {
        var ctx = net.minecraft.world.item.Item.TooltipContext.of(helper.getLevel());
        for (ItemStack stack : List.of(new ItemStack(SpeciesRegistries.VAMPIRE_BLOOD.get()), sealed(BloodKind.COMMON_VAMPIRE, UUID.randomUUID(), "Bob"), sealed(BloodKind.ORIGINAL, MIKAEL, "Mikael"),
                sealed(BloodKind.ORIGINAL_HYBRID, NpcOriginal.KLAUS.uuid(), "Klaus"), sealed(BloodKind.HERETIC, UUID.randomUUID(), "Eve"), sealed(BloodKind.HYBRID, UUID.randomUUID(), "Hal"),
                sealed(BloodKind.TRIBRID, UUID.randomUUID(), "Tri"), BloodMigration.klaus(1))) {
            var lines = stack.getTooltipLines(ctx, null, TooltipFlag.NORMAL);
            // the name line is an empty component wrapping the translated name
            var name = lines.isEmpty() ? null : lines.get(0).getSiblings().isEmpty() ? lines.get(0) : lines.get(0).getSiblings().get(0);
            helper.assertTrue(lines.size() == 1 && name.getContents() instanceof TranslatableContents t && t.getKey().equals(NAME_KEY), "the tooltip is not just the name: " + lines);
        }
        helper.succeed();
    }

    // ---- R364/R365: one click takeover for the bottles of Vampirism ----

    private static boolean click(ServerPlayer p) {
        var click = new PlayerInteractEvent.RightClickItem(p, InteractionHand.MAIN_HAND);
        NeoForge.EVENT_BUS.post(click);
        return click.isCanceled() && click.getCancellationResult().consumesAction();
    }

    private static ItemStack vampirismVampireBlood(BloodKind kind, UUID id, String name) {
        ItemStack s = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("vampirism:vampire_blood_bottle")));
        BloodStamp.write(s, new BloodSource(id, name, false, kind));
        return s;
    }

    private static BloodlineState turning() {
        return BloodlineState.NONE.toBuilder().turningTicksLeft(9000).build();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void emptyBloodBottleIsNotHumanBlood(GameTestHelper helper) {
        RecordingPlayer p = RecordingPlayer.create(helper);
        try {
            BloodlineAccess.set(p, turning());
            ItemStack empty = BloodTestSupport.emptyBloodBottle();
            p.setItemInHand(InteractionHand.MAIN_HAND, empty);
            helper.assertTrue(!click(p) && p.getMainHandItem() == empty, "an empty blood bottle was taken over");
            helper.assertTrue(BloodlineAccess.get(p).inTurning(), "an empty blood bottle finished the turning: " + BloodlineAccess.get(p));
        } finally {
            BloodlineAccess.set(p, BloodlineState.NONE);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void filledBloodBottleFinishesTheTurning(GameTestHelper helper) {
        RecordingPlayer p = RecordingPlayer.create(helper);
        try {
            BloodlineAccess.set(p, turning());
            p.setItemInHand(InteractionHand.MAIN_HAND, BloodTestSupport.bloodBottle(1));
            helper.assertTrue(click(p), "the filled bottle was not taken over");
            helper.assertTrue(!BloodlineAccess.get(p).inTurning() && VampirismAPI.factionPlayerHandler(p).getCurrentFaction() == VReference.VAMPIRE_FACTION,
                    "the turning did not finish: " + BloodlineAccess.get(p));
            helper.assertTrue(p.getMainHandItem().is(Items.GLASS_BOTTLE), "the bottle was not used up");
        } finally {
            BloodlineAccess.set(p, BloodlineState.NONE);
            VampirismAPI.factionPlayerHandler(p).leaveFaction(false);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void vampireDrinksBloodBottleThroughVampirism(GameTestHelper helper) {
        RecordingPlayer p = RecordingPlayer.create(helper);
        try {
            helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1), "could not make a vampire");
            ItemStack full = BloodTestSupport.bloodBottle(1);
            p.setItemInHand(InteractionHand.MAIN_HAND, full);
            helper.assertTrue(!click(p) && p.getMainHandItem() == full && full.getCount() == 1, "we took over a vampire's drink of human blood");
        } finally {
            VampirismAPI.factionPlayerHandler(p).leaveFaction(false);
        }
        helper.succeed();
    }

    /** Owner 2026-12-10: every bottle can be drunk. The turning's human drinks an Original's blood for nothing: the bottle is used up, no sire is named. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void humanInTheTurningDrinksOriginalBloodForNothing(GameTestHelper helper) {
        RecordingPlayer p = RecordingPlayer.create(helper);
        UUID before = UUID.randomUUID();
        try {
            BloodlineAccess.set(p, turning().toBuilder().pendingSire(before).build());
            ItemStack bottle = vampirismVampireBlood(BloodKind.ORIGINAL, MIKAEL, "Mikael");
            p.setItemInHand(InteractionHand.MAIN_HAND, bottle);
            helper.assertTrue(click(p) && p.getMainHandItem().is(Items.GLASS_BOTTLE), "the click was not taken over, or the bottle was not used up");
            helper.assertTrue(p.receivedOnActionBar(BloodBottles.NO_EFFECT) && p.countInChat(BloodBottles.NO_EFFECT) == 1, "the player was not told it did nothing, in both places: " + p.heard());
            helper.assertTrue(before.equals(BloodlineAccess.get(p).pendingSire()) && !p.hasEffect(SpeciesRegistries.ORIGINAL_BLOOD_EFFECT) && BloodlineAccess.get(p).inTurning(),
                    "the pending sire changed or the turning moved: " + BloodlineAccess.get(p));
        } finally {
            BloodlineAccess.set(p, BloodlineState.NONE);
        }
        helper.succeed();
    }

    /**
     * A click no longer refuses (owner 2026-12-10: every bottle can be drunk), but a force-feed still can: its refusal is {@link BloodBottles#tellRefusal}, asked
     * directly. A repeated refusal shows on the action bar each time, the chat line only once in 40 ticks.
     */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aRepeatedRefusalWritesChatOnceAndTheActionBarEveryTime(GameTestHelper helper) {
        RecordingPlayer p = RecordingPlayer.create(helper);
        BloodlineAccess.set(p, turning());
        BloodBottles.tellRefusal(p);
        BloodBottles.tellRefusal(p);
        BloodBottles.tellRefusal(p);
        helper.assertTrue(p.countOnActionBar(BloodBottles.TURNING_HAS_YOU) == 3, "the action bar was not shown every time: " + p.heard());
        helper.assertTrue(p.countInChat(BloodBottles.TURNING_HAS_YOU) == 1, "the chat was flooded: " + p.heard());
        helper.runAfterDelay(BloodBottles.REFUSAL_CHAT_TICKS + 5, () -> {
            try {
                BloodBottles.tellRefusal(p);
                helper.assertTrue(p.countInChat(BloodBottles.TURNING_HAS_YOU) == 2, "the chat line did not come back after " + BloodBottles.REFUSAL_CHAT_TICKS + " ticks: " + p.heard());
            } finally {
                BloodlineAccess.set(p, BloodlineState.NONE);
            }
            helper.succeed();
        });
    }

    /** Owner 2026-12-10: a hunter drinks every kind of vampire blood for nothing, and is told the same line whatever the kind. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHunterDrinksEveryKindForNothingWithTheSameLine(GameTestHelper helper) {
        RecordingPlayer p = RecordingPlayer.create(helper);
        try {
            helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.HUNTER_FACTION, 1), "could not make a hunter");
            int told = 0;
            for (BloodKind kind : List.of(BloodKind.COMMON_VAMPIRE, BloodKind.ORIGINAL, BloodKind.HYBRID)) {
                ItemStack bottle = vampirismVampireBlood(kind, MIKAEL, "Mikael");
                p.setItemInHand(InteractionHand.MAIN_HAND, bottle);
                helper.assertTrue(click(p) && p.getMainHandItem().is(Items.GLASS_BOTTLE), kind + ": the click was not taken over, or the bottle was kept");
                told++;
                helper.assertTrue(p.countOnActionBar(BloodBottles.NO_EFFECT) == told, kind + ": the hunter heard " + p.heard());
            }
            helper.assertTrue(!p.received(BloodBottles.REFUSED) && !p.received(BloodBottles.MARKED) && !p.received(BloodBottles.TURNING_HAS_YOU), "a drink said more than one line: " + p.heard());
            helper.assertTrue(VampirismAPI.factionPlayerHandler(p).getCurrentFaction() == VReference.HUNTER_FACTION && VampirismAPI.factionPlayerHandler(p).getCurrentLevel() == 1,
                    "the hunter's faction or level changed");
        } finally {
            VampirismAPI.factionPlayerHandler(p).leaveFaction(false);
        }
        helper.succeed();
    }

    // ---- R364/R366: drinking the item ----

    /** Drinks the way a player does (use, then the drink finishing); returns whether the drink started. */
    private static boolean drink(GameTestHelper helper, ServerPlayer p, ItemStack bottle) {
        p.setItemInHand(InteractionHand.MAIN_HAND, bottle);
        boolean started = bottle.use(helper.getLevel(), p, InteractionHand.MAIN_HAND).getResult().consumesAction();
        if (started) {
            p.setItemInHand(InteractionHand.MAIN_HAND, bottle.finishUsingItem(helper.getLevel(), p));
        }
        return started;
    }

    private static void venom(ServerPlayer p) {
        p.addEffect(new MobEffectInstance(SpeciesRegistries.HYBRID_VENOM, Venom.DURATION_TICKS));
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void humanIsMarkedByCommonBlood(GameTestHelper helper) {
        TestPlayers.TalkingDuelist p = (TestPlayers.TalkingDuelist) TestPlayers.createTalkingDuelist(helper);
        try {
            helper.assertTrue(drink(helper, p, sealed(BloodKind.COMMON_VAMPIRE, UUID.randomUUID(), "Bob")), "the drink did not start");
            helper.assertTrue(BloodlineAccess.get(p).vampireBloodUntil() != 0 && !p.hasEffect(SpeciesRegistries.ORIGINAL_BLOOD_EFFECT), "common blood did not just mark: " + BloodlineAccess.get(p));
            helper.assertTrue(p.getMainHandItem().is(Items.GLASS_BOTTLE) && p.received(BloodBottles.MARKED), "no bottle back, or not told they are marked");
        } finally {
            BloodlineAccess.set(p, BloodlineState.NONE);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void humanIsMarkedAndNamedByOriginalBlood(GameTestHelper helper) {
        TestPlayers.TalkingDuelist p = (TestPlayers.TalkingDuelist) TestPlayers.createTalkingDuelist(helper);
        try {
            helper.assertTrue(drink(helper, p, sealed(BloodKind.ORIGINAL, MIKAEL, "Mikael")), "the drink did not start");
            helper.assertTrue(BloodlineAccess.get(p).vampireBloodUntil() != 0 && p.hasEffect(SpeciesRegistries.ORIGINAL_BLOOD_EFFECT) && MIKAEL.equals(p.getData(SpeciesRegistries.BLOOD_SOURCE)),
                    "an Original's blood did not mark and name the pending sire: " + BloodlineAccess.get(p));
            Object[] args = ((TranslatableContents) p.message(BloodDrink.DRUNK_MARKED).getContents()).getArgs();
            helper.assertTrue(args[0] instanceof net.minecraft.network.chat.Component c && c.getContents() instanceof TranslatableContents t && t.getKey().equals("supernaturalbloodlines.line.unknown_original"),
                    "the message names an undiscovered Original: " + args[0]);
        } finally {
            BloodlineAccess.set(p, BloodlineState.NONE);
            p.removeAllEffects();
            p.removeData(SpeciesRegistries.BLOOD_SOURCE);
            p.removeData(SpeciesRegistries.BLOOD_SOURCE_SPECIES);
        }
        helper.succeed();
    }

    /** Owner 2026-12-10: the item is drunk for nothing too (the bottle used up), and names no sire. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void humanInTheTurningDrinksTheItemForNothingToo(GameTestHelper helper) {
        RecordingPlayer p = RecordingPlayer.create(helper);
        UUID before = UUID.randomUUID();
        try {
            BloodlineAccess.set(p, turning().toBuilder().pendingSire(before).build());
            ItemStack bottle = sealed(BloodKind.ORIGINAL, MIKAEL, "Mikael");
            helper.assertTrue(drink(helper, p, bottle) && p.getMainHandItem().is(Items.GLASS_BOTTLE), "the turning's human could not drink Vampire Blood, or the bottle was kept");
            helper.assertTrue(p.receivedOnActionBar(BloodBottles.NO_EFFECT) && before.equals(BloodlineAccess.get(p).pendingSire()) && !p.hasEffect(SpeciesRegistries.ORIGINAL_BLOOD_EFFECT),
                    "told " + p.heard() + ", sire " + BloodlineAccess.get(p).pendingSire());
        } finally {
            BloodlineAccess.set(p, BloodlineState.NONE);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void venomedVampireDrinksHybridBloodAndIsCured(GameTestHelper helper) {
        RecordingPlayer p = RecordingPlayer.create(helper);
        try {
            helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1), "could not make a vampire");
            venom(p);
            helper.assertTrue(drink(helper, p, sealed(BloodKind.HYBRID, UUID.randomUUID(), "x")), "a venomed vampire could not drink a hybrid's blood");
            helper.assertTrue(!p.hasEffect(SpeciesRegistries.HYBRID_VENOM) && p.getMainHandItem().is(Items.GLASS_BOTTLE), "venom stays or no bottle back");
        } finally {
            VampirismAPI.factionPlayerHandler(p).leaveFaction(false);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void venomedVampireDrinksEveryKindTheSameWayAndOnlyAHybridKindCures(GameTestHelper helper) {
        RecordingPlayer common = RecordingPlayer.create(helper);
        RecordingPlayer hybrid = RecordingPlayer.create(helper);
        try {
            for (RecordingPlayer p : List.of(common, hybrid)) {
                helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1), "could not make a vampire");
                venom(p);
            }
            ItemStack commonBottle = sealed(BloodKind.COMMON_VAMPIRE, UUID.randomUUID(), "x");
            ItemStack hybridBottle = sealed(BloodKind.HYBRID, UUID.randomUUID(), "x");
            common.setItemInHand(InteractionHand.MAIN_HAND, commonBottle);
            hybrid.setItemInHand(InteractionHand.MAIN_HAND, hybridBottle);
            var a = commonBottle.use(helper.getLevel(), common, InteractionHand.MAIN_HAND).getResult();
            var b = hybridBottle.use(helper.getLevel(), hybrid, InteractionHand.MAIN_HAND).getResult();
            helper.assertTrue(a == b && a.consumesAction(), "the two bottles did not start the same drink (an early release would tell the kind): " + a + " / " + b);
            common.setItemInHand(InteractionHand.MAIN_HAND, commonBottle.finishUsingItem(helper.getLevel(), common));
            hybrid.setItemInHand(InteractionHand.MAIN_HAND, hybridBottle.finishUsingItem(helper.getLevel(), hybrid));
            helper.assertTrue(common.getMainHandItem().is(Items.GLASS_BOTTLE) && hybrid.getMainHandItem().is(Items.GLASS_BOTTLE), "a bottle was kept");
            helper.assertTrue(common.hasEffect(SpeciesRegistries.HYBRID_VENOM) && common.receivedOnActionBar(BloodBottles.NO_EFFECT) && !common.receivedOnActionBar(BloodBottles.REFUSED),
                    "the common bottle cured, or was refused: " + common.heard());
            helper.assertTrue(!hybrid.hasEffect(SpeciesRegistries.HYBRID_VENOM) && hybrid.receivedOnActionBar(BloodBottles.CURED), "the hybrid bottle did not cure and say so: " + hybrid.heard());
            helper.assertTrue(hybrid.countInChat(BloodBottles.CURED) == 1, "the cure line is not in chat too (the action bar fades in 3 seconds): " + hybrid.heard());
        } finally {
            VampirismAPI.factionPlayerHandler(common).leaveFaction(false);
            VampirismAPI.factionPlayerHandler(hybrid).leaveFaction(false);
            common.removeAllEffects();
            hybrid.removeAllEffects();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void deadLineCuresAndSays(GameTestHelper helper) {
        LineIndex index = LineIndex.get(helper.getLevel().getServer());
        RecordingPlayer vampire = RecordingPlayer.create(helper);
        RecordingPlayer human = RecordingPlayer.create(helper);
        UUID klaus = NpcOriginal.KLAUS.uuid();
        try {
            index.markDead(klaus);
            helper.assertTrue(VampirismAPI.factionPlayerHandler(vampire).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1), "could not make a vampire");
            for (RecordingPlayer p : List.of(vampire, human)) {
                venom(p);
                helper.assertTrue(drink(helper, p, sealed(BloodKind.ORIGINAL_HYBRID, klaus, "Klaus")), "the drink did not start");
                helper.assertTrue(!p.hasEffect(SpeciesRegistries.HYBRID_VENOM) && p.receivedOnActionBar(BloodBottles.DEAD_LINE), "not cured, or not told the blood has gone still: " + p.heard());
                helper.assertTrue(!p.hasEffect(SpeciesRegistries.ORIGINAL_BLOOD_EFFECT) && !p.hasData(SpeciesRegistries.BLOOD_SOURCE), "a dead line named a sire");
                helper.assertTrue(p.countInChat(BloodBottles.DEAD_LINE) == 1 && p.countInChat(BloodBottles.CURED) == 1, "the dead-line and cure lines are not each in chat once: " + p.heard());
            }
            helper.assertTrue(BloodlineAccess.get(human).vampireBloodUntil() == 0, "a dead line marked the human");
        } finally {
            index.unmarkDead(klaus);
            VampirismAPI.factionPlayerHandler(vampire).leaveFaction(false);
        }
        helper.succeed();
    }

    // ---- an old tooltip label is stripped wherever the bottle is found (it is network-synced, R363) ----

    private static ItemStack labelled() {
        ItemStack s = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("vampirism:vampire_blood_bottle")));
        s.set(SpeciesRegistries.BLOOD_LABEL_COMPONENT.get(), "?");
        return s;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anOldLabelIsStrippedWhenAChestOpens(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, Blocks.CHEST);
        ChestBlockEntity chest = (ChestBlockEntity) helper.getBlockEntity(pos);
        chest.setItem(0, labelled());
        NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerContainerEvent.Open(p, net.minecraft.world.inventory.ChestMenu.threeRows(0, p.getInventory(), chest)));
        helper.assertTrue(chest.getItem(0).get(SpeciesRegistries.BLOOD_LABEL_COMPONENT.get()) == null, "the old label is still on the bottle in the chest");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anOldLabelIsStrippedWhenADropJoinsTheLevel(GameTestHelper helper) {
        ItemEntity drop = new ItemEntity(helper.getLevel(), 1.5, 2, 1.5, labelled());
        helper.getLevel().addFreshEntity(drop);
        try {
            helper.assertTrue(drop.getItem().get(SpeciesRegistries.BLOOD_LABEL_COMPONENT.get()) == null, "the old label is still on the dropped bottle");
        } finally {
            drop.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aMenuWithOnlyVirtualSlotsIsLeftAlone(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        var fake = new net.minecraft.world.SimpleContainer(27);
        fake.setItem(0, labelled());
        NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerContainerEvent.Open(p, net.minecraft.world.inventory.ChestMenu.threeRows(0, p.getInventory(), fake)));
        helper.assertTrue(fake.getItem(0).get(SpeciesRegistries.BLOOD_LABEL_COMPONENT.get()) != null, "a menu we do not own was changed");
        helper.succeed();
    }
}

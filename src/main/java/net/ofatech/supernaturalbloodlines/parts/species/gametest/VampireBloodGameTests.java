package net.ofatech.supernaturalbloodlines.parts.species.gametest;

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

    @GameTest(template = "empty", templateNamespace = NS)
    public static void oldHybridBloodLoadsAsVampireBlood(GameTestHelper helper) {
        UUID id = UUID.randomUUID();
        ItemStack back = decoded(helper, sealed(BloodKind.HYBRID, id, "Elena"), OLD_HYBRID);
        helper.assertTrue(sameSeal(back, id, BloodKind.HYBRID), "an old Hybrid's Blood did not load as a sealed Vampire Blood: " + back);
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
        for (ItemStack stack : List.of(new ItemStack(SpeciesRegistries.VAMPIRE_BLOOD.get()), sealed(BloodKind.COMMON_VAMPIRE, UUID.randomUUID(), "Bob"), sealed(BloodKind.ORIGINAL, MIKAEL, "Mikael"))) {
            var lines = stack.getTooltipLines(ctx, null, TooltipFlag.NORMAL);
            // the name line is an empty component wrapping the translated name
            var name = lines.isEmpty() ? null : lines.get(0).getSiblings().isEmpty() ? lines.get(0) : lines.get(0).getSiblings().get(0);
            helper.assertTrue(lines.size() == 1 && name.getContents() instanceof TranslatableContents t && t.getKey().equals(NAME_KEY), "the tooltip is not just the name: " + lines);
        }
        helper.succeed();
    }
}

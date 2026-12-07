package net.ofatech.supernaturalbloodlines.gametest;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.core.Part;
import net.ofatech.supernaturalbloodlines.core.StalePartModifiers;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.server.MinecraftServer;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.parts.artifacts.werewolves.WolfsbaneStrains;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;
import net.ofatech.supernaturalbloodlines.shared.enchanted.DormantCurse;

@GameTestHolder(SupernaturalBloodlines.MODID)
@PrefixGameTestTemplate(false)
public final class BloodlineGameTests {
    private BloodlineGameTests() {
    }

    @GameTest(template = "empty")
    public static void bloodlineSurvivesSaveLoad(GameTestHelper helper) {
        ServerPlayer saved = TestPlayers.create(helper);
        saved.setData(ModAttachments.BLOODLINE, BloodlineState.NONE.toBuilder().species(Species.WITCH).build());

        CompoundTag nbt = new CompoundTag();
        saved.saveWithoutId(nbt);

        ServerPlayer loaded = TestPlayers.create(helper);
        helper.assertTrue(BloodlineAccess.get(loaded).species() == Species.NONE, "fresh player should start as NONE");
        loaded.load(nbt);
        helper.assertTrue(BloodlineAccess.get(loaded).species() == Species.WITCH,
                "species after reload was " + BloodlineAccess.get(loaded).species());
        helper.succeed();
    }

    // what a world saved for a part stays while the part (or its mod) is off, so it is there when the part is back. Core registers the ids
    // anyway: Enchanted holds our curse ids with a stand-in, and the species attachments and components and the wolfsbane coating stay
    // registered. Asserted in every set; the sets with the part off (no Vampirism: species, artifacts) are the ones that prove it.
    @GameTest(template = "empty")
    public static void savedDataOfAnOffPartStays(GameTestHelper helper) {
        if (ModList.get().isLoaded("enchanted")) {
            for (Part part : List.of(Part.ENCHANTED_TENSURA, Part.ENCHANTED_CURSES)) {
                boolean off = !EnabledParts.snapshot().contains(part);
                var ids = part == Part.ENCHANTED_TENSURA ? DormantCurse.IDS
                        : DormantCurse.PLAGUE_IDS;
                helper.assertTrue(DormantCurse.standsIn(ids) == off,
                        part + (off ? ": our curse ids are not held while the part is off" : ": the stand-in replaced our curses with the part on"));
            }
        }
        UUID sire = UUID.randomUUID();
        ServerPlayer saved = TestPlayers.create(helper);
        saved.setData(SpeciesRegistries.SIRE, sire);
        saved.setData(SpeciesRegistries.LAST_CALL, 1234L);
        CompoundTag nbt = new CompoundTag();
        saved.saveWithoutId(nbt);
        ServerPlayer loaded = TestPlayers.create(helper);
        loaded.load(nbt);
        helper.assertTrue(sire.equals(loaded.getData(SpeciesRegistries.SIRE))
                && loaded.getData(SpeciesRegistries.LAST_CALL) == 1234L, "a species attachment was dropped");

        RegistryAccess access = helper.getLevel().registryAccess();
        ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
        bottle.set(SpeciesRegistries.BLOOD_SEAL_COMPONENT.get(), "sealed");
        bottle.set(SpeciesRegistries.BLOOD_LABEL_COMPONENT.get(), "?");
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.set(WolfsbaneStrains.COATING.get(),
                new WolfsbaneStrains.Coating(
                        WolfsbaneStrains.Strain.YELLOW, 5));
        for (ItemStack s : List.of(bottle, sword)) {
            ItemStack back = ItemStack.parse(access, s.save(access)).orElse(ItemStack.EMPTY);
            helper.assertTrue(ItemStack.isSameItemSameComponents(s, back), "a component was dropped: " + s + " -> " + back);
        }
        helper.succeed();
    }

    // a part that is switched off never runs, so core strips the saved modifiers it owns on login
    @GameTest(template = "empty")
    public static void disabledPartsLoseTheirSavedModifiers(GameTestHelper helper) {
        ResourceLocation original = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "original");
        ResourceLocation foreign = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "something_else");
        ResourceLocation augustine = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "augustine");
        ServerPlayer p = TestPlayers.create(helper);
        double health = p.getMaxHealth();
        double attack = p.getAttributeValue(Attributes.ATTACK_DAMAGE);
        p.getAttribute(Attributes.ARMOR_TOUGHNESS).addPermanentModifier(new AttributeModifier(augustine, 1.0, AttributeModifier.Operation.ADD_VALUE));
        p.getAttribute(Attributes.MAX_HEALTH).addPermanentModifier(new AttributeModifier(original, 4.0, AttributeModifier.Operation.ADD_VALUE));
        p.getAttribute(Attributes.ATTACK_DAMAGE).addPermanentModifier(new AttributeModifier(original, 0.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        p.getAttribute(Attributes.ARMOR).addPermanentModifier(new AttributeModifier(foreign, 1.0, AttributeModifier.Operation.ADD_VALUE));
        p.setHealth(p.getMaxHealth());

        StalePartModifiers.strip(p, EnumSet.of(Part.SPECIES));
        helper.assertTrue(p.getAttribute(Attributes.MAX_HEALTH).hasModifier(original), "an enabled part lost its modifier");

        StalePartModifiers.strip(p, EnumSet.noneOf(Part.class));
        helper.assertTrue(!p.getAttribute(Attributes.MAX_HEALTH).hasModifier(original), "the health modifier of a disabled part stayed");
        helper.assertTrue(!p.getAttribute(Attributes.ARMOR_TOUGHNESS).hasModifier(augustine), "the Augustine modifier of a disabled species part stayed");
        helper.assertTrue(!p.getAttribute(Attributes.ATTACK_DAMAGE).hasModifier(original), "the attack modifier of a disabled part stayed");
        helper.assertTrue(p.getMaxHealth() == health && p.getAttributeValue(Attributes.ATTACK_DAMAGE) == attack, "values did not return to the base");
        helper.assertTrue(p.getHealth() <= p.getMaxHealth(), "health is above the maximum: " + p.getHealth());
        helper.assertTrue(p.getAttribute(Attributes.ARMOR).hasModifier(foreign), "a modifier no part owns was removed");
        helper.succeed();
    }

    // 13d H2: the ladder skills' modifiers are named skill/<id> and belong to the supernatural part, on whichever attribute they sit
    @GameTest(template = "empty")
    public static void disabledSupernaturalLosesItsSkillModifiers(GameTestHelper helper) {
        ResourceLocation skill = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "skill/s-vam-3");
        ResourceLocation other = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "skills_notes");
        ServerPlayer p = TestPlayers.create(helper);
        double attack = p.getAttributeValue(Attributes.ATTACK_DAMAGE);
        p.getAttribute(Attributes.MAX_HEALTH).addPermanentModifier(new AttributeModifier(skill, 2.0, AttributeModifier.Operation.ADD_VALUE));
        p.getAttribute(Attributes.ATTACK_DAMAGE).addPermanentModifier(new AttributeModifier(skill, 0.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        p.getAttribute(Attributes.ARMOR).addPermanentModifier(new AttributeModifier(other, 1.0, AttributeModifier.Operation.ADD_VALUE));
        StalePartModifiers.strip(p, EnumSet.of(Part.SUPERNATURAL));
        helper.assertTrue(p.getAttribute(Attributes.MAX_HEALTH).hasModifier(skill), "an enabled supernatural part lost its skill modifier");
        StalePartModifiers.strip(p, EnumSet.of(Part.SPECIES));
        helper.assertTrue(!p.getAttribute(Attributes.MAX_HEALTH).hasModifier(skill), "the health skill modifier of the disabled supernatural part stayed");
        helper.assertTrue(!p.getAttribute(Attributes.ATTACK_DAMAGE).hasModifier(skill) && p.getAttributeValue(Attributes.ATTACK_DAMAGE) == attack, "the attack skill modifier stayed");
        helper.assertTrue(p.getAttribute(Attributes.ARMOR).hasModifier(other), "a modifier outside the skill/ prefix was removed");
        helper.succeed();
    }

    // our pickaxe tag entry names a block that only exists when a part is on; a required entry would
    // make vanilla drop the whole merged tag
    @GameTest(template = "empty")
    public static void pickaxeTagSurvivesPartOnlyEntries(GameTestHelper helper) {
        helper.assertTrue(Blocks.STONE.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE),
                "minecraft:stone is no longer in #minecraft:mineable/pickaxe");
        helper.succeed();
    }

    // part data carries supernaturalbloodlines:part_enabled: with the switch off (or a mod missing) none of it may load,
    // with it on it must (run with -PpartsOff=... and -PnoLinkedMods to see the off side)
    @GameTest(template = "empty")
    public static void partDataFollowsSwitch(GameTestHelper helper) {
        RegistryAccess access = helper.getLevel().registryAccess();
        // explicit ids: each part owns exactly these rites (a prefix or a namespace count would mix the parts up)
        checkPartRites(helper, access, "enchantedTensura", Set.of("purification", "purification_holy_water", "curse_magicule_drain", "curse_skill_seal", "magicule_offering",
                "rite_of_elemental_communion_fire", "rite_of_elemental_communion_water", "rite_of_elemental_communion_wind", "rite_of_elemental_communion_earth",
                "rite_of_elemental_communion_light", "rite_of_elemental_communion_dark", "rite_of_the_hero_egg"));
        checkPartRites(helper, access, "vampirismEnchanted", Set.of("cleansing_blood", "blood_offering", "silver_moon"));
        checkPartRites(helper, access, "enchantedCurses", Set.of("curse_insanity", "curse_susceptibility"));
        checkPartRites(helper, access, "artifacts", Set.of("ward_of_daylight", "ward_of_return", "rite_of_the_cure", "vampire_compass", "hearing_device"));
        // Tensura's registry has no namespace prefix and our files sit in its data namespace
        checkPartData(helper, access, "enchantedTensura", "entity_existence", "tensura", "supernaturalbloodlines_enchanted_");
        checkPartData(helper, access, "vampirismTensura", "entity_existence", "tensura", "supernaturalbloodlines_vampirism_");
        // mountain ash worldgen: the trees must not be referenced (nor exist) with the part off
        checkPartData(helper, access, "artifacts", "worldgen/configured_feature", "supernaturalbloodlines", "mountain_ash");
        checkPartData(helper, access, "artifacts", "worldgen/placed_feature", "supernaturalbloodlines", "mountain_ash");
        checkPartData(helper, access, "artifacts", "biome_modifier", "supernaturalbloodlines", "mountain_ash");
        checkPartData(helper, access, "species", "damage_type", "supernaturalbloodlines", "failed_transition");
        // wolfsbane strains: the part and Werewolves both gate them (the lichen block only exists with both)
        boolean wolfsbane = EnabledParts.isEnabled("artifacts") && ModList.get().isLoaded("werewolves");
        for (String[] entry : new String[][] {{"damage_type", "wolfsbane_poison"}, {"worldgen/configured_feature", "wolf_lichen"},
                {"worldgen/placed_feature", "wolf_lichen"}, {"biome_modifier", "wolf_lichen"}}) {
            long count = access.registries().filter(e -> e.key().location().getPath().equals(entry[0]))
                    .mapToLong(e -> e.value().keySet().stream()
                            .filter(id -> id.getNamespace().equals("supernaturalbloodlines") && id.getPath().startsWith(entry[1])).count()).sum();
            helper.assertTrue(wolfsbane == (count > 0), "wolfsbane data " + entry[1] + " in " + entry[0] + ": expected " + wolfsbane + ", entries " + count);
        }
        helper.succeed();
    }

    // always registered, so it fails when the artifacts part is enabled but its init threw (PartLoader logs and skips it)
    @GameTest(template = "empty")
    public static void artifactsItemsFollowThePart(GameTestHelper helper) {
        boolean on = EnabledParts.isEnabled("artifacts");
        for (String id : new String[] {"sun_ring", "vervain", "white_oak_ash_dagger"}) {
            boolean there = BuiltInRegistries.ITEM.containsKey(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, id));
            helper.assertTrue(on == there, "artifacts enabled=" + on + " but item " + id + " registered=" + there);
        }
        // the mountain ash worldgen JSONs name this block (boot matrix B2)
        boolean log = BuiltInRegistries.BLOCK.containsKey(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "mountain_ash_log"));
        helper.assertTrue(on == log, "artifacts enabled=" + on + " but block mountain_ash_log registered=" + log);
        helper.succeed();
    }

    // the curses part needs only Enchanted: its Sun poppet also needs Vampirism, its Silver poppet Werewolves, and the Susceptibility rite takes a Vampirism item
    @GameTest(template = "empty")
    public static void cursesPartContentFollowsItsMods(GameTestHelper helper) {
        boolean on = EnabledParts.isEnabled("enchantedCurses");
        boolean vampirism = ModList.get().isLoaded("vampirism");
        boolean werewolves = ModList.get().isLoaded("werewolves");
        helper.assertTrue(!on || ModList.get().isLoaded("enchanted"), "the curses part is on without Enchanted");
        helper.assertTrue(BuiltInRegistries.ITEM.containsKey(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "sun_poppet")) == (on && vampirism),
                "sun_poppet does not follow the curses part and Vampirism");
        helper.assertTrue(BuiltInRegistries.ITEM.containsKey(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "silver_poppet")) == (on && werewolves),
                "silver_poppet does not follow the curses part and Werewolves");
        RegistryAccess access = helper.getLevel().registryAccess();
        helper.assertTrue(riteCount(access, "curse_insanity") == (on ? 1 : 0), "curse_insanity does not follow the curses part");
        helper.assertTrue(riteCount(access, "curse_susceptibility") == (on && vampirism ? 1 : 0), "curse_susceptibility does not follow the curses part and Vampirism");
        helper.succeed();
    }

    private static long riteCount(RegistryAccess access, String path) {
        return access.registries().filter(e -> e.key().location().getPath().equals("circle_magic/rite"))
                .mapToLong(e -> e.value().keySet().stream().filter(id -> id.getNamespace().equals(SupernaturalBloodlines.MODID) && id.getPath().equals(path)).count()).sum();
    }

    private static void checkPartRites(GameTestHelper helper, RegistryAccess access, String part, Set<String> ids) {
        long count = access.registries().filter(e -> e.key().location().getPath().equals("circle_magic/rite"))
                .mapToLong(e -> e.value().keySet().stream()
                        .filter(id -> id.getNamespace().equals(SupernaturalBloodlines.MODID) && ids.contains(id.getPath())).count()).sum();
        // rites are Enchanted data: a part that needs only Vampirism (artifacts) has none without Enchanted
        boolean on = EnabledParts.isEnabled(part) && ModList.get().isLoaded("enchanted");
        helper.assertTrue(on == (count > 0), "part " + part + " enabled=" + on + " but " + count + " of its rites are in the registry");
    }

    private static void checkPartData(GameTestHelper helper, RegistryAccess access, String part, String registryPath, String entryNs,
                                      String entryPrefix) {
        long count = access.registries().filter(e -> e.key().location().getPath().equals(registryPath))
                .mapToLong(e -> e.value().keySet().stream()
                        .filter(id -> id.getNamespace().equals(entryNs) && id.getPath().startsWith(entryPrefix)).count()).sum();
        boolean on = EnabledParts.isEnabled(part);
        helper.assertTrue(on == (count > 0), "part " + part + " enabled=" + on + " but " + count + " '" + entryPrefix + "' entries in " + registryPath);
    }
    private static CommandSourceStack asOp(ServerPlayer p) {
        return p.createCommandSourceStack().withPermission(4);
    }

    @GameTest(template = "empty")
    public static void debugSetSurvivesSaveLoad(GameTestHelper helper) throws CommandSyntaxException {
        ServerPlayer player = TestPlayers.create(helper);
        MinecraftServer server = helper.getLevel().getServer();

        server.getCommands().performPrefixedCommand(asOp(player), "supernaturalbloodlines admin debug set @s WITCH");
        helper.assertTrue(BloodlineAccess.get(player).species() == Species.WITCH,
                "species after debug set was " + BloodlineAccess.get(player).species());

        // the same command line in lower case, through the "/" form a player would type
        // performPrefixedCommand logs a throwing command and carries on, so the rest use the dispatcher, which rethrows
        server.getCommands().getDispatcher().execute("supernaturalbloodlines admin debug set @s hunter_of_the_five", asOp(player));
        helper.assertTrue(BloodlineAccess.get(player).species() == Species.HUNTER_OF_THE_FIVE,
                "species after lower-case debug set was " + BloodlineAccess.get(player).species());
        server.getCommands().getDispatcher().execute("supernaturalbloodlines admin debug set @s WITCH", asOp(player));

        CompoundTag nbt = new CompoundTag();
        player.saveWithoutId(nbt);
        ServerPlayer reloaded = TestPlayers.create(helper);
        reloaded.load(nbt);
        helper.assertTrue(BloodlineAccess.get(reloaded).species() == Species.WITCH,
                "species after reload was " + BloodlineAccess.get(reloaded).species());

        helper.assertTrue(server.getCommands().getDispatcher().execute("supernaturalbloodlines admin debug get @s", asOp(reloaded)) == 1,
                "debug get did not succeed");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void debugBadInputGivesErrorNotCrash(GameTestHelper helper) throws CommandSyntaxException {
        ServerPlayer player = TestPlayers.create(helper);
        MinecraftServer server = helper.getLevel().getServer();
        CommandDispatcher<CommandSourceStack> dispatcher = server.getCommands().getDispatcher();
        CommandSourceStack op = asOp(player);

        for (String bad : new String[] {"admin debug set @s NOT_A_SPECIES", "admin debug event @s NOT_AN_EVENT"}) {
            try {
                dispatcher.execute("supernaturalbloodlines " + bad, op);
                helper.fail("expected a command error for: " + bad);
            } catch (CommandSyntaxException expected) {
                // a normal command error, shown to the player
            }
            server.getCommands().performPrefixedCommand(op, "supernaturalbloodlines " + bad);
        }
        helper.assertTrue(BloodlineAccess.get(player).species() == Species.NONE,
                "bad input must not change the state, species was " + BloodlineAccess.get(player).species());

        // permission 2 is required
        try {
            dispatcher.execute("supernaturalbloodlines admin debug set @s WITCH", player.createCommandSourceStack().withPermission(1));
            helper.fail("permission 1 must not run the debug command");
        } catch (CommandSyntaxException expected) {
            // not allowed
        }
        helper.assertTrue(BloodlineAccess.get(player).species() == Species.NONE, "permission 1 changed the state");

        // a real event, through the command
        dispatcher.execute("supernaturalbloodlines admin debug event @s RITE_OF_IMMORTALITY", op);
        helper.assertTrue(BloodlineAccess.get(player).species() == Species.ORIGINAL,
                "species after RITE_OF_IMMORTALITY was " + BloodlineAccess.get(player).species());

        // a refusal (the default context has no hunter faction) returns 0 and leaves the state alone
        helper.assertTrue(dispatcher.execute("supernaturalbloodlines admin debug event @s RITE_OF_THE_FIVE", op) == 0,
                "a refused event should return 0");
        helper.assertTrue(BloodlineAccess.get(player).species() == Species.ORIGINAL,
                "a refused event changed the species to " + BloodlineAccess.get(player).species());
        helper.succeed();
    }
}

package net.ofatech.supernaturalbloodlines.parts.enchantedtensura.gametest;

import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ep.IExistence;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.favouriteless.enchanted.common.enchanted.circle_magic.RiteType;
import net.favouriteless.enchanted.common.enchanted.circle_magic.rites.Rite;
import net.favouriteless.enchanted.common.init.EData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.spirit.ContractMask;
import net.ofatech.supernaturalbloodlines.core.spirit.Spirit;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.EnchantedTensuraConfig;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.spirit.SpiritArena;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.spirit.SpiritCommand;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.spirit.SpiritCommunion;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.spirit.SpiritContractsSync;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.spirit.SpiritEntities;
import net.ofatech.supernaturalbloodlines.shared.spirit.SpiritSaved;

/**
 * The Rite of Elemental Communion and the Hero Egg rite (R370-R377): the refusals, the call, the arena, the contract, the cooldown and the forge. The
 * conditions of each spirit are pinned by the pure rules' own tests; here they are read from a real world.
 */
@PrefixGameTestTemplate(false)
public final class SpiritCommunionGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final String KEY = SpiritCommunion.KEY;
    private static final List<String> OFF_KEYS = List.copyOf(EnchantedTensuraConfig.CONDITION_KEYS.values());

    private SpiritCommunionGameTests() {
    }

    // ---- helpers ----

    /** No EP gate and no environment condition, so a test can call any spirit anywhere; call the returned runnable to put the settings back. */
    private static Runnable calm() {
        EnchantedTensuraConfig.override("spirit_communion_ep_cost", 0);
        OFF_KEYS.forEach(k -> EnchantedTensuraConfig.override(k, false));
        return () -> {
            EnchantedTensuraConfig.override("spirit_communion_ep_cost", null);
            OFF_KEYS.forEach(k -> EnchantedTensuraConfig.override(k, null));
        };
    }

    private static RiteType type(GameTestHelper helper, String path) {
        return helper.getLevel().registryAccess().registryOrThrow(EData.RITE_TYPES_REGISTRY).get(ResourceLocation.fromNamespaceAndPath(NS, path));
    }

    private static BlockPos centre(GameTestHelper helper) {
        return helper.absolutePos(new BlockPos(1, 1, 1));
    }

    private static Rite start(GameTestHelper helper, String path, ServerPlayer caster) {
        Rite rite = type(helper, path).create(helper.getLevel(), centre(helper), caster.getUUID(), List.of());
        rite.start();
        return rite;
    }

    /** A witch in the level (the rite finds its caster there), standing at the circle. */
    private static RecordingPlayer witch(GameTestHelper helper) {
        RecordingPlayer p = RecordingPlayer.create(helper);
        p.setPos(Vec3.atBottomCenterOf(centre(helper)).add(2, 1, 0));
        helper.getLevel().addNewPlayer(p);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(Species.WITCH).build());
        return p;
    }

    private static void leave(GameTestHelper helper, ServerPlayer p) {
        helper.getLevel().removePlayerImmediately(p, Entity.RemovalReason.DISCARDED);
    }

    private static List<Mob> spirits(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(Mob.class, new AABB(centre(helper)).inflate(40), m -> SpiritCommunion.read(m).isPresent());
    }

    private static void clear(GameTestHelper helper) {
        spirits(helper).forEach(Entity::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(centre(helper)).inflate(40), i -> SpiritSaved.spiritOf(i.getItem()).isPresent())
                .forEach(Entity::discard);
    }

    private static String keyOf(Component c) {
        return c.getContents() instanceof TranslatableContents t ? t.getKey() : c.getString();
    }

    private static void quiet(Mob m) {
        m.setNoAi(true);
    }

    private static Optional<String> refusalKey(GameTestHelper helper, ServerPlayer p, BlockPos at, Spirit s) {
        return SpiritCommunion.refusal(p, helper.getLevel(), at, s).map(SpiritCommunionGameTests::keyOf);
    }

    // ---- data ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void ritesLoad(GameTestHelper helper) {
        for (Spirit s : Spirit.values()) {
            RiteType t = type(helper, "rite_of_elemental_communion_" + s.id());
            helper.assertTrue(t != null, "no rite for " + s);
            helper.assertTrue(t.getPower() == 0, s + " asks altar power " + t.getPower());
            helper.assertTrue(t.getItems().stream().anyMatch(i -> i.is(BuiltInRegistries.ITEM.get(ResourceLocation.parse("tensura:high_quality_magic_crystal")))),
                    s + " does not ask for the High Quality Magic Crystal");
        }
        RiteType egg = type(helper, "rite_of_the_hero_egg");
        helper.assertTrue(egg != null && egg.getPower() == 3000, "the Hero Egg rite is missing or asks the wrong power");
        for (Spirit s : Spirit.values()) {
            helper.assertTrue(egg.getItems().stream().anyMatch(i -> SpiritSaved.spiritOf(i).orElse(null) == s), "the Hero Egg rite does not ask for the contract of " + s);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theSpiritsAndTheirEpExistInTheWorld(GameTestHelper helper) {
        for (Spirit s : Spirit.values()) {
            helper.assertTrue(SpiritCommunion.typeOf(s).isPresent(), "no entity type for " + s);
        }
        helper.assertTrue(SpiritEntities.LIGHT_SPIRIT.get().create(helper.getLevel()) != null, "a Light Spirit cannot be made");
        helper.assertTrue(SpiritEntities.DARKNESS_SPIRIT.get().create(helper.getLevel()) != null, "a Darkness Spirit cannot be made");
        for (String id : List.of("supernaturalbloodlines:light_spirit", "supernaturalbloodlines:darkness_spirit")) {
            var data = helper.getLevel().registryAccess().registryOrThrow(io.github.manasmods.tensura.registry.data.TensuraCustomData.ENTITY_EXISTENCE).stream()
                    .filter(d -> d.entity().toString().equals(id)).findFirst().orElse(null);
            helper.assertTrue(data != null && data.minMagicule() == 120000 && data.maxMagicule() == 150000, "no existence data for " + id);
        }
        helper.succeed();
    }

    // ---- the checks of a call ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aClosedRiteRefusesBeforeAnythingElse(GameTestHelper helper) {
        RecordingPlayer caster = witch(helper);
        EnchantedTensuraConfig.override("spirit_communion_enabled", false);
        try {
            helper.assertTrue(refusalKey(helper, caster, centre(helper), Spirit.FIRE).equals(Optional.of(KEY + "closed")), "an off rite did not say so");
            start(helper, "rite_of_elemental_communion_fire", caster);
            helper.assertTrue(spirits(helper).isEmpty(), "a closed rite called a spirit");
            helper.assertTrue(caster.refusedOnBothChannels(KEY + "closed"), "the caster was not told once on each channel: " + caster.heard());
        } finally {
            EnchantedTensuraConfig.override("spirit_communion_enabled", null);
            leave(helper, caster);
            clear(helper);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aCasterWithTooLittleEpIsRefused(GameTestHelper helper) {
        RecordingPlayer caster = witch(helper);
        EnchantedTensuraConfig.override("spirit_communion_ep_cost", 2_000_000_000);
        OFF_KEYS.forEach(k -> EnchantedTensuraConfig.override(k, false));
        try {
            start(helper, "rite_of_elemental_communion_earth", caster);
            helper.assertTrue(spirits(helper).isEmpty(), "a caster below the EP gate called a spirit");
            helper.assertTrue(caster.refusedOnBothChannels(KEY + "no_ep"), "no EP refusal on both channels: " + caster.heard());
            helper.assertTrue(caster.getData(SpiritSaved.READY).isEmpty(), "a refused call started a cooldown");
        } finally {
            EnchantedTensuraConfig.override("spirit_communion_ep_cost", null);
            OFF_KEYS.forEach(k -> EnchantedTensuraConfig.override(k, null));
            leave(helper, caster);
            clear(helper);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void onlyAWitchTypeMayCallWhileTheSpeciesPartIsOn(GameTestHelper helper) {
        Runnable back = calm();
        RecordingPlayer caster = witch(helper);
        try {
            BloodlineAccess.set(caster, BloodlineState.NONE.toBuilder().species(Species.NONE).build());
            Optional<String> human = refusalKey(helper, caster, centre(helper), Spirit.EARTH);
            if (EnabledParts.isEnabled("species")) {
                helper.assertTrue(human.equals(Optional.of(KEY + "not_witch")), "a human was let call a spirit with the species part on: " + human);
            } else {
                helper.assertTrue(human.isEmpty(), "a caster was asked for a species when the species part is off: " + human);
            }
            BloodlineAccess.set(caster, BloodlineState.NONE.toBuilder().species(Species.SIPHONER).build());
            helper.assertTrue(refusalKey(helper, caster, centre(helper), Spirit.EARTH).isEmpty(), "a siphoner was refused");
        } finally {
            back.run();
            leave(helper, caster);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void eachConditionIsReadFromTheWorld(GameTestHelper helper) {
        RecordingPlayer caster = witch(helper);
        EnchantedTensuraConfig.override("spirit_communion_ep_cost", 0);
        ServerLevel level = helper.getLevel();
        long time = level.getDayTime();
        try {
            BlockPos low = centre(helper);
            BlockPos high = new BlockPos(low.getX(), 150, low.getZ());
            // height and depth
            helper.assertTrue(refusalKey(helper, caster, high, Spirit.EARTH).equals(Optional.of(KEY + "refuse.earth")), "War Gnome was let come from the sky");
            helper.assertTrue(refusalKey(helper, caster, low, Spirit.EARTH).isEmpty(), "War Gnome was refused underground (y " + low.getY() + ")");
            helper.assertTrue(refusalKey(helper, caster, low, Spirit.WIND).equals(Optional.of(KEY + "refuse.wind")), "Sylphide was let come from the ground");
            helper.assertTrue(refusalKey(helper, caster, high, Spirit.WIND).isEmpty(), "Sylphide was refused above Y 100");
            // time of day
            level.setDayTime(1000);
            helper.assertTrue(refusalKey(helper, caster, low, Spirit.FIRE).isEmpty() || level.isRaining() || level.isThundering(), "Ifrit was refused by day");
            level.setDayTime(18000);
            helper.assertTrue(refusalKey(helper, caster, low, Spirit.FIRE).equals(Optional.of(KEY + "refuse.fire.day")), "Ifrit was let come by night");
            helper.assertTrue(refusalKey(helper, caster, low, Spirit.LIGHT).equals(Optional.of(KEY + "refuse.light.noon")), "the Light Spirit was let come at midnight");
            level.setDayTime(6000);
            helper.assertTrue(refusalKey(helper, caster, low, Spirit.DARK).equals(Optional.of(KEY + "refuse.dark.midnight")), "the Darkness Spirit was let come at noon");
            level.setDayTime(4 * 24000L + 18000);
            helper.assertTrue(refusalKey(helper, caster, low, Spirit.DARK).isEmpty(), "the Darkness Spirit was refused at midnight on a new moon (phase " + level.getMoonPhase() + ")");
            level.setDayTime(18000);
            helper.assertTrue(refusalKey(helper, caster, low, Spirit.DARK).equals(Optional.of(KEY + "refuse.dark.moon")), "the Darkness Spirit was let come on a full moon");
        } finally {
            level.setDayTime(time);
            EnchantedTensuraConfig.override("spirit_communion_ep_cost", null);
            leave(helper, caster);
        }
        helper.succeed();
    }

    // ---- the call ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void everySpiritStandsInTheCircleWithItsArena(GameTestHelper helper) {
        Runnable back = calm();
        RecordingPlayer caster = witch(helper);
        ServerLevel level = helper.getLevel();
        try {
            Map<Spirit, String> expected = new EnumMap<>(Spirit.class);
            expected.put(Spirit.FIRE, "tensura:ifrit");
            expected.put(Spirit.WATER, "tensura:undine");
            expected.put(Spirit.WIND, "tensura:sylphide");
            expected.put(Spirit.EARTH, "tensura:war_gnome");
            expected.put(Spirit.LIGHT, NS + ":light_spirit");
            expected.put(Spirit.DARK, NS + ":darkness_spirit");
            for (Spirit s : Spirit.values()) {
                caster.setData(SpiritSaved.READY, new HashMap<>());
                Optional<Component> refused = SpiritCommunion.summon(level, centre(helper), caster, s);
                helper.assertTrue(refused.isEmpty(), s + " was refused: " + refused.map(SpiritCommunionGameTests::keyOf).orElse(""));
                List<Mob> found = spirits(helper);
                helper.assertTrue(found.size() == 1, s + ": expected one spirit, found " + found.size());
                Mob m = found.get(0);
                quiet(m);
                helper.assertTrue(BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).toString().equals(expected.get(s)), s + " is a " + BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()));
                SpiritCommunion.Summon w = SpiritCommunion.read(m).orElseThrow();
                helper.assertTrue(w.summoner().equals(caster.getUUID()) && w.spirit() == s && w.centre().equals(centre(helper)), s + " carries the wrong arena: " + w);
                helper.assertTrue(w.deadline() == level.getGameTime() + EnchantedTensuraConfig.timeLimitTicks(), s + " has the wrong deadline " + w.deadline());
                helper.assertTrue(m.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH) > 0, s + " has no health");
                helper.assertTrue(caster.getData(SpiritSaved.READY).getOrDefault(s.id(), 0L) > level.getGameTime(), s + " started no cooldown");
                helper.assertTrue(caster.heard().contains(KEY + "summoned"), "the caster was not told of the summons: " + caster.heard());
                m.discard();
            }
        } finally {
            back.run();
            leave(helper, caster);
            clear(helper);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theRiteCallsTheSpiritAndTheSameOneCannotBeCalledAgainYet(GameTestHelper helper) {
        Runnable back = calm();
        RecordingPlayer caster = witch(helper);
        try {
            start(helper, "rite_of_elemental_communion_earth", caster);
            List<Mob> first = spirits(helper);
            helper.assertTrue(first.size() == 1, "the rite called " + first.size() + " spirits: " + caster.heard());
            quiet(first.get(0));
            start(helper, "rite_of_elemental_communion_earth", caster);
            helper.assertTrue(spirits(helper).size() == 1, "a second call within the cooldown called another spirit");
            helper.assertTrue(caster.refusedOnBothChannels(KEY + "cooldown"), "the cooldown was not told on both channels: " + caster.heard());
            // another spirit has its own clock
            helper.assertTrue(refusalKey(helper, caster, centre(helper), Spirit.FIRE).isEmpty(), "Ifrit was refused by the War Gnome's cooldown");
        } finally {
            back.run();
            leave(helper, caster);
            clear(helper);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theResetCommandClearsOneCooldownOrAll(GameTestHelper helper) {
        RecordingPlayer caster = witch(helper);
        long far = helper.getLevel().getGameTime() + 100000;
        caster.setData(SpiritSaved.READY, new HashMap<>(Map.of("fire", far, "water", far)));
        var source = helper.getLevel().getServer().createCommandSourceStack();
        helper.assertTrue(SpiritCommand.reset(source, caster, "fire") == 1, "reset of one spirit failed");
        helper.assertTrue(!caster.getData(SpiritSaved.READY).containsKey("fire") && caster.getData(SpiritSaved.READY).containsKey("water"), "reset of fire changed " + caster.getData(SpiritSaved.READY));
        helper.assertTrue(SpiritCommand.reset(source, caster, "space") == 0, "an unknown spirit was reset");
        helper.assertTrue(SpiritCommand.reset(source, caster, null) == 1 && caster.getData(SpiritSaved.READY).isEmpty(), "reset of all left " + caster.getData(SpiritSaved.READY));
        leave(helper, caster);
        helper.succeed();
    }

    // ---- the fight ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aSpiritThatStraysIsPutBackInsideTheArena(GameTestHelper helper) {
        Runnable back = calm();
        RecordingPlayer caster = witch(helper);
        EnchantedTensuraConfig.override("spirit_communion_arena_radius", 4);
        try {
            helper.assertTrue(SpiritCommunion.summon(helper.getLevel(), centre(helper), caster, Spirit.LIGHT).isEmpty(), "Light was refused");
            Mob m = spirits(helper).get(0);
            quiet(m);
            double radius = EnchantedTensuraConfig.arenaRadius();
            double cx = centre(helper).getX() + 0.5;
            double cz = centre(helper).getZ() + 0.5;
            // The engine ends the tracking of an entity that moves into a chunk that does not tick entities, and the arena drops it from its list until
            // it ticks again; the chunks beside a test structure are not always entity-ticking. So the stray stays in the circle's own chunk: it goes the
            // way with the most room (at least 7.5 blocks), past the small radius this test sets.
            double west = cx - Math.floor(cx / 16) * 16;
            double north = cz - Math.floor(cz / 16) * 16;
            double[] room = {16 - west, west, 16 - north, north};
            int way = 0;
            for (int i = 1; i < 4; i++) {
                way = room[i] > room[way] ? i : way;
            }
            double stray = room[way] - 0.5;
            helper.assertTrue(stray > radius + 2, "setup: " + stray + " blocks of room");
            double sx = way == 0 ? stray : way == 1 ? -stray : 0;
            double sz = way == 2 ? stray : way == 3 ? -stray : 0;
            m.teleportTo(cx + sx, m.getY(), cz + sz);
            SpiritArena.step();
            double dx = m.getX() - cx;
            double dz = m.getZ() - cz;
            helper.assertTrue(Math.sqrt(dx * dx + dz * dz) <= radius + 1e-6, "the spirit is " + Math.sqrt(dx * dx + dz * dz) + " blocks from the centre, beyond " + radius
                    + " (removed " + m.isRemoved() + ", alive " + m.isAlive() + ", tracked " + SpiritArena.tracked() + ")");
            m.teleportTo(cx + sx / stray * 2, m.getY(), cz + sz / stray * 2);
            double inside = m.getX();
            SpiritArena.step();
            helper.assertTrue(Math.abs(m.getX() - inside) < 1e-6, "a spirit inside the arena was moved");
        } finally {
            EnchantedTensuraConfig.override("spirit_communion_arena_radius", null);
            back.run();
            leave(helper, caster);
            clear(helper);
        }
        helper.succeed();
    }
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aSpiritNotBeatenInTimeFadesWithNoContractAndTheCooldownStays(GameTestHelper helper) {
        Runnable back = calm();
        RecordingPlayer caster = witch(helper);
        ServerLevel level = helper.getLevel();
        try {
            helper.assertTrue(SpiritCommunion.summon(level, centre(helper), caster, Spirit.DARK).isEmpty(), "Darkness was refused");
            Mob m = spirits(helper).get(0);
            quiet(m);
            var tag = m.getPersistentData().getCompound(SpiritCommunion.TAG);
            tag.putLong("deadline", level.getGameTime() - 1);
            SpiritArena.step();
            helper.assertTrue(m.isRemoved(), "the spirit did not fade at its deadline");
            helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(centre(helper)).inflate(40), i -> SpiritSaved.spiritOf(i.getItem()).isPresent()).isEmpty(),
                    "a faded spirit left a contract");
            helper.assertTrue(caster.heard().contains(KEY + "faded"), "the caster was not told it faded: " + caster.heard());
            helper.assertTrue(caster.getData(SpiritSaved.READY).getOrDefault("dark", 0L) > level.getGameTime(), "the cooldown ended with the fade");
        } finally {
            back.run();
            leave(helper, caster);
            clear(helper);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aBeatenSpiritLeavesItsContractForTheOneWhoCalledItOnly(GameTestHelper helper) {
        Runnable back = calm();
        RecordingPlayer caster = witch(helper);
        RecordingPlayer other = witch(helper);
        ServerLevel level = helper.getLevel();
        try {
            helper.assertTrue(SpiritCommunion.summon(level, centre(helper), caster, Spirit.LIGHT).isEmpty(), "Light was refused");
            Mob m = spirits(helper).get(0);
            quiet(m);
            m.kill();
            List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(centre(helper)).inflate(40), i -> SpiritSaved.spiritOf(i.getItem()).isPresent());
            helper.assertTrue(drops.size() == 1, "expected one contract, found " + drops.size() + ", the spirit is " + (m.isRemoved() ? "removed" : m.isAlive() ? "alive" : "dying"));
            helper.assertTrue(SpiritSaved.spiritOf(drops.get(0).getItem()).orElse(null) == Spirit.LIGHT, "the contract is for another spirit");
            ItemEntity drop = drops.get(0);
            drop.setNoPickUpDelay();
            drop.playerTouch(other);
            helper.assertTrue(!drop.isRemoved() && SpiritContractsSync.maskOf(other) == 0, "someone else took the contract");
            drop.playerTouch(caster);
            helper.assertTrue(drop.isRemoved() && ContractMask.has(SpiritContractsSync.maskOf(caster), Spirit.LIGHT), "the one who called it could not take the contract");
            helper.assertTrue(caster.heard().contains(KEY + "won"), "the caster was not told the contract is theirs: " + caster.heard());
        } finally {
            back.run();
            leave(helper, caster);
            leave(helper, other);
            clear(helper);
        }
        helper.succeed();
    }

    // ---- the contracts and the forge ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theHubMaskCountsThePackAndTheEnderChest(GameTestHelper helper) {
        ServerPlayer p = witch(helper);
        try {
            helper.assertTrue(SpiritContractsSync.maskOf(p) == 0, "a new player holds contracts");
            p.getInventory().add(new ItemStack(SpiritSaved.contract(Spirit.FIRE).get()));
            p.getEnderChestInventory().addItem(new ItemStack(SpiritSaved.contract(Spirit.DARK).get()));
            helper.assertTrue(SpiritContractsSync.maskOf(p) == ContractMask.of(java.util.Set.of(Spirit.FIRE, Spirit.DARK)), "the mask is " + SpiritContractsSync.maskOf(p));
            for (Spirit s : Spirit.values()) {
                p.getInventory().add(new ItemStack(SpiritSaved.contract(s).get()));
            }
            helper.assertTrue(ContractMask.complete(SpiritContractsSync.maskOf(p)), "six contracts are not a full mask");
        } finally {
            leave(helper, p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void sixContractsForgeTheHeroEggOnce(GameTestHelper helper) {
        RecordingPlayer caster = witch(helper);
        IExistence existence = TensuraStorages.getExistenceFrom(caster);
        boolean wasEgg = existence.isHeroEgg();
        boolean wasHero = existence.isTrueHero();
        try {
            existence.setHeroEgg(false);
            existence.setTrueHero(false);
            start(helper, "rite_of_the_hero_egg", caster);
            helper.assertTrue(existence.isHeroEgg(), "the forge did not make a Hero Egg: " + caster.heard());
            helper.assertTrue(caster.countOnActionBar(KEY + "forge.done") == 1 && caster.countInChat(KEY + "forge.done") == 0, "the caster was not told on the action bar only: " + caster.heard());
            existence.setHeroEgg(false);
            existence.setTrueHero(true);
            start(helper, "rite_of_the_hero_egg", caster);
            helper.assertTrue(!existence.isHeroEgg(), "a True Hero was made an egg");
            helper.assertTrue(caster.refusedOnBothChannels(KEY + "forge.already"), "the refusal was not told on both channels: " + caster.heard());
        } finally {
            existence.setHeroEgg(wasEgg);
            existence.setTrueHero(wasHero);
            leave(helper, caster);
        }
        helper.succeed();
    }
}

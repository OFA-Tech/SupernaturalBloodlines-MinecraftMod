package net.ofatech.supernaturalbloodlines.compat.smouldered;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import dev.vitral.smouldered.core.Burn;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;

/**
 * Our side of the Smouldered compat: which hits of the sun count, and what the body copy is given. Smouldered is client side only and its {@code Tracker} cannot
 * load on the GameTest server (it draws particles), so these run against {@link Burns} on a plain map of Smouldered's own {@code Burn} (which loads): Vampirism's
 * own sun damage lands on a fake player, {@link SunChar} reads the damage source the way the client does, and what reaches {@code Burns} is counted. What
 * Smouldered then draws is not tested here. The tests need Vampirism and Smouldered; {@link net.ofatech.supernaturalbloodlines.compat.CompatGameTests}
 * registers them only then.
 */
@PrefixGameTestTemplate(false)
public final class SmoulderedGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final String VAMPIRISM_PLAYER = "de.teamlapen.vampirism.entity.player.vampire.VampirePlayer";

    private SmoulderedGameTests() {
    }

    /** Smouldered's {@code Tracker} on a map: a hit makes the {@code Burn} and adds its fire hit, as {@code Tracker.hurt} does for a fire source. */
    private static final class MapBurns implements Burns {
        final Map<Integer, Burn> map = new HashMap<>();
        final Map<Integer, Integer> hits = new HashMap<>();
        boolean refuseFireImmune = true;

        @Override
        public Burn get(int entityId) {
            return map.get(entityId);
        }

        @Override
        public void hit(LivingEntity entity) {
            if (refuseFireImmune && entity.fireImmune()) {
                return;
            }
            Burn burn = map.computeIfAbsent(entity.getId(), id -> new Burn());
            burn.who = entity;
            burn.fireHit();
            hits.merge(entity.getId(), 1, Integer::sum);
        }

        @Override
        public long now() {
            return 1000;
        }

        double charge(LivingEntity e) {
            Burn burn = map.get(e.getId());
            return burn == null ? 0 : burn.charge;
        }
    }

    private static ServerPlayer vampire(GameTestHelper helper) {
        helper.assertTrue(ModList.get().isLoaded("vampirism"), "the test needs Vampirism");
        ServerPlayer p = TestPlayers.createDuelist(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.VAMPIRE_FACTION, VReference.VAMPIRE_FACTION.getHighestReachableLevel()),
                "could not make a vampire");
        return p;
    }

    /** Midday (or the day time given), clear sky, the player in the open: Vampirism itself says they are in the sun. Returns what puts the day time and the weather back. */
    private static Runnable sunlit(GameTestHelper helper, ServerPlayer p, long dayTime) {
        ServerLevel level = helper.getLevel();
        ServerLevelData data = (ServerLevelData) level.getLevelData();
        long time = level.getDayTime();
        int clear = data.getClearWeatherTime();
        int rain = data.getRainTime();
        boolean raining = data.isRaining();
        boolean thundering = data.isThundering();
        level.setDayTime(dayTime);
        level.setWeatherParameters(6000, 0, false, false);
        p.setPos(helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)));
        p.clearFire();
        p.removeAllEffects();
        return () -> {
            level.setDayTime(time);
            level.setWeatherParameters(clear, rain, raining, thundering);
        };
    }

    /** Vampirism's own update, run until it would hurt (100 ticks in the sun, then the tick it hurts on). Returns the health lost. */
    private static float vampirismSunCycle(ServerPlayer p) {
        try {
            Class<?> type = Class.forName(VAMPIRISM_PLAYER);
            Object vp = type.getMethod("get", Player.class).invoke(null, p);
            Method update = type.getMethod("onUpdate");
            float before = p.getHealth();
            for (int i = 0; i < 100; i++) {
                p.tickCount = 0;
                update.invoke(vp);
            }
            p.tickCount = 5;
            update.invoke(vp);
            return before - p.getHealth();
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static ItemStack boundSunRing(UUID owner) {
        ItemStack ring = new ItemStack(ArtifactItems.SUN_RING.get());
        ring.set(ArtifactItems.BOUND_TO.get(), owner);
        return ring;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aSunHitFromVampirismCharsTheVampire(GameTestHelper helper) {
        ServerPlayer p = vampire(helper);
        Runnable back = sunlit(helper, p, 6000);
        try {
            MapBurns burns = new MapBurns();
            SunHits seen = new SunHits();
            helper.assertTrue(vampirismSunCycle(p) > 0, "setup: Vampirism's own sun damage did not land");
            helper.assertTrue(SunChar.apply(p, seen, burns) == SunHits.FIRE_HITS_PER_SUN_HIT, "the sun hit was not counted");
            helper.assertTrue(burns.charge(p) > 0, "the vampire has no char after a sun hit");
            helper.assertTrue(!p.isOnFire(), "the char put the vampire on fire");
            double once = burns.charge(p);
            helper.assertTrue(SunChar.apply(p, seen, burns) == 0 && burns.charge(p) == once, "one hit was counted twice");
            p.invulnerableTime = 0;
            DamageSource sun = new DamageSource(helper.getLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(
                    ResourceKey.create(Registries.DAMAGE_TYPE, SunHits.SUN_DAMAGE)));
            helper.assertTrue(p.hurt(sun, 1), "setup: the second sun hit did not land");
            helper.assertTrue(SunChar.apply(p, seen, burns) == SunHits.FIRE_HITS_PER_SUN_HIT && burns.charge(p) > once, "a second hit did not add char (the char does not grow in the sun)");
        } finally {
            back.run();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aSunRingWearerGetsNoChar(GameTestHelper helper) {
        if (!BuiltInRegistries.ITEM.containsKey(ResourceLocation.fromNamespaceAndPath(NS, "sun_ring"))) {
            helper.succeed();
            return;
        }
        ServerPlayer p = vampire(helper);
        Runnable back = sunlit(helper, p, 6000);
        try {
            helper.assertTrue(VampirismAPI.vampirePlayer(p).isGettingSundamage(p.level(), true), "setup: not in the sun");
            p.getInventory().items.set(5, boundSunRing(p.getUUID()));
            MapBurns burns = new MapBurns();
            helper.assertTrue(vampirismSunCycle(p) == 0, "setup: a Sun Ring wearer was hurt by the sun");
            helper.assertTrue(SunChar.apply(p, new SunHits(), burns) == 0 && burns.get(p.getId()) == null, "a Sun Ring wearer has char");
        } finally {
            back.run();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aVampireInTheShadeGetsNoChar(GameTestHelper helper) {
        ServerPlayer p = vampire(helper);
        Runnable back = sunlit(helper, p, 18000);
        try {
            MapBurns burns = new MapBurns();
            helper.assertTrue(vampirismSunCycle(p) == 0, "setup: the sun hurt at midnight");
            helper.assertTrue(SunChar.apply(p, new SunHits(), burns) == 0 && burns.get(p.getId()) == null, "a vampire at night has char");
        } finally {
            back.run();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHurtThatIsNotTheSunGetsNoChar(GameTestHelper helper) {
        ServerPlayer p = vampire(helper);
        Runnable back = sunlit(helper, p, 18000);
        try {
            MapBurns burns = new MapBurns();
            helper.assertTrue(p.hurt(helper.getLevel().damageSources().generic(), 1), "setup: the plain hit did not land");
            helper.assertTrue(SunChar.apply(p, new SunHits(), burns) == 0 && burns.get(p.getId()) == null, "a plain hit chars");
        } finally {
            back.run();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theBodyCopyShowsThePlayersChar(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createDuelist(helper);
        MapBurns burns = new MapBurns();
        LivingEntity copy = EntityType.ZOMBIE.create(helper.getLevel());
        BodyChar.mirror(p, copy, burns);
        helper.assertTrue(burns.get(copy.getId()) == null, "a copy of a player with no char was given a Burn");
        for (int i = 0; i < 6; i++) {
            burns.hit(p);
        }
        helper.assertTrue(burns.charge(p) > 0.2, "setup: the player has no char");
        BodyChar.mirror(p, copy, burns);
        Burn on = burns.get(copy.getId());
        helper.assertTrue(on != null && on.charge == burns.charge(p) && on.heat == burns.get(p.getId()).heat && on.hold == burns.get(p.getId()).hold,
                "the copy did not get the player's char");
        helper.assertTrue(on.seen == burns.now(), "the copy's Burn is not kept fresh, so Smouldered's sweep drops it");
        burns.get(p.getId()).charge = 0;
        burns.get(p.getId()).heat = 0;
        BodyChar.mirror(p, copy, burns);
        helper.assertTrue(burns.charge(copy) == 0 && on.heat == 0, "the copy kept a char the player no longer has");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aCopySmoulderedRefusesStaysPlain(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createDuelist(helper);
        MapBurns burns = new MapBurns();
        for (int i = 0; i < 6; i++) {
            burns.hit(p);
        }
        LivingEntity blaze = EntityType.BLAZE.create(helper.getLevel());
        helper.assertTrue(blaze.fireImmune(), "setup: a blaze burns");
        BodyChar.mirror(p, blaze, burns);
        helper.assertTrue(burns.get(blaze.getId()) == null, "a fire immune copy was charred");
        helper.succeed();
    }
}

package net.ofatech.supernaturalbloodlines.compat.sun;

import de.teamlapen.vampirism.api.VampirismAPI;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.dimension.DimensionType;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.sun.SunWorld;

/**
 * R702: Vampirism's own sun damage reads our {@code no_sun_damage} dimension types. A level of each listed type that is installed is asked the real question
 * ({@code ISundamageRegistry.hasSunDamage}); with only Vampirism loaded the list resolves to nothing and only the control (the overworld, unchanged) runs.
 */
@PrefixGameTestTemplate(false)
public final class SunDimensionGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private SunDimensionGameTests() {
    }

    /** A level that reports the given dimension type and the biome of the test spot: all {@code hasSunDamage} reads. */
    private static LevelAccessor levelOf(GameTestHelper helper, DimensionType type) {
        return (LevelAccessor) Proxy.newProxyInstance(LevelAccessor.class.getClassLoader(), new Class<?>[] {LevelAccessor.class}, (proxy, method, args) -> switch (method.getName()) {
            case "dimensionType" -> type;
            case "getBiome" -> helper.getLevel().getBiome((BlockPos) args[0]);
            case "hashCode" -> System.identityHashCode(proxy);
            case "equals" -> proxy == args[0];
            case "toString" -> "level of " + type;
            default -> throw new UnsupportedOperationException(method.getName());
        });
    }

    private static List<Holder<DimensionType>> listed(GameTestHelper helper) {
        Registry<DimensionType> types = helper.getLevel().registryAccess().registryOrThrow(Registries.DIMENSION_TYPE);
        List<Holder<DimensionType>> out = new ArrayList<>();
        types.getTag(SunWorld.NO_SUN_DAMAGE).ifPresent(set -> set.forEach(out::add));
        return out;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theOverworldKeepsItsSun(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        boolean real = VampirismAPI.sundamageRegistry().hasSunDamage(helper.getLevel(), pos);
        boolean asked = VampirismAPI.sundamageRegistry().hasSunDamage(levelOf(helper, helper.getLevel().dimensionType()), pos);
        helper.assertTrue(real == asked, "the stand-in level answers " + asked + ", the overworld " + real);
        helper.assertTrue(!helper.getLevel().dimensionTypeRegistration().is(SunWorld.NO_SUN_DAMAGE) && !helper.getLevel().dimensionTypeRegistration().is(SunWorld.SUN_ALWAYS),
                "the overworld is on a sun list");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aDimensionWithoutADayCycleHasNoSunDamage(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        int checked = 0;
        for (Holder<DimensionType> holder : listed(helper)) {
            helper.assertTrue(!VampirismAPI.sundamageRegistry().hasSunDamage(levelOf(helper, holder.value()), pos), holder.getRegisteredName() + " has sun damage");
            checked++;
        }
        if (net.neoforged.fml.ModList.get().isLoaded("tensura")) {
            helper.assertTrue(checked >= 3, "Tensura's three fixed-time dimensions are not on the list: " + checked);
        }
        helper.succeed();
    }
}

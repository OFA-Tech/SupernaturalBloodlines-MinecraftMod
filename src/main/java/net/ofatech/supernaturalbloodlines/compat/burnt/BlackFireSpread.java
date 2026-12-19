package net.ofatech.supernaturalbloodlines.compat.burnt;

import java.lang.reflect.Field;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.pixelbank.burnt.util.BurntProtection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Owner 2026-12-19: Tensura's black fire spreads like Burnt Additions' soul fire, as black fire. Called from the end of the black fire block's own tick
 * (BlackFireTickMixin, applied only with Tensura and Burnt Additions). Soul fire's rule (WillitSoulProcedure, TheSoulBurnProcedure): doFireTick, Burnt
 * Additions' soulBurnOn and soulBurnSpreading, Burnt's claim protection, the spread chance from soulBurnSpread and a player within half of
 * soulPlayerDistance; then the floor's faces (always), the block below (0.9), the lower diagonals (0.8) and the upper ones (always) catch when they are in
 * Burnt Additions' will_soul_burn tags. A caught block gets black fire on top of it, where Tensura's black fire can stand. A fire tries once while young
 * (age 0-1); after spreading it is marked age 2. On every tick, young or not, it also runs Burnt's own fire step on the blocks around it (owner 2026-12-19:
 * black fire burns logs, leaves and planks exactly like Burnt fire).
 * shortcut: soul fire's wind option is not followed (the still-air chances are used), and a black fire gets about 3-6 tries before Tensura ages it past 1;
 * follow Burnt Additions' wind procedure if the owner wants wind-blown black fire.
 */
public final class BlackFireSpread {
    private static final Logger LOG = LoggerFactory.getLogger(BlackFireSpread.class);
    private static final TagKey<Block> WILL_BURN = tag("will_soul_burn");
    private static final TagKey<Block> WILL_BURN_BRANCH = tag("will_soul_burn_branch");
    private static final TagKey<Block> WILL_BURN_LEAVES = tag("will_soul_burn_leaves");
    /** {dx, dy, dz, chance} from the burning floor block, in TheSoulBurnProcedure's still-air order. */
    private static final double[][] OFFSETS = {
            {1, 0, 0, 1}, {-1, 0, 0, 1}, {0, 0, 1, 1}, {0, 0, -1, 1}, {0, -1, 0, 0.9},
            {1, -1, 0, 0.8}, {-1, -1, 0, 0.8}, {0, -1, 1, 0.8}, {0, -1, -1, 0.8},
            {1, 1, 0, 4}, {-1, 1, 0, 4}, {0, 1, 1, 4}, {0, 1, -1, 4}};

    private BlackFireSpread() {
    }

    private static TagKey<Block> tag(String name) {
        return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("burnt_additions", name));
    }

    public static void afterTick(BlockState tickedState, ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(tickedState.getBlock())) {
            return;
        }
        spreadYoung(tickedState, state, level, pos);
        // Burnt only hooks vanilla fire (FireBlock.onPlace -> its firestarter), never Tensura's black fire: so each black fire tick runs Burnt's own
        // fire step (WillitburnProcedure, what Burnt's firestarter runs) and the blocks around catch, smoulder, char, collapse and ash the Burnt way. It
        // checks doFireTick, Burnt's on switch, dimensions, rain, water and claims itself. After the black fire spread, which needs the unburnt fuel.
        net.pixelbank.burnt.procedures.WillitburnProcedure.execute(level, pos.getX(), pos.getY(), pos.getZ());
    }

    private static void spreadYoung(BlockState tickedState, BlockState state, ServerLevel level, BlockPos pos) {
        if (state.getValue(BlockStateProperties.AGE_15) >= 2 || !level.getGameRules().getBoolean(GameRules.RULE_DOFIRETICK)
                || !SoulConfig.spreads()) {
            return;
        }
        BlockPos floor = pos.below();
        if (BurntProtection.stopBurning(level, floor.getX() + 0.5, floor.getY() + 0.5, floor.getZ() + 0.5)
                || level.random.nextDouble() > SoulConfig.spreadChance() || !playerNear(level, floor)) {
            return;
        }
        for (double[] o : OFFSETS) {
            BlockPos target = floor.offset((int) o[0], (int) o[1], (int) o[2]);
            if (!level.hasChunkAt(target) || BurntProtection.isProtected(level, floor, target)) {
                continue;
            }
            BlockState fuel = level.getBlockState(target);
            if (!(fuel.is(WILL_BURN) || fuel.is(WILL_BURN_BRANCH) || fuel.is(WILL_BURN_LEAVES)) || (o[3] < 1 && level.random.nextDouble() > o[3])) {
                continue;
            }
            BlockPos above = target.above();
            if (io.github.manasmods.tensura.block.BlackFireBlock.canBePlacedAt(level, above)) {
                level.setBlock(above, tickedState.getBlock().defaultBlockState(), 3);
            }
        }
        level.setBlock(pos, state.setValue(BlockStateProperties.AGE_15, 2), 4);
    }

    /** For the GameTests: a test's fake player is not in the level, so the spread tests stand in for "a player is near". */
    static volatile boolean testPlayerNear;

    private static boolean playerNear(ServerLevel level, BlockPos pos) {
        if (testPlayerNear) {
            return true;
        }
        double r = SoulConfig.playerDistance() / 2.0;
        return !level.getEntitiesOfClass(Player.class, new AABB(pos).inflate(r), p -> !p.isSpectator()).isEmpty();
    }

    /** Burnt Additions' own config (AutoConfig, BurntAdditionsConfig), read by name: Burnt Additions is not on our compile classpath. */
    public static final class SoulConfig {
        private static Object config;
        private static boolean failed;

        private SoulConfig() {
        }

        private static Object config() {
            if (config == null && !failed) {
                try {
                    Class<?> type = Class.forName("net.pixelbank.burntadditions.config.BurntAdditionsConfig");
                    Object holder = Class.forName("me.shedaniel.autoconfig.AutoConfig").getMethod("getConfigHolder", Class.class).invoke(null, type);
                    config = holder.getClass().getMethod("getConfig").invoke(holder);
                } catch (ReflectiveOperationException | LinkageError e) {
                    failed = true;
                    LOG.warn("Black fire does not spread: Burnt Additions' config could not be read ({})", e.toString());
                }
            }
            return config;
        }

        private static Object get(String field) {
            Object c = config();
            if (c == null) {
                return null;
            }
            try {
                return c.getClass().getField(field).get(c);
            } catch (ReflectiveOperationException e) {
                return null;
            }
        }

        static boolean spreads() {
            return Boolean.TRUE.equals(get("soulBurnOn")) && Boolean.TRUE.equals(get("soulBurnSpreading"));
        }

        /** SoulBurnUtil.spreadChance: min(soulBurnSpread / 100, 1)^1.5 * 0.99. */
        static double spreadChance() {
            return get("soulBurnSpread") instanceof Double d ? Math.pow(Math.min(d / 100.0, 1.0), 1.5) * 0.99 : 0;
        }

        static double playerDistance() {
            return get("soulPlayerDistance") instanceof Double d ? d : 0;
        }

        /** For the GameTests: the three soul burn values, to put back afterwards. */
        public static Object[] snapshot() {
            return new Object[] {get("soulBurnOn"), get("soulBurnSpreading"), get("soulBurnSpread")};
        }

        public static void set(boolean on, boolean spreading, double spread) {
            restore(new Object[] {on, spreading, spread});
        }

        public static void restore(Object[] values) {
            Object c = config();
            String[] names = {"soulBurnOn", "soulBurnSpreading", "soulBurnSpread"};
            try {
                for (int i = 0; i < names.length; i++) {
                    Field f = c.getClass().getField(names[i]);
                    f.set(c, values[i]);
                }
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    /** For the GameTests: a Burnt claim blocker that protects everything while on. */
    static final class TestBlocker {
        static volatile boolean on;
        private static boolean registered;

        private TestBlocker() {
        }

        static synchronized void register() {
            if (!registered) {
                registered = true;
                BurntProtection.register((level, from, to) -> on);
            }
        }
    }
}

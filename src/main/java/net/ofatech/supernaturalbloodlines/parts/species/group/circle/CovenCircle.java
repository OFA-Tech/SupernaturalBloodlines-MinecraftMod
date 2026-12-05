package net.ofatech.supernaturalbloodlines.parts.species.group.circle;

import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * What the coven circle needs from Enchanted's chalk, installed by the species rites part: which chalk a player stands in, and closing a member's link
 * window. Without Enchanted nothing is installed, no chalk is found and a coven cannot open a circle.
 */
public final class CovenCircle {
    private static volatile BiFunction<ServerLevel, BlockPos, BlockPos> chalk = (level, feet) -> null;
    private static volatile Consumer<UUID> window = member -> {
    };

    private CovenCircle() {
    }

    public static void use(BiFunction<ServerLevel, BlockPos, BlockPos> chalkNear, Consumer<UUID> dropWindow) {
        chalk = chalkNear;
        window = dropWindow;
    }

    /** The position of the gold chalk the player at {@code feet} stands in, or null. */
    static BlockPos chalkNear(ServerLevel level, BlockPos feet) {
        return chalk.apply(level, feet);
    }

    static void dropWindow(UUID member) {
        window.accept(member);
    }
}

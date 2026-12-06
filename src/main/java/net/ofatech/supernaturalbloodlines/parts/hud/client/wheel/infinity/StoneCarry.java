package net.ofatech.supernaturalbloodlines.parts.hud.client.wheel.infinity;

import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.core.wheel.StoneRules;
import org.jetbrains.annotations.Nullable;

/**
 * Whether the player carries something of Infinity Stones, asked of his own public helpers (client side, by reflection): {@code Stone.heldMask} (a stone or a carrier in the
 * inventory), {@code GauntletStones.primary} (the gauntlet) and {@code ShardClientState.pages} (Mini Gems, 1.1.0). A helper that is not there (an older version) is simply not
 * asked; the caller adds the sign every version gives, his server listing powers. Never throws: a helper that fails counts as "no".
 */
public final class StoneCarry {
    private static final String ROOT = "com.infinitystones.tensura.";

    @Nullable
    private final Method heldMask;
    @Nullable
    private final Method primary;
    @Nullable
    private final Method shardPages;

    private StoneCarry(@Nullable Method heldMask, @Nullable Method primary, @Nullable Method shardPages) {
        this.heldMask = heldMask;
        this.primary = primary;
        this.shardPages = shardPages;
    }

    public static StoneCarry create(ReflectiveStoneApi.ClassFinder f) {
        return new StoneCarry(method(f, "skill.Stone", "heldMask", Player.class), method(f, "skill.GauntletStones", "primary", Player.class),
                method(f, "shard.ShardClientState", "pages"));
    }

    @Nullable
    private static Method method(ReflectiveStoneApi.ClassFinder f, String cls, String name, Class<?>... args) {
        try {
            return f.find(ROOT + cls).getMethod(name, args);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException absent) {
            return null;
        }
    }

    /** How many of the three helpers this version of his mod has (a test checks that 1.1.0 has all of them). */
    public int helpers() {
        return (heldMask != null ? 1 : 0) + (primary != null ? 1 : 0) + (shardPages != null ? 1 : 0);
    }

    public boolean any(Player player, boolean serverListsPowers) {
        return StoneRules.carries(heldMask != null && asks(heldMask, player) instanceof Integer i && i != 0,
                primary != null && asks(primary, player) instanceof ItemStack s && !s.isEmpty(),
                shardPages != null && asks(shardPages, null) instanceof List<?> l && !l.isEmpty(), serverListsPowers);
    }

    @Nullable
    private static Object asks(Method m, @Nullable Player player) {
        try {
            return player == null ? m.invoke(null) : m.invoke(null, player);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException failed) {
            return null;
        }
    }
}

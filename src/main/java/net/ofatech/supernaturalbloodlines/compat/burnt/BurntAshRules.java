package net.ofatech.supernaturalbloodlines.compat.burnt;

import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * Which of our blocks leaves which ash when Burnt burns it, and when the ash is due. Pure: ids in, ids out, so a unit test can run it. Burnt has no
 * burn-out hook, so we read what it does to the block: it replaces ours with one of its own (smoldering, blazing, ember), and the burn is over when that
 * becomes a burnt block or air.
 */
public final class BurntAshRules {
    /** A burn that has not ended in ten minutes is forgotten (a chunk left unticked, a fire put out some way we do not see). */
    public static final long MAX_WAIT_TICKS = 12000;

    public record Ash(ResourceLocation item, int count) {
    }

    public enum Verdict { WAIT, DONE, FORGET }

    private BurntAshRules() {
    }

    private static ResourceLocation ours(String path) {
        return ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, path);
    }

    /**
     * @param age    the crop's age (0 for a block that has none)
     * @param maxAge the crop's last age (0 for a block that has none)
     * @param roll   a random number in [0, 1)
     * @return the ash left, if any
     */
    public static Optional<Ash> ash(ResourceLocation block, int age, int maxAge, double roll) {
        if (!SupernaturalBloodlines.MODID.equals(block.getNamespace())) {
            return Optional.empty();
        }
        return switch (block.getPath()) {
            case "white_oak_log" -> Optional.of(new Ash(ours("white_oak_ash"), 1));
            case "white_oak_planks" -> roll < 0.25 ? Optional.of(new Ash(ours("white_oak_ash"), 1)) : Optional.empty();
            case "yellow_wolfsbane" -> age >= maxAge ? Optional.of(new Ash(ours("yellow_wolfsbane_ash"), 1)) : Optional.empty();
            case "northern_blue_wolfsbane" -> age >= maxAge ? Optional.of(new Ash(ours("northern_blue_wolfsbane_ash"), 1)) : Optional.empty();
            default -> Optional.empty();
        };
    }

    /** A block of Burnt Basic or Burnt Additions. */
    public static boolean isBurnt(ResourceLocation block) {
        return "burnt".equals(block.getNamespace()) || "burnt_additions".equals(block.getNamespace());
    }

    private static boolean isBurntOut(ResourceLocation block) {
        String path = block.getPath();
        return path.startsWith("burnt_") || path.contains("_burnt_") || path.endsWith("_burnt");
    }

    /** What to do with a waiting position: the block there now, whether that is air, the game time Burnt took ours, and the game time now. */
    public static Verdict judge(ResourceLocation block, boolean air, long since, long now) {
        if (now - since > MAX_WAIT_TICKS) {
            return Verdict.FORGET;
        }
        if (air || (isBurnt(block) && isBurntOut(block))) {
            return Verdict.DONE;
        }
        if (isBurnt(block) || "minecraft:fire".equals(block.toString())) {
            return Verdict.WAIT;
        }
        return Verdict.FORGET;
    }
}

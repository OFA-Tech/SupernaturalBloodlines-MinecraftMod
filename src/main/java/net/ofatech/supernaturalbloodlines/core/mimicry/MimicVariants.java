package net.ofatech.supernaturalbloodlines.core.mimicry;

import java.util.Optional;
import java.util.TreeMap;
import net.minecraft.nbt.CompoundTag;

/**
 * The variant string of a form and the NBT that makes the hidden copy look like it. Tokens are sorted {@code name=value} pairs joined by commas, so
 * one look has one text. Known tokens: {@code baby=1} (apparent age) and {@code profession=<id>} (a villager's trade).
 */
public final class MimicVariants {
    private MimicVariants() {
    }

    public static String compose(Optional<String> profession, boolean baby) {
        TreeMap<String, String> tokens = new TreeMap<>();
        if (baby) {
            tokens.put("baby", "1");
        }
        profession.ifPresent(p -> tokens.put("profession", p));
        return join(tokens);
    }

    private static String join(TreeMap<String, String> tokens) {
        StringBuilder sb = new StringBuilder();
        tokens.forEach((k, v) -> sb.append(sb.isEmpty() ? "" : ",").append(k).append('=').append(v));
        return sb.toString();
    }

    private static TreeMap<String, String> tokens(String variant) {
        TreeMap<String, String> out = new TreeMap<>();
        for (String part : variant.split(",")) {
            int eq = part.indexOf('=');
            if (eq > 0 && eq < part.length() - 1) {
                out.put(part.substring(0, eq), part.substring(eq + 1));
            }
        }
        return out;
    }

    public static boolean isBaby(String variant) {
        return "1".equals(tokens(variant).get("baby"));
    }

    /** The path of the profession id ({@code smith} of {@code minecraft:smith}), for a label. */
    public static Optional<String> professionPath(String variant) {
        String id = tokens(variant).get("profession");
        return id == null ? Optional.empty() : Optional.of(id.substring(id.indexOf(':') + 1));
    }

    /** The entity data to load into the copy; an unknown token adds nothing. */
    public static CompoundTag tag(String variant) {
        CompoundTag out = new CompoundTag();
        TreeMap<String, String> t = tokens(variant);
        if ("1".equals(t.get("baby"))) {
            out.putBoolean("IsBaby", true);
            out.putInt("Age", -24000);
        }
        String profession = t.get("profession");
        if (profession != null) {
            CompoundTag data = new CompoundTag();
            data.putString("profession", profession);
            data.putInt("level", 1);
            data.putString("type", "minecraft:plains");
            out.put("VillagerData", data);
        }
        return out;
    }
}

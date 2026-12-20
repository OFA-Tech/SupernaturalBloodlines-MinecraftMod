package net.ofatech.supernaturalbloodlines.shared.species;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

/**
 * The player's Slime Throne Extras (stextras) prestige quests for the hub, read on the client from stextras' own synced state by reflection (stextras is optional):
 * STExtarsStorage$Quests.activeClient/completedClient/progressClient and QuestRegistry.INSTANCE.byIdClient. Read-only: stextras grants rewards itself when a
 * quest completes. Empty without stextras or when any member cannot be found. See docs/compat/prestige-quests-audit.md.
 */
public final class PrestigeQuests {
    public static final String MOD = "stextras";

    /** How often the hub asks stextras to resend the quests while the section is shown, as stextras' own screen does when it opens. */
    static final long REFRESH_MS = 10_000;

    /** The four quest tabs of stextras' Prestige screen, in its order, each headed by our own key (stextras ships its headings in English only). */
    public enum Category {
        DAILY, WEEKLY, REPEATABLE, REQUIRED;

        public String key() {
            return "supernaturalbloodlines.hub.quests.prestige." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public record Def(String name, int amount) {}

    public record Row(Category category, String id, String name, int progress, int amount, boolean done) {
        /**
         * stextras has no key for a quest name (it is English in its data, and addon text is translated only where the addon ships a translation): a resource pack
         * that adds {@code stextras.quest.<id path>} gets the player's language, else that English.
         */
        public Component title() {
            return Component.translatableWithFallback(MOD + ".quest." + id.substring(id.indexOf(':') + 1), name);
        }
    }

    private static volatile boolean initialized;
    private static volatile boolean resolved;
    private static Method activeClient;
    private static Method completedClient;
    private static Method progressClient;
    private static Method byIdClient;
    private static Object registry;
    private static Field name;
    private static Field amount;
    private static Class<? extends Enum> questCategory;
    private static Method openScreenPacket;
    private static CustomPacketPayload.Type<?> refreshType;
    private static long lastRefresh = Long.MIN_VALUE / 2;

    private PrestigeQuests() {}

    /** stextras is loaded and every member this reader uses was found. */
    public static boolean available() {
        return loaded() && resolve();
    }

    /** The player's quests as the client last got them from stextras; empty without stextras. */
    @SuppressWarnings("unchecked")
    public static List<Row> read() {
        if (!available()) {
            return List.of();
        }
        try {
            Map<Category, Set<String>> active = new EnumMap<>(Category.class);
            Map<Category, Set<String>> completed = new EnumMap<>(Category.class);
            for (Category c : Category.values()) {
                Object cat = Enum.valueOf(questCategory, c.name());
                active.put(c, ids((Set<ResourceLocation>) activeClient.invoke(null, cat)));
                completed.put(c, ids((Set<ResourceLocation>) completedClient.invoke(null, cat)));
            }
            return assemble(active, completed, PrestigeQuests::progress, PrestigeQuests::def);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return List.of();
        }
    }

    /**
     * The type of stextras' "open prestige screen" packet, so the client can check the server has its channel (a server without stextras answers nothing). Null
     * without stextras or when the packet was not found; then nothing is ever sent.
     */
    @Nullable
    public static CustomPacketPayload.Type<?> refreshType() {
        return available() ? refreshType : null;
    }

    /**
     * At most once every {@link #REFRESH_MS}, asks stextras' server to assign the day's quests and resend them: the packet its own Prestige screen sends when it
     * opens. The caller checks the server has {@link #refreshType()}'s channel. False when nothing was sent.
     */
    public static boolean requestRefresh(long nowMs) {
        if (!available() || openScreenPacket == null || !due(nowMs, lastRefresh)) {
            return false;
        }
        lastRefresh = nowMs;
        try {
            openScreenPacket.invoke(null);
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return false;
        }
    }

    static boolean due(long nowMs, long lastMs) {
        return nowMs - lastMs > REFRESH_MS;
    }

    /** Pure: rows by stextras' tab order; within a tab, open quests before done ones, then by name. Ids with no definition are skipped. */
    static List<Row> assemble(Map<Category, Set<String>> active, Map<Category, Set<String>> completed, ToIntFunction<String> progress, Function<String, Def> defs) {
        List<Row> out = new ArrayList<>();
        for (Category c : Category.values()) {
            Set<String> done = completed.getOrDefault(c, Set.of());
            Set<String> ids = new java.util.LinkedHashSet<>(active.getOrDefault(c, Set.of()));
            ids.addAll(done);
            List<Row> rows = new ArrayList<>();
            for (String id : ids) {
                Def d = defs.apply(id);
                if (d == null) {
                    continue;
                }
                int amount = Math.max(1, d.amount());
                boolean finished = done.contains(id) || progress.applyAsInt(id) >= amount;
                int p = finished ? amount : Math.max(0, progress.applyAsInt(id));
                rows.add(new Row(c, id, d.name(), p, amount, finished));
            }
            rows.sort(Comparator.comparing(Row::done).thenComparing(Row::name));
            out.addAll(rows);
        }
        return out;
    }

    private static Set<String> ids(@Nullable Set<ResourceLocation> ids) {
        Set<String> out = new java.util.LinkedHashSet<>();
        if (ids != null) {
            ids.forEach(id -> out.add(id.toString()));
        }
        return out;
    }

    private static int progress(String id) {
        try {
            return (int) progressClient.invoke(null, ResourceLocation.parse(id));
        } catch (ReflectiveOperationException | RuntimeException e) {
            return 0;
        }
    }

    @Nullable
    private static Def def(String id) {
        try {
            Object d = byIdClient.invoke(registry, ResourceLocation.parse(id));
            return d == null ? null : new Def(String.valueOf(name.get(d)), amount.getInt(d));
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    private static boolean loaded() {
        try {
            ModList mods = ModList.get();
            return mods != null && mods.isLoaded(MOD);
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    /** Finds every stextras member used here (only QuestRegistry's and the packet's class init run). Public for the GameTest that pins it against the real jar. */
    @SuppressWarnings("unchecked")
    public static boolean resolve() {
        if (initialized) {
            return resolved;
        }
        synchronized (PrestigeQuests.class) {
            if (initialized) {
                return resolved;
            }
            try {
                ClassLoader cl = PrestigeQuests.class.getClassLoader();
                Class<?> cat = Class.forName("org.crypticdev.stextras.quest.definition.QuestCategory", false, cl);
                Class<?> quests = Class.forName("org.crypticdev.stextras.storage.STExtarsStorage$Quests", false, cl);
                Class<?> reg = Class.forName("org.crypticdev.stextras.quest.registry.QuestRegistry", false, cl);
                Class<?> def = Class.forName("org.crypticdev.stextras.quest.definition.QuestDefinition", false, cl);
                activeClient = quests.getMethod("activeClient", cat);
                completedClient = quests.getMethod("completedClient", cat);
                progressClient = quests.getMethod("progressClient", ResourceLocation.class);
                byIdClient = reg.getMethod("byIdClient", ResourceLocation.class);
                registry = reg.getField("INSTANCE").get(null);
                name = def.getField("name");
                amount = def.getField("amount");
                questCategory = (Class<? extends Enum>) cat;
                for (Category c : Category.values()) {
                    Enum.valueOf(questCategory, c.name());
                }
                resolved = registry != null;
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                resolved = false;
            }
            try {
                Class<?> packet = Class.forName("org.crypticdev.stextras.net.C2S.OpenPrestigeScreenPacket", false, PrestigeQuests.class.getClassLoader());
                Method send = packet.getMethod("sendToServer");
                refreshType = (CustomPacketPayload.Type<?>) packet.getField("TYPE").get(null);
                openScreenPacket = refreshType != null ? send : null;
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                openScreenPacket = null; // no refresh: the list still shows what stextras last synced
                refreshType = null;
            }
            initialized = true;
            return resolved;
        }
    }
}

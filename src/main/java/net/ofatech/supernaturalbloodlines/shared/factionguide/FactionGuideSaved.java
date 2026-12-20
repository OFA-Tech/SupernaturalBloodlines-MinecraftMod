package net.ofatech.supernaturalbloodlines.shared.factionguide;

import com.mojang.serialization.Codec;
import java.util.Collection;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * What a player has discovered of the faction guides ({@link FactionGuide} ids) and of the Diaries ({@link LoreBooks} {@code lore:} ids). Registered whatever mods are loaded so a world keeps it while Vampirism is away;
 * saved, kept through death, synced by NeoForge (no hub payload). Ids only grow.
 */
public final class FactionGuideSaved {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, SupernaturalBloodlines.MODID);

    /**
     * The most ids the sync carries (a longer list fails to decode and drops the client). It was 256 for the faction guides alone; the Diaries add one id per
     * book (61 in the audited pack, more when a mod adds books), so 512 keeps room for both.
     */
    public static final int CAP = 512;
    private static final java.util.Set<String> WARNED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<List<String>>> FOUND = ATTACHMENTS.register("faction_guide",
            () -> AttachmentType.<List<String>>builder(() -> List.of()).serialize(Codec.STRING.listOf(), l -> !l.isEmpty()).copyOnDeath()
                    .sync((holder, to) -> holder == to, ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(CAP))).build());

    private FactionGuideSaved() {
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
    }

    public static List<String> found(Player p) {
        return p.getData(FOUND);
    }

    /** Adds {@code ids}; writes (and so syncs) only when something is new. @return whether anything was new */
    public static boolean add(Player p, Collection<String> ids) {
        return addTo(p, FOUND.get(), ids, CAP, "Faction guide");
    }

    /** Adds {@code ids} to a sorted id-list attachment held under {@code cap}; writes only when something is new. Shared with {@link BestiarySaved}. */
    static boolean addTo(Player p, AttachmentType<List<String>> type, Collection<String> ids, int cap, String name) {
        List<String> now = p.getData(type);
        if (now.containsAll(ids)) {
            return false;
        }
        List<String> merged = FactionGuide.merge(now, ids, cap);
        if (!merged.containsAll(ids) && WARNED.add(name)) {
            // the scan retries every 2 s: warn once
            SupernaturalBloodlines.LOGGER.warn("{}: {} is at the sync cap of {} ids; new ids are not saved", name, p.getScoreboardName(), cap);
        }
        if (merged.size() == now.size()) {
            return false;
        }
        p.setData(type, merged);
        return true;
    }
}

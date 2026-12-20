package net.ofatech.supernaturalbloodlines.shared.factionguide;

import com.mojang.serialization.Codec;
import java.util.Collection;
import java.util.List;
import java.util.TreeSet;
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
    private static volatile boolean warnedOverCap;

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
        List<String> now = p.getData(FOUND);
        if (now.containsAll(ids)) {
            return false;
        }
        TreeSet<String> all = new TreeSet<>(now);
        all.addAll(ids);
        if (all.size() > CAP) { // ids come from fixed sets (about 181); never save a list the sync cannot carry
            if (warnedOverCap) {
                return false;
            }
            warnedOverCap = true; // the scan retries every 2 s: warn once
            SupernaturalBloodlines.LOGGER.warn("Faction guide: {} would hold {} ids, over the sync cap of {}; not saved", p.getScoreboardName(), all.size(), CAP);
            return false;
        }
        p.setData(FOUND, List.copyOf(all));
        return true;
    }
}

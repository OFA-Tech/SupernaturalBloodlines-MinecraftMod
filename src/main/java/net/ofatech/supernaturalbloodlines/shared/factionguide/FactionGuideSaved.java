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
 * What a player has discovered of the faction guides ({@link FactionGuide} ids). Registered whatever mods are loaded so a world keeps it while Vampirism is away;
 * saved, kept through death, synced by NeoForge (no hub payload). Ids only grow.
 */
public final class FactionGuideSaved {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, SupernaturalBloodlines.MODID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<List<String>>> FOUND = ATTACHMENTS.register("faction_guide",
            () -> AttachmentType.<List<String>>builder(() -> List.of()).serialize(Codec.STRING.listOf(), l -> !l.isEmpty()).copyOnDeath()
                    .sync((holder, to) -> holder == to, ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(256))).build());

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
        p.setData(FOUND, List.copyOf(all));
        return true;
    }
}

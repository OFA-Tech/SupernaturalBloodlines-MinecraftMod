package net.ofatech.supernaturalbloodlines.shared.factionguide;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * What a player has found of the Bestiary: a sorted list of {@code met:<type>} and {@code slain:<type>} ids, one per creature type and tier. Its own attachment,
 * apart from {@link FactionGuideSaved} (whose 512 cap cannot hold every mod's creatures): saved, kept through death, synced to its owner only. Ids only grow.
 */
public final class BestiarySaved {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, SupernaturalBloodlines.MODID);

    /** The most ids the sync carries: two tiers of about 1,500 creature types, far over the 54-mod pack's ~800. */
    public static final int CAP = 4096;

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<List<String>>> FOUND = ATTACHMENTS.register("bestiary",
            () -> AttachmentType.<List<String>>builder(() -> List.of()).serialize(Codec.STRING.listOf(), l -> !l.isEmpty()).copyOnDeath()
                    .sync((holder, to) -> holder == to, ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(CAP))).build());

    private BestiarySaved() {
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> migrate(e.getEntity()));
    }

    public static List<String> found(Player p) {
        return p.getData(FOUND);
    }

    /** Whether {@code id} is found: a binary search, the list being sorted ({@link FactionGuide#merge}). */
    public static boolean has(Player p, String id) {
        return Collections.binarySearch(p.getData(FOUND), id) >= 0;
    }

    /** Adds {@code ids}; writes (and so syncs) only when something is new. @return whether anything was new */
    public static boolean add(Player p, Collection<String> ids) {
        return FactionGuideSaved.addTo(p, FOUND.get(), ids, CAP, "Bestiary");
    }

    /**
     * Credits Bestiary ids, and the {@code met:} of a creature a faction chapter unlocks on to the faction guide as well (its chapters read only that list).
     * @return whether anything was new
     */
    public static boolean credit(Player p, Collection<String> ids) {
        List<String> guide = ids.stream().filter(BestiarySaved::factionWatched).toList();
        List<String> fresh = ids.stream().filter(id -> !has(p, id)).toList(); // binary searches, not a scan of every id found
        boolean a = !fresh.isEmpty() && add(p, fresh);
        boolean b = !guide.isEmpty() && FactionGuideSaved.add(p, guide);
        return a | b;
    }

    private static boolean factionWatched(String id) {
        return id.startsWith(MET) && FactionGuide.WATCHED_CREATURES.contains(id.substring(MET.length()));
    }

    private static final String MET = "met:";
    private static final String SLAIN = "slain:";

    /** The faction guide's ids split: what it keeps, and the Bestiary ids that move out ({@code slain:}, and every {@code met:}, a faction-watched one copied). */
    public record Split(List<String> keep, List<String> moved) {
    }

    public static Split split(List<String> found) {
        List<String> keep = new ArrayList<>();
        List<String> moved = new ArrayList<>();
        for (String id : found) {
            if (id.startsWith(SLAIN) || id.startsWith(MET)) {
                moved.add(id);
                if (factionWatched(id)) {
                    keep.add(id);
                }
            } else {
                keep.add(id);
            }
        }
        return new Split(List.copyOf(keep), List.copyOf(moved));
    }

    /** At login, moves the Bestiary ids an older version wrote into the faction guide. @return whether anything moved */
    public static boolean migrate(Player p) {
        List<String> now = FactionGuideSaved.found(p);
        Split s = split(now);
        if (s.moved().isEmpty() || s.keep().size() == now.size() && p.getData(FOUND).containsAll(s.moved())) {
            return false;
        }
        add(p, s.moved());
        // an id the Bestiary could not take (over its cap) stays where it was
        List<String> keep = now.stream().filter(id -> s.keep().contains(id) || !has(p, id)).toList();
        if (keep.size() != now.size()) {
            p.setData(FactionGuideSaved.FOUND, keep);
        }
        return true;
    }
}

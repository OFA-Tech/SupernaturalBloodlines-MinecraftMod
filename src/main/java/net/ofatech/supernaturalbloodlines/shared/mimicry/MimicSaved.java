package net.ofatech.supernaturalbloodlines.shared.mimicry;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicBook;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicState;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicView;

/**
 * What Mimicry saves: the book of eaten and analysed creatures and the private state (form now, last form, mist, cooldown clock), both kept through
 * death, and the public view of the form held now. Core registers all three whether the part is on or off, so a world saved with forms keeps them
 * while Tensura or the part is away and has them again when it returns. Nothing here names a Tensura class; the part reads and writes them.
 */
public final class MimicSaved {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, SupernaturalBloodlines.MODID);

    /** Private: never synced, saved, kept through death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<MimicBook>> BOOK = ATTACHMENTS.register("mimic_book",
            () -> AttachmentType.builder(() -> MimicBook.NONE).serialize(MimicBook.CODEC, b -> !b.equals(MimicBook.NONE)).copyOnDeath().build());

    /** Private: never synced, saved, kept through death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<MimicState>> STATE = ATTACHMENTS.register("mimic_state",
            () -> AttachmentType.builder(() -> MimicState.NONE).serialize(MimicState.CODEC, s -> !s.equals(MimicState.NONE)).copyOnDeath().build());

    /** Everyone who can see the holder gets it (and the holder, if a player). Saved; a respawned player is back in their own shape, so not kept through death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<MimicView>> VIEW = ATTACHMENTS.register("mimic_view",
            () -> AttachmentType.builder(() -> MimicView.NONE).serialize(MimicView.CODEC, v -> !v.equals(MimicView.NONE)).sync(MimicView.STREAM).build());

    private MimicSaved() {
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
    }
}

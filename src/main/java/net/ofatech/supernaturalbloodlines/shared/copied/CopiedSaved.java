package net.ofatech.supernaturalbloodlines.shared.copied;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.copied.CopiedState;
import net.ofatech.supernaturalbloodlines.core.copied.CopiedView;

/**
 * What copied abilities save: the private record (cooldown deadlines, creatures already rolled for a skill copy, how many skills were copied), kept
 * through death, and the public view of what the held form gives now. Core registers both whether the part is on or off, so a world saved with them
 * keeps them while Tensura or the part is away and has them again when it returns. Nothing here names a Tensura class.
 */
public final class CopiedSaved {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, SupernaturalBloodlines.MODID);

    /** Private: never synced, saved, kept through death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CopiedState>> STATE = ATTACHMENTS.register("copied_state",
            () -> AttachmentType.builder(() -> CopiedState.NONE).serialize(CopiedState.CODEC, s -> !s.equals(CopiedState.NONE)).copyOnDeath().build());

    /** Synced to everyone who can see the holder (and the holder). Saved; a respawned player is back in their own shape, so not kept through death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CopiedView>> VIEW = ATTACHMENTS.register("copied_view",
            () -> AttachmentType.builder(() -> CopiedView.NONE).serialize(CopiedView.CODEC, v -> !v.equals(CopiedView.NONE)).sync(CopiedView.STREAM).build());

    private CopiedSaved() {
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
    }
}

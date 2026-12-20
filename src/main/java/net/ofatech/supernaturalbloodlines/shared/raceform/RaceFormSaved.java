package net.ofatech.supernaturalbloodlines.shared.raceform;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.FormState;
import net.ofatech.supernaturalbloodlines.core.raceform.FormView;
import net.ofatech.supernaturalbloodlines.core.raceform.PossessedBody;

/**
 * What a player's race form saves: the public view (family, form, hitbox) and the private state (form, last switch, unlocks, Carved Body's
 * tree). Core registers both whether the part is on or off, so a world saved with a form keeps it while Tensura or the part is away and has
 * it again when it returns. Nothing here names a Tensura class; the part reads and writes them.
 */
public final class RaceFormSaved {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, SupernaturalBloodlines.MODID);

    /**
     * Everyone who can see the holder gets it (and the holder, if a player). Saved and kept through death. The family is no secret from them: ManasCore's
     * race storage, where Tensura keeps the race, is synced to every tracker and carries the race id.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<FormView>> VIEW = ATTACHMENTS.register("race_form",
            () -> AttachmentType.builder(() -> FormView.NONE).serialize(FormView.CODEC, v -> !v.equals(FormView.NONE)).copyOnDeath().sync(FormView.STREAM).build());

    /** Private: never synced, saved, kept through death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<FormState>> STATE = ATTACHMENTS.register("race_form_state",
            () -> AttachmentType.builder(() -> FormState.NONE).serialize(FormState.CODEC, s -> !s.equals(FormState.NONE)).copyOnDeath().build());

    /**
     * The mob a possession put the player in. Synced to trackers (they draw it), saved (a relog stays in it), not kept through death (the body died with them).
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<PossessedBody>> POSSESSED = ATTACHMENTS.register("possessed_body",
            () -> AttachmentType.builder(() -> PossessedBody.NONE).serialize(PossessedBody.CODEC, b -> b.active()).sync(PossessedBody.STREAM).build());

    private RaceFormSaved() {
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
    }
}

package net.ofatech.supernaturalbloodlines.shared.appearance;

import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.appearance.FaceFit;
import net.ofatech.supernaturalbloodlines.core.appearance.HiddenPieces;
import net.ofatech.supernaturalbloodlines.core.appearance.HybridFace;
import net.ofatech.supernaturalbloodlines.core.appearance.LookChoices;
import net.ofatech.supernaturalbloodlines.core.appearance.LookPreset;
import net.ofatech.supernaturalbloodlines.core.appearance.PresetBook;
import net.ofatech.supernaturalbloodlines.core.appearance.WitchFlare;
import net.ofatech.supernaturalbloodlines.core.appearance.WolfFur;

/**
 * What the Appearance Studio saves. Core registers both whether the parts are on or off, so a world saved with hidden pieces or presets keeps them while
 * Tensura or the part is away and has them again when it returns. Nothing here names another mod's class.
 */
public final class AppearanceSaved {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, SupernaturalBloodlines.MODID);

    /** Everyone who can see the holder gets it (and the holder): the pieces hidden in a human-like form. Saved and kept through death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<HiddenPieces>> HIDDEN = ATTACHMENTS.register("appearance_hidden",
            () -> AttachmentType.builder(() -> HiddenPieces.NONE).serialize(HiddenPieces.CODEC, h -> !h.names().isEmpty()).copyOnDeath().sync(HiddenPieces.STREAM).build());

    /** Everyone who can see the holder gets it (and the holder): the true-form pieces shown in Human Form by a race whose true form is a human body (owner 2026-12-09). Saved and kept through death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<HiddenPieces>> SHOWN = ATTACHMENTS.register("appearance_shown",
            () -> AttachmentType.builder(() -> HiddenPieces.NONE).serialize(HiddenPieces.CODEC, h -> !h.names().isEmpty()).copyOnDeath().sync(HiddenPieces.STREAM).build());

    /** Everyone who can see the holder gets it (and the holder): the gallery's choice per form and slot. Saved and kept through death; empty is not saved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<LookChoices>> LOOKS = ATTACHMENTS.register("appearance_looks",
            () -> AttachmentType.builder(() -> LookChoices.EMPTY).serialize(LookChoices.CODEC, c -> !c.isEmpty()).copyOnDeath().sync(LookChoices.STREAM).build());

    /** The ten saved looks: saved and kept through death, sent to their owner only. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<PresetBook>> PRESETS = ATTACHMENTS.register("appearance_presets",
            () -> AttachmentType.builder(() -> PresetBook.EMPTY).serialize(PresetBook.CODEC, b -> !b.equals(PresetBook.EMPTY)).copyOnDeath()
                    .sync((holder, to) -> holder == to, ByteBufCodecs.fromCodec(PresetBook.CODEC)).build());

    /** Everyone who can see the holder gets it (and the holder): the nudges of the Face fit section (nine small ints). Saved and kept through death; all zeros is not saved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<FaceFit>> FACE_FIT = ATTACHMENTS.register("appearance_face_fit",
            () -> AttachmentType.builder(() -> FaceFit.AUTO).serialize(FaceFit.CODEC, f -> !f.isAuto()).copyOnDeath().sync(FaceFit.STREAM).build());

    /** Everyone who can see the holder gets it (and the holder): the Vampirism eyes and fangs of a hybrid kind, which is no Vampirism vampire. Saved and kept through death; the default is not saved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<LookPreset.Vampire>> HYBRID_FACE = ATTACHMENTS.register("appearance_hybrid_face",
            () -> AttachmentType.builder(() -> HybridFace.DEFAULT).serialize(LookPreset.Vampire.CODEC, v -> !v.equals(HybridFace.DEFAULT)).copyOnDeath()
                    .sync(ByteBufCodecs.fromCodec(LookPreset.Vampire.CODEC)).build());

    /** Everyone who can see the holder gets it (and the holder): the fur colour of each wolf form (beast, survivalist); unset is not saved. Saved and kept through death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<WolfFur>> FUR = ATTACHMENTS.register("appearance_fur",
            () -> AttachmentType.builder(() -> WolfFur.NONE).serialize(WolfFur.CODEC, f -> !f.equals(WolfFur.NONE)).copyOnDeath().sync(WolfFur.STREAM).build());

    /** Everyone who can see the holder gets it (and the holder): a pure witch's flare, violet iris or white eyes (owner 2026-12-14). Saved and kept through death; the default is not saved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<WitchFlare>> WITCH_FLARE = ATTACHMENTS.register("appearance_witch_flare",
            () -> AttachmentType.builder(() -> WitchFlare.DEFAULT).serialize(WitchFlare.CODEC, f -> f != WitchFlare.DEFAULT).copyOnDeath().sync(WitchFlare.STREAM).build());

    /**
     * The player's evolution tree as the server reads it, each race as {@code race|family} (family empty when it has none): the gallery offers the pieces these races wear. Not saved
     * (the server works it out again), sent to its holder only.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<List<String>>> TREE = ATTACHMENTS.register("appearance_tree",
            () -> AttachmentType.<List<String>>builder(() -> List.of())
                    .sync((holder, to) -> holder == to, ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(256))).build());

    private AppearanceSaved() {
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
    }
}

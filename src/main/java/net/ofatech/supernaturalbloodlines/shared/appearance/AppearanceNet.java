package net.ofatech.supernaturalbloodlines.shared.appearance;

import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.appearance.FaceFit;
import net.ofatech.supernaturalbloodlines.core.appearance.LookPreset;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;

/**
 * The optional channel {@code appearance} (protocol 4: the gallery payloads): the Appearance Studio asks, the server judges ({@link AppearanceService}). The answers are the attachments
 * themselves ({@link AppearanceSaved}) and the mods' own syncs. A client without the channel never sends. Always registered; the sections gate themselves.
 */
public final class AppearanceNet {
    /** 12: the sclera and Custom colours of a slot choice, and the flare (owner 2026-12-13). 13: a pure witch's flare choice ({@link WitchFlareChoice}, owner 2026-12-14). */
    public static final String PROTOCOL = "13";
    public static final int OP_SAVE = 0;
    public static final int OP_APPLY = 1;
    public static final int OP_CLEAR = 2;

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, path);
    }

    public record Hide(String piece, boolean hide) implements CustomPacketPayload {
        public static final Type<Hide> TYPE = new Type<>(id("appearance_hide"));
        public static final StreamCodec<ByteBuf, Hide> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(32), Hide::piece, ByteBufCodecs.BOOL, Hide::hide, Hide::new);

        @Override
        public Type<Hide> type() {
            return TYPE;
        }
    }

    /** Show ({@code show}) or stop showing a true-form piece in Human Form. */
    public record Show(String piece, boolean show) implements CustomPacketPayload {
        public static final Type<Show> TYPE = new Type<>(id("appearance_show"));
        public static final StreamCodec<ByteBuf, Show> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(32), Show::piece, ByteBufCodecs.BOOL, Show::show, Show::new);

        @Override
        public Type<Show> type() {
            return TYPE;
        }
    }

    public record Preset(int op, int slot, String name) implements CustomPacketPayload {
        public static final Type<Preset> TYPE = new Type<>(id("appearance_preset"));
        public static final StreamCodec<ByteBuf, Preset> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Preset::op, ByteBufCodecs.VAR_INT, Preset::slot,
                ByteBufCodecs.stringUtf8(LookPreset.MAX_NAME * 4), Preset::name, Preset::new);

        @Override
        public Type<Preset> type() {
            return TYPE;
        }
    }

    /** The Face fit nudges: nine small signed bytes ({@link FaceFit}), cleaned again by the server. */
    public record Face(FaceFit fit) implements CustomPacketPayload {
        public static final Type<Face> TYPE = new Type<>(id("appearance_face"));
        public static final StreamCodec<ByteBuf, Face> STREAM_CODEC = StreamCodec.composite(FaceFit.STREAM, Face::fit, Face::new);

        @Override
        public Type<Face> type() {
            return TYPE;
        }
    }

    /** The gallery's choice for one slot of one form ({@code "true"} or {@code "human"}, a {@link Slot#key()}); the server cleans it against the slot. */
    public record Choose(String form, String slot, SlotChoice choice) implements CustomPacketPayload {
        public static final Type<Choose> TYPE = new Type<>(id("appearance_choose"));
        public static final StreamCodec<ByteBuf, Choose> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(8), Choose::form, ByteBufCodecs.stringUtf8(16), Choose::slot,
                SlotChoice.STREAM, Choose::choice, Choose::new);

        @Override
        public Type<Choose> type() {
            return TYPE;
        }
    }

    /** Back to the race's own look in one form. */
    public record Reset(String form) implements CustomPacketPayload {
        public static final Type<Reset> TYPE = new Type<>(id("appearance_reset"));
        public static final StreamCodec<ByteBuf, Reset> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(8), Reset::form, Reset::new);

        @Override
        public Type<Reset> type() {
            return TYPE;
        }
    }

    public record Vampire(int fang, int eye, boolean glowing) implements CustomPacketPayload {
        public static final Type<Vampire> TYPE = new Type<>(id("appearance_vampire"));
        public static final StreamCodec<ByteBuf, Vampire> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Vampire::fang, ByteBufCodecs.VAR_INT, Vampire::eye,
                ByteBufCodecs.BOOL, Vampire::glowing, Vampire::new);

        @Override
        public Type<Vampire> type() {
            return TYPE;
        }
    }

    public record Wolf(String form, int skin, int eye, boolean glowing) implements CustomPacketPayload {
        public static final Type<Wolf> TYPE = new Type<>(id("appearance_wolf"));
        public static final StreamCodec<ByteBuf, Wolf> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(16), Wolf::form, ByteBufCodecs.VAR_INT, Wolf::skin,
                ByteBufCodecs.VAR_INT, Wolf::eye, ByteBufCodecs.BOOL, Wolf::glowing, Wolf::new);

        @Override
        public Type<Wolf> type() {
            return TYPE;
        }
    }

    /** The fur colour (RGB, negative for none) of one wolf form; the server checks that the player owns the form. */
    public record Fur(String form, int rgb) implements CustomPacketPayload {
        public static final Type<Fur> TYPE = new Type<>(id("appearance_fur"));
        public static final StreamCodec<ByteBuf, Fur> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(16), Fur::form, ByteBufCodecs.INT, Fur::rgb, Fur::new);

        @Override
        public Type<Fur> type() {
            return TYPE;
        }
    }

    /** Protocol 12, server to client: whether a player's eyes flare now ({@link FlareService}); sent only on a change. */
    public record FlareSync(int entity, boolean on) implements CustomPacketPayload {
        public static final Type<FlareSync> TYPE = new Type<>(id("appearance_flare"));
        public static final StreamCodec<ByteBuf, FlareSync> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, FlareSync::entity, ByteBufCodecs.BOOL, FlareSync::on, FlareSync::new);

        @Override
        public Type<FlareSync> type() {
            return TYPE;
        }
    }

    /** Protocol 13: a pure witch's flare, violet iris or white eyes ({@link net.ofatech.supernaturalbloodlines.core.appearance.WitchFlare} by number). */
    public record WitchFlareChoice(int choice) implements CustomPacketPayload {
        public static final Type<WitchFlareChoice> TYPE = new Type<>(id("appearance_witch_flare"));
        public static final StreamCodec<ByteBuf, WitchFlareChoice> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, WitchFlareChoice::choice, WitchFlareChoice::new);

        @Override
        public Type<WitchFlareChoice> type() {
            return TYPE;
        }
    }

    private AppearanceNet() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent e) -> {
            var registrar = e.registrar(PROTOCOL).optional();
            registrar.playToServer(Hide.TYPE, Hide.STREAM_CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer sp) {
                    AppearanceService.toggle(sp, p.piece(), p.hide());
                }
            }));
            registrar.playToServer(Show.TYPE, Show.STREAM_CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer sp) {
                    AppearanceService.show(sp, p.piece(), p.show());
                }
            }));
            registrar.playToServer(Preset.TYPE, Preset.STREAM_CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer sp) {
                    handlePreset(sp, p);
                }
            }));
            registrar.playToServer(Face.TYPE, Face.STREAM_CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer sp) {
                    AppearanceService.setFace(sp, p.fit());
                }
            }));
            registrar.playToServer(Choose.TYPE, Choose.STREAM_CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer sp) {
                    handleChoose(sp, p);
                }
            }));
            registrar.playToServer(Reset.TYPE, Reset.STREAM_CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer sp) {
                    handleReset(sp, p);
                }
            }));
            registrar.playToServer(Vampire.TYPE, Vampire.STREAM_CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer sp) {
                    AppearanceService.setVampire(sp, new LookPreset.Vampire(p.fang(), p.eye(), p.glowing()));
                }
            }));
            registrar.playToServer(Wolf.TYPE, Wolf.STREAM_CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
                if (net.neoforged.fml.ModList.get().isLoaded("werewolves") && ctx.player() instanceof ServerPlayer sp) {
                    AppearanceService.setWolf(sp, p.form(), new LookPreset.Wolf(p.skin(), p.eye(), p.glowing()));
                }
            }));
            registrar.playToServer(Fur.TYPE, Fur.STREAM_CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
                if (net.neoforged.fml.ModList.get().isLoaded("werewolves") && ctx.player() instanceof ServerPlayer sp) {
                    AppearanceService.setFur(sp, p.form(), p.rgb());
                }
            }));
            registrar.playToServer(WitchFlareChoice.TYPE, WitchFlareChoice.STREAM_CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer sp) {
                    AppearanceService.setWitchFlare(sp, p.choice());
                }
            }));
            registrar.playToClient(FlareSync.TYPE, FlareSync.STREAM_CODEC, (p, ctx) -> ctx.enqueueWork(() -> FlareState.set(p.entity(), p.on())));
        });
        FlareService.register();
    }

    private static Optional<Form> form(String key) {
        return Arrays.stream(Form.values()).filter(f -> f.key().equals(key)).findFirst();
    }

    /** False, changing nothing, for an unknown form or slot name. */
    public static boolean handleChoose(ServerPlayer p, Choose r) {
        Optional<Slot> slot = Arrays.stream(Slot.values()).filter(s -> s.key().equals(r.slot())).findFirst();
        Optional<Form> form = form(r.form());
        return form.isPresent() && slot.isPresent() && AppearanceService.choose(p, form.get(), slot.get(), r.choice());
    }

    public static boolean handleReset(ServerPlayer p, Reset r) {
        return form(r.form()).map(f -> AppearanceService.reset(p, f)).orElse(false);
    }

    public static boolean handlePreset(ServerPlayer p, Preset r) {
        return switch (r.op()) {
            case OP_SAVE -> AppearanceService.save(p, r.slot(), r.name());
            case OP_APPLY -> AppearanceService.apply(p, r.slot());
            case OP_CLEAR -> AppearanceService.clear(p, r.slot());
            default -> false;
        };
    }
}

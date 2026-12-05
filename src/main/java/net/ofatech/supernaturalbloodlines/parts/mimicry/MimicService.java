package net.ofatech.supernaturalbloodlines.parts.mimicry;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.ofatech.supernaturalbloodlines.core.mimicry.FormBox;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicKey;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicRules;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicRules.Assume;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicState;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicVariants;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicView;
import net.ofatech.supernaturalbloodlines.core.raceform.Dims;
import net.ofatech.supernaturalbloodlines.parts.mimicry.net.MimicNet;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicSaved;

/**
 * The server's judge of a player's held form. Every decision goes through {@link MimicRules}; this class reads the facts (the setting, the skill, the
 * list, the clock), writes the state and keeps the synced view, the hitbox and the traits in step. {@link #refresh} is safe to call at any time.
 */
public final class MimicService {
    public enum Press { RETURNED, ASSUMED, OPEN, REFUSED }

    private static final List<java.util.function.Consumer<ServerPlayer>> LISTENERS = new java.util.concurrent.CopyOnWriteArrayList<>();

    private MimicService() {
    }

    public static MimicState state(ServerPlayer p) {
        return p.getData(MimicSaved.STATE);
    }

    /** The forms the player may take now, sorted. */
    public static List<MimicKey> forms(ServerPlayer p) {
        return p.getData(MimicSaved.BOOK).mimicable();
    }

    /** The box a form gives, when its entity type exists in this game. */
    public static Optional<Dims> boxOf(MimicKey key) {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(key.type()).map(type -> {
            EntityDimensions d = type.getDimensions();
            return FormBox.of(d.width(), d.height(), d.eyeHeight(), MimicVariants.isBaby(key.variant()));
        });
    }

    private static MimicView viewOf(MimicKey key) {
        Optional<EntityType<?>> type = BuiltInRegistries.ENTITY_TYPE.getOptional(key.type());
        return new MimicView(Optional.of(key), boxOf(key), type.map(t -> t.is(MimicTags.HUMAN)).orElse(false));
    }

    public static Assume assume(ServerPlayer p, MimicKey key) {
        MimicState s = state(p);
        boolean listed = forms(p).contains(key) && boxOf(key).isPresent();
        boolean mistUp = s.current().isPresent() && !s.current().get().equals(key) && s.shield() > 0.0;
        long now = p.level().getGameTime();
        Assume result = MimicRules.canAssume(new MimicRules.Facts(MimicryConfig.enabled(), Acquisition.holdsSkill(p), listed, mistUp, now, s.mistEndedAt(), MimicryConfig.cooldownTicks()));
        if (result == Assume.OK && !s.current().equals(Optional.of(key))) {
            p.setData(MimicSaved.STATE, MimicRules.afterAssume(s, key, MimicryConfig.mistShield()));
            refresh(p);
        }
        return result;
    }

    /** Back to the player's own shape; never blocked. A mist that is still up dissolves and the cooldown starts. */
    public static void release(ServerPlayer p) {
        MimicState s = state(p);
        if (s.current().isPresent()) {
            p.setData(MimicSaved.STATE, MimicRules.afterReturn(s, p.level().getGameTime()));
            refresh(p);
        }
    }

    /** What a press of the Predator (mode 3) or Gluttony (mode 2) key does. {@link Press#OPEN} asks the client to show the Mimicry section. */
    public static Press press(ServerPlayer p) {
        if (!MimicryConfig.enabled() || !Acquisition.holdsSkill(p)) {
            return Press.REFUSED;
        }
        if (state(p).current().isPresent()) {
            release(p);
            return Press.RETURNED;
        }
        Optional<MimicKey> last = state(p).last();
        if (last.isPresent() && forms(p).contains(last.get())) {
            Assume result = assume(p, last.get());
            if (result == Assume.OK) {
                return Press.ASSUMED;
            }
            p.displayClientMessage(Component.translatable("supernaturalbloodlines.mimicry.refused." + result.name().toLowerCase(java.util.Locale.ROOT)), true);
            return Press.REFUSED;
        }
        return Press.OPEN;
    }

    /**
     * Recomputes the held form: a form that is no longer in the list, whose entity type is gone, or whose skill or setting is gone ends quietly (the mist
     * dissolves); the synced view, the hitbox and the traits follow the state.
     */
    public static void refresh(ServerPlayer p) {
        MimicState s = state(p);
        boolean valid = s.current().isPresent() && MimicryConfig.enabled() && Acquisition.holdsSkill(p) && forms(p).contains(s.current().get()) && boxOf(s.current().get()).isPresent();
        if (s.current().isPresent() && !valid) {
            p.setData(MimicSaved.STATE, MimicRules.afterReturn(s, p.level().getGameTime()));
        }
        MimicView want = valid ? viewOf(s.current().get()) : MimicView.NONE;
        if (!want.equals(p.getData(MimicSaved.VIEW))) {
            p.setData(MimicSaved.VIEW, want);
            p.refreshDimensions();
        }
        PhysicalTraits.sync(p, want);
        MimicNet.send(p, false, false);
        for (java.util.function.Consumer<ServerPlayer> l : LISTENERS) {
            l.accept(p);
        }
    }

    /** Hears every {@link #refresh}: a part that gives something for the held form (copied abilities) follows the form from here. */
    public static void onChange(java.util.function.Consumer<ServerPlayer> listener) {
        LISTENERS.add(listener);
    }
}

package net.ofatech.supernaturalbloodlines.parts.raceforms;

import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.Dims;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormRoute;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicView;
import net.ofatech.supernaturalbloodlines.core.raceform.FormView;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicSaved;
import net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved;

/**
 * Hitbox and eye height. Tensura already sizes races through {@code Attributes.SCALE}; that stays the base. Where a family has its own
 * shape (a wolf, a slime) the synced view carries it and NeoForge's {@code EntityEvent.Size} (fired by {@code refreshDimensions}, no mixin) swaps the
 * unscaled dimensions in, scaled by the player's own scale. In human form the player is the normal size. The Shrink rite cancels the race's own
 * scale in human form (race and bonuses stay).
 */
public final class FormSizing {
    static final ResourceLocation SHRINK = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "race_form_shrink");

    /** The view each client player was last sized for; client thread only. */
    private static final Map<Player, FormView> APPLIED = new WeakHashMap<>();
    private static final Map<Player, MimicView> APPLIED_MIMIC = new WeakHashMap<>();

    private FormSizing() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(FormSizing::onSize);
        NeoForge.EVENT_BUS.addListener(FormSizing::onClientTick);
    }

    /** A player's own box: what the human form of a shrunk family is. */
    public static final Dims PLAYER = new Dims(0.6f, 1.8f, 1.62f);

    /**
     * The dimensions the form gives in this pose, if it gives any; standing or crouching only. In true form the view's dims are a shape: they
     * rescale {@code incoming} (the box Tensura has already sized, with its scale and width and height multipliers) by their ratio to a player's box,
     * so the race's size is kept. In human form dims are present only for a shrunk family and are the plain player's box, unscaled.
     */
    public static Optional<EntityDimensions> dimsFor(Player p, Pose pose, EntityDimensions incoming) {
        if (pose != Pose.STANDING && pose != Pose.CROUCHING) {
            return Optional.empty();
        }
        Optional<Dims> held = p.getData(MimicSaved.VIEW).dims();
        if (held.isPresent()) {
            // a Mimicry form is a whole other body: its own box, whatever the race's scale and shape
            return Optional.of(EntityDimensions.scalable(held.get().width(), held.get().height()).withEyeHeight(held.get().eye()));
        }
        FormView view = p.getData(RaceFormSaved.VIEW);
        if (view.dims().isEmpty()) {
            return Optional.empty();
        }
        Dims d = view.dims().get();
        if (view.form() == Form.HUMAN) {
            return Optional.of(p.getDefaultDimensions(pose));
        }
        return Optional.of(EntityDimensions.scalable(incoming.width() * d.width() / PLAYER.width(), incoming.height() * d.height() / PLAYER.height())
                .withEyeHeight(incoming.eyeHeight() * d.eye() / PLAYER.eye()));
    }

    private static void onSize(EntityEvent.Size e) {
        // the constructor fires it before a living entity has its attributes; nothing to size yet
        if (e.getEntity() instanceof Player p && p.getAttributes() != null) {
            dimsFor(p, p.getPose(), e.getNewSize()).ifPresent(e::setNewSize);
        }
    }

    /** A client learns of a changed view by the attachment sync, which fires nothing: size again when it differs from the last one used. */
    private static void onClientTick(PlayerTickEvent.Post e) {
        Player p = e.getEntity();
        if (!p.level().isClientSide) {
            return;
        }
        FormView now = p.getData(RaceFormSaved.VIEW);
        FormView before = APPLIED.put(p, now);
        MimicView heldNow = p.getData(MimicSaved.VIEW);
        MimicView heldBefore = APPLIED_MIMIC.put(p, heldNow);
        if (before == null ? !now.equals(FormView.NONE) : !before.equals(now)) {
            p.refreshDimensions();
        } else if (heldBefore == null ? !heldNow.equals(MimicView.NONE) : !heldBefore.dims().equals(heldNow.dims())) {
            p.refreshDimensions();
        }
    }

    /** Server side: sizes the player for their form. Cheap when nothing changed. */
    public static void sync(ServerPlayer p, FormView before, FormView after) {
        boolean changed = !before.dims().equals(after.dims()) || before.form() != after.form();
        changed |= syncScale(p, after);
        if (changed) {
            p.refreshDimensions();
        }
    }

    /**
     * The Shrink rite: in human form a transient last-step multiplier makes the player's scale exactly 1. Recomputed from the live value on every call,
     * so a scale Tensura changes later is followed. Returns whether the modifier changed.
     */
    static boolean syncScale(ServerPlayer p, FormView view) {
        AttributeInstance scale = p.getAttribute(Attributes.SCALE);
        if (scale == null) {
            return false;
        }
        AttributeModifier held = scale.getModifier(SHRINK);
        boolean wanted = view.form() == Form.HUMAN && FormService.familyOf(p).map(f -> f.family().route() instanceof FormRoute.Rite r && r.riteId().equals("shrink")).orElse(false);
        if (!wanted) {
            if (held != null) {
                scale.removeModifier(SHRINK);
                return true;
            }
            return false;
        }
        double raw = held == null ? scale.getValue() : scale.getValue() / (1 + held.amount());
        double amount = 1.0 / raw - 1.0;
        if (held != null && held.amount() == amount) {
            return false;
        }
        scale.removeModifier(SHRINK);
        scale.addTransientModifier(new AttributeModifier(SHRINK, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        return true;
    }
}

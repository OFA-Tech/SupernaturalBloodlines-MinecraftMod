package net.ofatech.supernaturalbloodlines.parts.raceforms;

import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.Dims;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicView;
import net.ofatech.supernaturalbloodlines.core.raceform.FormView;
import net.ofatech.supernaturalbloodlines.core.raceform.SeatPose;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicSaved;
import net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved;

/**
 * Hitbox and eye height. Tensura sizes races through {@code Attributes.SCALE}; that stays for a form with no body of its own. Where a form has its own
 * shape (a wolf, a slime) the synced view carries the box of the body drawn for it and NeoForge's {@code EntityEvent.Size} (fired by {@code refreshDimensions},
 * no mixin) swaps it in. In human form every family is exactly a vanilla player: the box of the pose (whatever Tensura's
 * scale and width and height multipliers say) and, by a last-step modifier, a scale of 1 (race and bonuses stay).
 */
public final class FormSizing {
    static final ResourceLocation SHRINK = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "race_form_shrink");

    private static final ResourceLocation KUMODESU_EYE_HEIGHT = ResourceLocation.fromNamespaceAndPath("tensura_kumodesu", "eye_height");

    /** The view each client player was last sized for; client thread only. */
    private static final Map<Player, FormView> APPLIED = new WeakHashMap<>();
    private static final Map<Player, MimicView> APPLIED_MIMIC = new WeakHashMap<>();
    private static final Map<Player, Optional<Dims>> APPLIED_POSSESSED = new WeakHashMap<>();

    private FormSizing() {
    }

    public static void register() {
        // last, so the form has the final word after Tensura's own width and height multipliers and any other listener
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, FormSizing::onSize);
        NeoForge.EVENT_BUS.addListener(FormSizing::onClientTick);
    }

    /**
     * The dimensions the form gives in this pose, if it gives any. In human form: the vanilla player's box for the pose, whatever the pose and the race's scale
     * and multipliers. In true form (standing or crouching only) the view's dims are the box of the drawn body in blocks ({@link DrawnBox}), whatever {@code incoming} is.
     */
    public static Optional<EntityDimensions> dimsFor(Player p, Pose pose, EntityDimensions incoming) {
        boolean upright = pose == Pose.STANDING || pose == Pose.CROUCHING;
        Optional<Dims> held = p.getData(MimicSaved.VIEW).dims();
        if (held.isPresent()) {
            // a Mimicry form is a whole other body: its own box, whatever the race's scale and shape
            return upright ? Optional.of(box(held.get().width(), held.get().height(), held.get().eye())) : Optional.empty();
        }
        Optional<Dims> possessed = p.getData(RaceFormSaved.POSSESSED).dims();
        if (possessed.isPresent()) {
            // a possessed mob: its own standing box and eye, as it had them (a baby zombie stays small)
            return upright ? Optional.of(box(possessed.get().width(), possessed.get().height(), possessed.get().eye())) : Optional.empty();
        }
        FormView view = p.getData(RaceFormSaved.VIEW);
        if (view.dims().isEmpty()) {
            return Optional.empty();
        }
        if (view.form() == Form.HUMAN) {
            return Optional.of(p.getDefaultDimensions(pose));
        }
        if (!upright) {
            return Optional.empty();
        }
        // The final box already includes any race growth; do not apply the incoming vanilla/Tensura scale again.
        Dims d = view.dims().get();
        return Optional.of(box(d.width(), d.height(), d.eye()));
    }

    /**
     * A form's box. Vanilla's player box carries a vehicle attachment (its feet 0.6 under a seat, so its hips are at the seat); a box made from size alone
     * has none, and a rider in a race form sat with its feet on the seat, a good half block too high. An upright body keeps the same proportion
     * ({@link SeatPose#vehicleAttachment}); scaled with the box.
     */
    static EntityDimensions box(float width, float height, float eye) {
        return EntityDimensions.scalable(width, height).withEyeHeight(eye).withAttachments(net.minecraft.world.entity.EntityAttachments.builder()
                .attach(net.minecraft.world.entity.EntityAttachment.VEHICLE, new net.minecraft.world.phys.Vec3(0, SeatPose.vehicleAttachment(width, height), 0)));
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
        Optional<Dims> possessedNow = p.getData(RaceFormSaved.POSSESSED).dims();
        Optional<Dims> possessedBefore = APPLIED_POSSESSED.put(p, possessedNow);
        if (before == null ? !now.equals(FormView.NONE) : !before.equals(now)) {
            p.refreshDimensions();
        } else if (heldBefore == null ? !heldNow.equals(MimicView.NONE) : !heldBefore.dims().equals(heldNow.dims())) {
            p.refreshDimensions();
        } else if (!possessedNow.equals(possessedBefore == null ? Optional.empty() : possessedBefore)) {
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
     * In human form a transient last-step multiplier makes the player's scale exactly 1 (it also sizes the drawn model). Recomputed from the live value on every call,
     * so a scale Tensura changes later is followed. Returns whether the modifier changed.
     */
    static boolean syncScale(ServerPlayer p, FormView view) {
        boolean changed = syncOne(view, p.getAttribute(Attributes.SCALE));
        // Kumodesu multiplies a taratect's eye height by this attribute after the box is sized (a mixin in refreshDimensions); found by id, never loaded as a class
        AttributeInstance eye = BuiltInRegistries.ATTRIBUTE.getHolder(KUMODESU_EYE_HEIGHT).map(p::getAttribute).orElse(null);
        return syncOne(view, eye) | changed;
    }

    static double raceScale(ServerPlayer p) {
        AttributeInstance scale = p.getAttribute(Attributes.SCALE);
        return rawScale(scale, scale.getModifier(SHRINK));
    }

    private static double rawScale(AttributeInstance scale, AttributeModifier held) {
        return held == null ? scale.getValue() : scale.getValue() / (1 + held.amount());
    }

    private static boolean syncOne(FormView view, AttributeInstance scale) {
        if (scale == null) {
            return false;
        }
        AttributeModifier held = scale.getModifier(SHRINK);
        boolean wanted = view.form() == Form.HUMAN;
        if (!wanted) {
            if (held != null) {
                scale.removeModifier(SHRINK);
                return true;
            }
            return false;
        }
        double raw = rawScale(scale, held);
        double amount = 1.0 / raw - 1.0;
        if (held != null && held.amount() == amount) {
            return false;
        }
        scale.removeModifier(SHRINK);
        scale.addTransientModifier(new AttributeModifier(SHRINK, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        return true;
    }
}

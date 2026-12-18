package net.ofatech.supernaturalbloodlines.shared.appearance;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.player.Player;
import net.ofatech.supernaturalbloodlines.core.appearance.FormChoices;
import net.ofatech.supernaturalbloodlines.core.appearance.LookChoices;
import net.ofatech.supernaturalbloodlines.core.appearance.LookPreset;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormView;

/**
 * What the studio and the race preview ask the race-forms draw to show instead of the truth: for one player (the viewer, or a client-only dummy standing in for a
 * race) a form, a family or a race of the viewer's choosing. Client only in use, but plain data, so the hub and the part both reach it without naming each other.
 * Nothing here is ever sent anywhere.
 *
 * @param family the family to draw ({@code Optional.of("")} draws the player with no family, as a human-like race); empty keeps the real one
 * @param race the race id the look is picked for; empty keeps the real one
 * @param form the form to draw; empty keeps the real one
 */
public final class PreviewOverride {
    public record Spec(Optional<String> family, Optional<String> race, Optional<Form> form) {
        public static Spec form(Form form) {
            return new Spec(Optional.empty(), Optional.empty(), Optional.of(form));
        }
    }

    /** The gallery tile under the mouse: one slot of one form shown as that choice on top of what is saved. */
    private record Hover(Form form, Slot slot, SlotChoice choice) {
    }

    private static final Map<UUID, Hover> HOVERS = new ConcurrentHashMap<>();
    private static final Map<UUID, Spec> SPECS = new ConcurrentHashMap<>();
    private static final Map<UUID, Player> DUMMIES = new ConcurrentHashMap<>();
    private static volatile Runnable refresher = () -> { };

    private PreviewOverride() {
    }

    /** The draw installs how to settle the looks at once (it does so every ten ticks anyway). */
    public static void installRefresh(Runnable r) {
        refresher = r == null ? () -> { } : r;
    }

    /** Runs one GUI draw of a player as if a choice were set (see {@link #thumb}); the race-forms draw installs how. */
    @FunctionalInterface
    public interface ThumbDraw {
        void around(Player p, Form form, Slot slot, SlotChoice choice, Runnable draw);
    }

    private static volatile ThumbDraw thumbDraw = (p, form, slot, choice, draw) -> draw.run();

    public static void installThumb(ThumbDraw t) {
        thumbDraw = t == null ? (p, form, slot, choice, draw) -> draw.run() : t;
    }

    /**
     * Runs {@code draw} (one GUI render of {@code p}) with the player shown wearing {@code choice} in {@code slot} of {@code form}, for that render only: the real look and
     * what is saved do not change and nothing is sent. With the race-forms part off it just runs {@code draw}.
     */
    public static void thumb(Player p, Form form, Slot slot, SlotChoice choice, Runnable draw) {
        thumbDraw.around(p, form, slot, choice, draw);
    }

    // ---- Vampirism's eyes and fangs ------------------------------------------------------------------------------------------------------------

    private static final Map<UUID, LookPreset.Vampire> VAMPIRE_HOVERS = new ConcurrentHashMap<>();
    private static volatile UUID thumbId;
    private static volatile LookPreset.Vampire thumbLook;

    /** Shows these fangs, eyes and glow on the player in every draw, over what Vampirism has, until {@link #clearVampireHover}. Never sent anywhere. */
    public static void hoverVampire(UUID id, LookPreset.Vampire look) {
        VAMPIRE_HOVERS.put(id, look);
    }

    public static void clearVampireHover(UUID id) {
        VAMPIRE_HOVERS.remove(id);
    }

    /**
     * Runs {@code draw} (one GUI render of {@code p}) with the player shown wearing these fangs, eyes and glow, for that render only (a gallery tile). The race-forms draw
     * reads it ({@link #vampireFor}); without it, or with Vampirism off, it just runs {@code draw}.
     */
    public static void thumbVampire(Player p, LookPreset.Vampire look, Runnable draw) {
        UUID beforeId = thumbId;
        LookPreset.Vampire beforeLook = thumbLook;
        thumbId = p.getUUID();
        thumbLook = look;
        try {
            draw.run();
        } finally {
            thumbId = beforeId;
            thumbLook = beforeLook;
        }
    }

    /** Whether a Vampirism tile's picture of this player is being drawn now ({@link #thumbVampire}): a tile shows its own design only. */
    public static boolean inVampireThumb(UUID id) {
        return id.equals(thumbId) && thumbLook != null;
    }

    /** The fangs, eyes and glow to draw on this player instead of their own: the tile being drawn, else the tile under the pointer. */
    public static Optional<LookPreset.Vampire> vampireFor(UUID id) {
        if (id.equals(thumbId) && thumbLook != null) {
            return Optional.of(thumbLook);
        }
        return Optional.ofNullable(VAMPIRE_HOVERS.get(id));
    }

    public static void set(UUID id, Spec spec) {
        SPECS.put(id, spec);
        refresher.run();
    }

    /** A client-only dummy that is drawn as the spec says; it is looked after like a tracked player until {@link #clear}. */
    public static void track(Player dummy, Spec spec) {
        DUMMIES.put(dummy.getUUID(), dummy);
        set(dummy.getUUID(), spec);
    }

    public static void clear(UUID id) {
        VAMPIRE_HOVERS.remove(id);
        boolean had = SPECS.remove(id) != null | DUMMIES.remove(id) != null | HOVERS.remove(id) != null;
        if (had) {
            refresher.run();
        }
    }

    public static void clearAll() {
        SPECS.clear();
        DUMMIES.clear();
        HOVERS.clear();
        VAMPIRE_HOVERS.clear();
    }

    /** Shows {@code choice} in {@code slot} of {@code form} for this player, over what they saved, until {@link #clearHover}. Never sent anywhere. */
    public static void hover(UUID id, Form form, Slot slot, SlotChoice choice) {
        HOVERS.put(id, new Hover(form, slot, choice));
        refresher.run();
    }

    public static void clearHover(UUID id) {
        if (HOVERS.remove(id) != null) {
            refresher.run();
        }
    }

    /** The saved choices of this form, with the hovered tile's choice (if it is for this form) on top. */
    public static FormChoices choices(UUID id, Form form, LookChoices saved) {
        FormChoices base = saved.of(form);
        Hover h = HOVERS.get(id);
        return h == null || h.form() != form ? base : base.with(h.slot(), h.choice().cleaned(h.slot()));
    }

    public static Collection<Player> dummies() {
        return DUMMIES.values();
    }

    public static Set<UUID> dummyIds() {
        return Set.copyOf(DUMMIES.keySet());
    }

    /** The view to draw for this player: the real one unless an override says otherwise. */
    public static FormView view(UUID id, FormView real) {
        Spec s = SPECS.get(id);
        if (s == null) {
            return real;
        }
        String family = s.family().orElse(real.family());
        if (family.isEmpty()) {
            return FormView.NONE;
        }
        return new FormView(family, s.form().orElse(real.form()), real.dims());
    }

    public static Optional<String> race(UUID id) {
        Spec s = SPECS.get(id);
        return s == null ? Optional.empty() : s.race();
    }
}

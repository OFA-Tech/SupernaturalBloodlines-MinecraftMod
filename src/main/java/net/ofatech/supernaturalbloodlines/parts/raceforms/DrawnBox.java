package net.ofatech.supernaturalbloodlines.parts.raceforms;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityDimensions;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.appearance.FormChoices;
import net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotOffer;
import net.ofatech.supernaturalbloodlines.core.raceform.Dims;
import net.ofatech.supernaturalbloodlines.core.raceform.DrawnDims;
import net.ofatech.supernaturalbloodlines.core.raceform.Geometry;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets;

/**
 * The true-form box of what a client draws for a race (#1815): the body picked in the Body slot, else the look's body of ours, else the look's creature, each at the
 * look's scale. The drawn body never follows the player's scale, so neither does this box. Read the way the client reads it, from the mod jar's looks and geometry.
 * shortcut: not through resource packs (a server has none); upgrade if a pack ever resizes a body.
 */
public final class DrawnBox {
    private static final String ROOT = "/assets/supernaturalbloodlines/race_forms/";
    private static volatile LookAssets.Looks looks;
    private static final Map<String, Optional<Geometry>> GEOMETRY = new ConcurrentHashMap<>();

    private DrawnBox() {
    }

    /**
     * The box of this race of this family drawn with these true-form choices; empty when the server cannot tell what is drawn. A creature copy counts only when
     * {@code creatures} (a shaped family): the other families' creatures keep Tensura's box until the owner rules on them (docs/compat/form-hitbox-audit.md).
     */
    public static Optional<Dims> of(String family, String race, FormChoices trueForm, boolean creatures) {
        LookAssets.Looks all = looks();
        LookAssets.LookSpec spec = all == null ? null : all.families().get(family);
        if (spec == null) {
            return Optional.empty();
        }
        LookAssets.RaceLook look = spec.of(race);
        // drawnBody keeps only the family's own bodies, so a saved name never reaches the jar path unchecked
        Optional<String> body = ShowLooks.drawnBody(family, SlotOffer.chosenIn(trueForm, Slot.BODY)).filter(b -> geometry(b).isPresent())
                .or(() -> look.model().filter(b -> geometry(b).isPresent()));
        if (body.isPresent()) {
            return Optional.of(DrawnDims.of(geometry(body.get()).orElseThrow(), look.scale()));
        }
        return !creatures ? Optional.empty() : look.pick(BuiltInRegistries.ENTITY_TYPE::containsKey).map(id -> {
            EntityDimensions d = BuiltInRegistries.ENTITY_TYPE.get(id).getDimensions();
            return new Dims(d.width() * look.scale(), d.height() * look.scale(), d.eyeHeight() * look.scale());
        });
    }

    private static LookAssets.Looks looks() {
        if (looks == null) {
            String json = read(ROOT + "looks.json");
            if (json == null) {
                return null;
            }
            looks = LookAssets.parse(json);
        }
        return looks;
    }

    static Optional<Geometry> geometry(String body) {
        return GEOMETRY.computeIfAbsent(body, b -> {
            String json = read(ROOT + "geo/models/" + b + ".json");
            try {
                return json == null ? Optional.empty() : Optional.of(Geometry.parse(json));
            } catch (IllegalArgumentException e) {
                SupernaturalBloodlines.LOGGER.warn("Race forms: the body {} does not parse on the server ({})", b, e.getMessage());
                return Optional.empty();
            }
        });
    }

    private static String read(String path) {
        try (InputStream in = DrawnBox.class.getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (java.io.IOException | RuntimeException e) {
            SupernaturalBloodlines.LOGGER.warn("Race forms: {} could not be read on the server ({})", path, e.toString());
            return null;
        }
    }
}

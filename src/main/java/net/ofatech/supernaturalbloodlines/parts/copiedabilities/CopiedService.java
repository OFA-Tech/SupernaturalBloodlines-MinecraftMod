package net.ofatech.supernaturalbloodlines.parts.copiedabilities;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.EntityType;
import net.ofatech.supernaturalbloodlines.core.copied.AbilityDef;
import net.ofatech.supernaturalbloodlines.core.copied.CopiedView;
import net.ofatech.supernaturalbloodlines.core.copied.Heuristics;
import net.ofatech.supernaturalbloodlines.core.copied.MobEntry;
import net.ofatech.supernaturalbloodlines.shared.copied.CopiedSaved;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicSaved;

/**
 * What the form a player holds gives them, and the one place that says so. The held form comes from Mimicry's synced view; the table entry (else the
 * heuristic traits of the creature type) is turned into a {@link CopiedView}, which is what the slots, the wheel and the traits read. {@link #refresh} is
 * safe to call at any time and only writes when something changed.
 */
public final class CopiedService {
    private CopiedService() {
    }

    /** The table entry of the held form: its data entry, else only the traits its type states. A race's true form gives nothing here. */
    public static Optional<MobEntry> grantsFor(ServerPlayer p) {
        if (!CopiedConfig.enabled()) {
            return Optional.empty();
        }
        return p.getData(MimicSaved.VIEW).form().flatMap(form -> {
            Optional<MobEntry> entry = AbilityTables.get().entry(form.type());
            if (entry.isPresent()) {
                return entry;
            }
            if (!CopiedConfig.heuristics()) {
                return Optional.empty();
            }
            return BuiltInRegistries.ENTITY_TYPE.getOptional(form.type()).map(CopiedService::guess);
        });
    }

    private static MobEntry guess(EntityType<?> type) {
        return new MobEntry(Heuristics.traits(type.fireImmune(), type.is(EntityTypeTags.AQUATIC), type.is(EntityTypeTags.FALL_DAMAGE_IMMUNE)), List.of());
    }

    /** What the player has now, after the settings. */
    public static CopiedView viewFor(ServerPlayer p) {
        return grantsFor(p).map(e -> new CopiedView(
                CopiedConfig.abilities() ? e.abilities().stream().map(AbilityDef::kind).toList() : List.of(),
                CopiedConfig.traits() ? e.traits() : List.of())).orElse(CopiedView.NONE);
    }

    /** The abilities the player has now, with their numbers. */
    public static List<AbilityDef> abilitiesOf(ServerPlayer p) {
        CopiedView held = p.getData(CopiedSaved.VIEW);
        return grantsFor(p).map(e -> e.abilities().stream().filter(a -> held.has(a.kind())).toList()).orElse(List.of());
    }

    public static Optional<AbilityDef> defOf(ServerPlayer p, String kind) {
        return abilitiesOf(p).stream().filter(a -> a.kind().equals(kind)).findFirst();
    }

    public static void refresh(ServerPlayer p) {
        CopiedView want = viewFor(p);
        if (!want.equals(p.getData(CopiedSaved.VIEW))) {
            p.setData(CopiedSaved.VIEW, want);
        }
        Traits.sync(p, want);
        Toggles.endUnheld(p);
    }
}

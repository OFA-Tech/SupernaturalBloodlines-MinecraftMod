package net.ofatech.supernaturalbloodlines.shared.factionguide;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.TagsUpdatedEvent;

/**
 * The Bestiary of every installed mod: our curated {@link Bestiary#ENTRIES} and an entry made from the registry for every other living creature type
 * ({@link Bestiary#includes}). Built once and kept until the tags change ({@code c:bosses} decides which are bosses). Server and client alike.
 */
public final class BestiaryCatalog {
    private record Data(List<Bestiary.Entry> auto, Set<String> autoIds, Map<String, Bestiary.Entry> byId) {
    }

    private static volatile Data data;

    private BestiaryCatalog() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent e) -> data = null);
    }

    private static Data data() {
        Data d = data;
        if (d == null) {
            List<Bestiary.Entry> auto = new ArrayList<>();
            for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
                String id = BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
                if (Bestiary.includes(id, DefaultAttributes.hasSupplier(type), type.canSummon())) {
                    auto.add(Bestiary.auto(id, type.is(Tags.EntityTypes.BOSSES)));
                }
            }
            Map<String, Bestiary.Entry> byId = new HashMap<>();
            Bestiary.ENTRIES.forEach(e -> byId.put(e.id(), e));
            auto.forEach(e -> byId.put(e.id(), e));
            d = new Data(List.copyOf(auto), Set.copyOf(auto.stream().map(Bestiary.Entry::id).toList()), Map.copyOf(byId));
            data = d;
        }
        return d;
    }

    /** The registry-made entries' type ids: what the tracker and the kill credit look up, one hash lookup per entity. */
    public static Set<String> autoIds() {
        return data().autoIds();
    }

    /** The registry-made entries, one per other mod's creature type. */
    public static List<Bestiary.Entry> auto() {
        return data().auto();
    }

    /** The entry with this id, curated or registry-made; null for none. */
    public static Bestiary.Entry byId(String id) {
        return data().byId().get(id);
    }
}

package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** Who sees which regions (spec 6.4). Pure. */
public final class RegionAccess {
    public enum Access { LIVE, PREVIEW, ABSENT }

    private RegionAccess() {
    }

    /** The regions the player belongs to: their faction's (a hybrid type also has the vampire side) and always Supernatural. */
    public static Set<Region> live(String factionId, boolean hybridType) {
        Set<Region> out = EnumSet.of(Region.SUPERNATURAL);
        if (factionId != null) {
            switch (factionId) {
                case "vampirism:vampire" -> out.add(Region.VAMPIRE);
                case "vampirism:hunter" -> out.add(Region.HUNTER);
                case "werewolves:werewolf" -> out.add(Region.WEREWOLF);
                default -> { }
            }
        }
        if (hybridType) {
            out.add(Region.VAMPIRE);
        }
        return out;
    }

    /** LIVE for a live region of a loaded mod, PREVIEW for another region of a loaded mod when previews are on, else ABSENT. Supernatural is always live. */
    public static Map<Region, Access> of(Set<Region> live, boolean vampirismLoaded, boolean werewolvesLoaded, boolean previews) {
        Map<Region, Access> out = new EnumMap<>(Region.class);
        for (Region r : Region.values()) {
            boolean loaded = switch (r) {
                case VAMPIRE, HUNTER -> vampirismLoaded;
                case WEREWOLF -> werewolvesLoaded;
                case SUPERNATURAL -> true;
            };
            out.put(r, r == Region.SUPERNATURAL ? Access.LIVE : !loaded ? Access.ABSENT : live.contains(r) ? Access.LIVE : previews ? Access.PREVIEW : Access.ABSENT);
        }
        return out;
    }
}

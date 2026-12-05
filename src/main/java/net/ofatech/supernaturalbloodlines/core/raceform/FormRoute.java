package net.ofatech.supernaturalbloodlines.core.raceform;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;

/** How a family reaches its human-like form. */
public sealed interface FormRoute {
    /** The evolved race simply looks human: there is no switch. */
    record Evolution(List<String> races) implements FormRoute {
    }

    /** Human form while the player is in a Bone Golem body. */
    record Possession() implements FormRoute {
    }

    /** Human form while the skill is owned. */
    record Skill(String skillId) implements FormRoute {
    }

    /** Human form once the rite has been performed. */
    record Rite(String riteId) implements FormRoute {
        public String routeId() {
            return "rite:" + riteId;
        }
    }

    record None() implements FormRoute {
    }

    /** @throws IllegalArgumentException when the route is not one of the five kinds or misses its field */
    static FormRoute parse(JsonObject o) {
        String kind = o.has("kind") ? o.get("kind").getAsString() : "";
        return switch (kind) {
            case "evolution" -> {
                List<String> races = new ArrayList<>();
                if (o.has("races")) {
                    for (JsonElement e : o.getAsJsonArray("races")) {
                        races.add(e.getAsString());
                    }
                }
                yield new Evolution(List.copyOf(races));
            }
            case "possession" -> new Possession();
            case "skill" -> new Skill(required(o, "skill", kind));
            case "rite" -> new Rite(required(o, "rite", kind));
            case "none" -> new None();
            default -> throw new IllegalArgumentException("unknown route kind '" + kind + "'");
        };
    }

    private static String required(JsonObject o, String field, String kind) {
        if (!o.has(field) || o.get(field).getAsString().isBlank()) {
            throw new IllegalArgumentException("route '" + kind + "' needs '" + field + "'");
        }
        return o.get(field).getAsString();
    }
}

package net.ofatech.supernaturalbloodlines.shared.hub;

import net.minecraft.network.chat.Component;

/**
 * R609: one real task of Vampirism or Werewolves for the hub's Quests page, read-only (accepting and turning in stay at the task master).
 *
 * @param side     {@code vampirism}, {@code hunter} (Vampirism's hunter faction, since protocol 36) or {@code werewolves}: the page's filter tab
 * @param id       the task's registry id
 * @param title    the task's own title
 * @param status   {@link #AVAILABLE} (offered at a master), {@link #ACCEPTED} (taken, with progress) or {@link #DONE}
 * @param progress the accepted task's requirements met, in the unit of {@code target}
 */
public record RealTask(String side, String id, Component title, int status, int progress, int target) {
    public static final int AVAILABLE = 0;
    public static final int ACCEPTED = 1;
    public static final int DONE = 2;
    /** The most tasks one list carries. */
    public static final int MAX = 80;

    /** The side of a faction's tasks, by faction id: Werewolves' are "werewolves", Vampirism's hunters "hunter", its vampires "vampirism". */
    public static String sideOf(String faction) {
        return faction.startsWith("werewolves:") ? "werewolves"
                : net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalRace.HUNTER_FACTION.equals(faction) ? "hunter" : "vampirism";
    }
}

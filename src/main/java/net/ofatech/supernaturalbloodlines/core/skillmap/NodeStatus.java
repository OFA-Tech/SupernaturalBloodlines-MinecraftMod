package net.ofatech.supernaturalbloodlines.core.skillmap;

import org.jetbrains.annotations.Nullable;

/** What the map draws for a node and why it cannot be bought: the reason is null for OWNED and AVAILABLE. */
public record NodeStatus(NodeState state, @Nullable LockReason reason) {
    public static final NodeStatus OWNED = new NodeStatus(NodeState.OWNED, null);
    public static final NodeStatus AVAILABLE = new NodeStatus(NodeState.AVAILABLE, null);
    public static final NodeStatus PREVIEW = new NodeStatus(NodeState.PREVIEW, LockReason.NOT_YOUR_KIND);

    /** The setting {@code show_accurate_skills} locks this skill (R561). */
    public static final NodeStatus SHOW_LOCKED = new NodeStatus(NodeState.LOCKED, LockReason.SHOW_LOCKED);

    /** A restart sealed this power (R596): it comes back when it is earned again. */
    public static final NodeStatus SEALED = new NodeStatus(NodeState.LOCKED, LockReason.SEALED);

    public static NodeStatus locked(LockReason why) {
        return new NodeStatus(NodeState.LOCKED, why);
    }

    /** Vampirism's {@code ISkillHandler.Result} by name (the only thing the mod-free code knows of it). Unknown names are locked for no reason we can name. */
    public static NodeStatus ofResult(String result) {
        return switch (result) {
            case "OK" -> AVAILABLE;
            case "ALREADY_ENABLED" -> OWNED;
            case "NO_POINTS" -> locked(LockReason.POINTS);
            case "PARENT_NOT_ENABLED" -> locked(LockReason.PARENT);
            case "OTHER_NODE_SKILL" -> locked(LockReason.OTHER_IN_NODE);
            case "LOCKED_BY_OTHER_NODE" -> locked(LockReason.EXCLUSIVE);
            case "LOCKED_BY_PLAYER_STATE" -> locked(LockReason.OBLIVION);
            case "NOT_FOUND" -> locked(LockReason.LORD_LEVEL);
            default -> locked(LockReason.PARENT);
        };
    }
}

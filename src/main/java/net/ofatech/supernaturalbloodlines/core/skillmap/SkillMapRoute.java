package net.ofatech.supernaturalbloodlines.core.skillmap;

/** Where a map unlock goes on the server (spec 8). Pure: the caller says which mods are loaded and whether the node's region is live for the sender. */
public final class SkillMapRoute {
    public enum Route { OURS, FOREIGN, REFUSE_UNKNOWN, REFUSE_NO_MOD, REFUSE_NOT_LIVE }

    private static final int MAX_ID = 96;

    private SkillMapRoute() {
    }

    public static Route route(String nodeId, boolean vampirismLoaded, boolean werewolvesLoaded, boolean regionLive) {
        if (nodeId == null || nodeId.isBlank() || nodeId.length() > MAX_ID) {
            return Route.REFUSE_UNKNOWN;
        }
        if (nodeId.startsWith("S-") && nodeId.length() > 2 && nodeId.indexOf('#') < 0) {
            return Route.OURS;
        }
        Region region = NodeIds.regionOf(nodeId);
        if (region == null || region == Region.SUPERNATURAL || NodeIds.skillOf(nodeId).isEmpty()) {
            return Route.REFUSE_UNKNOWN;
        }
        boolean loaded = region == Region.WEREWOLF ? werewolvesLoaded : vampirismLoaded;
        if (!loaded) {
            return Route.REFUSE_NO_MOD;
        }
        return regionLive ? Route.FOREIGN : Route.REFUSE_NOT_LIVE;
    }
}

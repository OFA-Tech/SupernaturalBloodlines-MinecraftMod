package net.ofatech.supernaturalbloodlines.core.appearance;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** The last skin seen on each player, so a changed one (SkinRestorer's {@code /skin}, a skin server) can be told apart from the first sighting. Pure. */
public final class SkinChanges {
    private final Map<UUID, String> last = new ConcurrentHashMap<>();

    /** Records the skin now on the player; true when it differs from the last one seen (never on the first sighting). */
    public boolean changed(UUID player, String skin) {
        String before = last.put(player, skin);
        return before != null && !before.equals(skin);
    }

    /** Forgets a player (left the level) or everyone (null: logged out). */
    public void forget(UUID player) {
        if (player == null) {
            last.clear();
        } else {
            last.remove(player);
        }
    }

    public int size() {
        return last.size();
    }
}

package net.ofatech.supernaturalbloodlines.parts.supernatural.client.skillmap;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.PacketDistributor;
import net.ofatech.supernaturalbloodlines.core.skillmap.Credits;
import net.ofatech.supernaturalbloodlines.core.skillmap.ForeignData;
import net.ofatech.supernaturalbloodlines.core.skillmap.LockReason;
import net.ofatech.supernaturalbloodlines.core.skillmap.MapBuilder;
import net.ofatech.supernaturalbloodlines.core.skillmap.MapNode;
import net.ofatech.supernaturalbloodlines.core.skillmap.MapSearch;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeState;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeStatus;
import net.ofatech.supernaturalbloodlines.core.skillmap.Region;
import net.ofatech.supernaturalbloodlines.core.skillmap.RegionAccess;
import net.ofatech.supernaturalbloodlines.parts.supernatural.SupernaturalConfig;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubView;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.skillmap.vampirism.ForeignSource;
import net.ofatech.supernaturalbloodlines.parts.supernatural.net.SkillMapUnlockPayload;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * What the map shows, read from the player's own synced data, shared by the full screen and the hub's embedded map (one model, one renderer, R530): the built map, the
 * chosen node, the search text. Rebuilt about twice a second and at once after an unlock. The server decides every unlock ({@link SkillMapUnlockPayload}).
 * Foreign nodes are read in {@code client.skillmap.vampirism} only after {@code isLoaded("vampirism")}.
 */
final class MapModel {
    private static final Logger LOG = LogUtils.getLogger();
    private static final long STALE_MS = 500;
    private static final MapModel SHARED = new MapModel();

    private MapBuilder.Built built;
    private long builtAt;
    private boolean warned;
    private boolean reported;
    @Nullable
    private String selected;
    private String query = "";

    static MapModel shared() {
        return SHARED;
    }

    @Nullable
    MapBuilder.Built built() {
        return built;
    }

    @Nullable
    String selected() {
        return selected;
    }

    void select(@Nullable String id) {
        selected = id;
    }

    String query() {
        return query;
    }

    void query(String q) {
        query = q == null ? "" : q;
    }

    /** Builds the map if it is stale (or {@code force}); false when it cannot be built (no player, or a read that failed). */
    boolean refresh(boolean force) {
        long now = System.currentTimeMillis();
        if (!force && built != null && now - builtAt < STALE_MS) {
            return true;
        }
        Player p = Minecraft.getInstance().player;
        if (p == null) {
            return built != null;
        }
        try {
            ForeignData foreign = null;
            boolean vamp = ModList.get().isLoaded("vampirism");
            if (vamp) {
                try {
                    foreign = ForeignSource.read(p);
                } catch (RuntimeException | LinkageError e) {
                    if (!warned) {
                        warned = true;
                        LOG.warn("The skill map could not read Vampirism's skills; it shows ours only", e);
                    }
                }
            }
            built = MapBuilder.build(OursSource.read(p, HubView.of(p)), foreign, vamp, ModList.get().isLoaded("werewolves"), SupernaturalConfig.skillMapPreviews());
            builtAt = now;
            if (built.problem() != null && !warned) {
                warned = true;
                LOG.warn("Skill map: {}", built.problem());
            }
            if (!reported) {
                reported = true;
                NodeIcons.report(built.graph().nodes());
            }
        } catch (RuntimeException | LinkageError ex) {
            if (!warned) {
                warned = true;
                LOG.warn("Skill map: could not read the player's skills", ex);
            }
            return built != null;
        }
        return built != null;
    }

    NodeStatus statusOf(MapNode n) {
        NodeStatus s = built == null ? null : built.status().get(n.id());
        return s == null ? NodeStatus.locked(LockReason.PARENT) : s;
    }

    RegionAccess.Access accessOf(Region r) {
        return built == null ? RegionAccess.Access.ABSENT : built.access().get(r);
    }

    boolean matches(MapNode n) {
        return MapSearch.matches(query, n.title(), n.description(), n.source().name(), n.region().name());
    }

    @Nullable
    MapNode selectedNode() {
        if (selected == null || built == null) {
            return null;
        }
        return built.graph().nodes().stream().filter(n -> n.id().equals(selected)).findFirst().orElse(null);
    }

    boolean unlockable(MapNode n) {
        return statusOf(n).state() == NodeState.AVAILABLE && accessOf(n.region()) == RegionAccess.Access.LIVE;
    }

    /** Asks the server to unlock the chosen node (it re-checks everything), and looks again soon. */
    void unlockSelected() {
        MapNode n = selectedNode();
        if (n != null && unlockable(n)) {
            PacketDistributor.sendToServer(new SkillMapUnlockPayload(n.id()));
            builtAt = 0; // the server's answer arrives within a tick or two: look again at the next frame
        }
    }

    String creditsLine() {
        return built == null ? "" : Credits.line(built.credits(), k -> Component.translatable(SkillMapScreen.KEY + "kind." + k.name().toLowerCase(java.util.Locale.ROOT)).getString());
    }

    /** The region of the player's current faction (the faction whose reset the map offers), or null. */
    @Nullable
    Region ownRegion() {
        String f = built == null ? null : built.resetFactionId();
        if (f == null) {
            return null;
        }
        return switch (f) {
            case "vampirism:vampire" -> Region.VAMPIRE;
            case "vampirism:hunter" -> Region.HUNTER;
            case "werewolves:werewolf" -> Region.WEREWOLF;
            default -> null;
        };
    }

    /** The region the camera opens on: the one asked for if it is live, else the player's faction's, else the first other live arm, else Supernatural. */
    Region homeRegion(@Nullable Region asked) {
        if (built == null) {
            return Region.SUPERNATURAL;
        }
        if (asked != null && accessOf(asked) == RegionAccess.Access.LIVE) {
            return asked;
        }
        Region own = ownRegion();
        if (own != null && accessOf(own) == RegionAccess.Access.LIVE) {
            return own;
        }
        for (Region r : new Region[] {Region.VAMPIRE, Region.WEREWOLF, Region.HUNTER}) {
            if (accessOf(r) == RegionAccess.Access.LIVE) {
                return r;
            }
        }
        return Region.SUPERNATURAL;
    }
}

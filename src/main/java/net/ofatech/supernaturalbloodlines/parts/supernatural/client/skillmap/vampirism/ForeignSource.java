package net.ofatech.supernaturalbloodlines.parts.supernatural.client.skillmap.vampirism;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.factions.ISkillTree;
import de.teamlapen.vampirism.api.entity.player.IFactionPlayer;
import de.teamlapen.vampirism.api.entity.player.skills.IActionSkill;
import de.teamlapen.vampirism.api.entity.player.skills.ISkill;
import de.teamlapen.vampirism.api.entity.player.skills.ISkillHandler;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.ofatech.supernaturalbloodlines.core.skillmap.ForeignData;
import net.ofatech.supernaturalbloodlines.core.skillmap.MapNode;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeIds;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeKind;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeState;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeStatus;
import net.ofatech.supernaturalbloodlines.core.skillmap.PointKind;
import net.ofatech.supernaturalbloodlines.core.skillmap.Region;
import net.ofatech.supernaturalbloodlines.core.skillmap.RegionAccess;
import net.ofatech.supernaturalbloodlines.core.skillmap.ShapeNode;
import net.ofatech.supernaturalbloodlines.core.skillmap.ShowLocks;
import net.ofatech.supernaturalbloodlines.parts.supernatural.showaccurate.ShowAccurateSkills;
import net.ofatech.supernaturalbloodlines.parts.supernatural.skillmap.ForeignShapes;
import net.ofatech.supernaturalbloodlines.parts.supernatural.vampireside.VampireSide;

/**
 * Vampirism's and Werewolves' skills for the map (client reads): the nodes from the skill trees, the state of each for this player from that mod's own skill handler
 * ({@code canSkillBeEnabled}, nothing computed here), and the credits from the same handlers. The handler of a region is the current faction player's when it is that
 * faction, or the {@code VampirePlayer} for a hybrid type's vampire side. Linked to Vampirism: reached only after {@code isLoaded("vampirism")}.
 */
public final class ForeignSource {
    private ForeignSource() {
    }

    /** For tests: makes the shape reads fail like a changed Vampirism would. */
    public static void failShapesForTest(boolean fail) {
        ForeignShapes.failForTest = fail;
    }

    static Region regionOf(String factionId) {
        return switch (factionId) {
            case "vampirism:vampire" -> Region.VAMPIRE;
            case "vampirism:hunter" -> Region.HUNTER;
            case "werewolves:werewolf" -> Region.WEREWOLF;
            default -> null;
        };
    }

    private static PointKind kindOf(Region r) {
        return PointKind.valueOf(r.name());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static ForeignData read(Player p) {
        var handlerOfPlayer = VampirismAPI.factionPlayerHandler(p);
        var currentFaction = handlerOfPlayer.getCurrentFaction();
        String currentId = currentFaction == null ? null : currentFaction.getID().toString();
        boolean hybrid = VampireSide.eligible(p);
        Set<Region> live = RegionAccess.live(currentId, hybrid);

        Map<Region, ISkillHandler> handlers = new EnumMap<>(Region.class);
        if (currentId != null) {
            Region own = regionOf(currentId);
            IFactionPlayer<?> fp = handlerOfPlayer.getCurrentFactionPlayer().orElse(null);
            if (own != null && fp != null) {
                handlers.put(own, fp.getSkillHandler());
            }
        }
        if (hybrid) {
            handlers.put(Region.VAMPIRE, VampirismAPI.vampirePlayer(p).getSkillHandler());
        }

        Map<Region, ShapeNode> level = new EnumMap<>(Region.class);
        Map<Region, ShapeNode> lord = new EnumMap<>(Region.class);
        List<MapNode> nodes = new ArrayList<>();
        Map<String, NodeStatus> status = new LinkedHashMap<>();
        String problem = null;
        var trees = p.level().registryAccess().registryOrThrow(VampirismRegistries.Keys.SKILL_TREE);
        for (var entry : trees.entrySet()) {
            ResourceKey<ISkillTree> key = entry.getKey();
            Region region = regionOf(entry.getValue().faction().getID().toString());
            if (region == null) {
                continue;
            }
            boolean isLord = key.location().getPath().endsWith("lord");
            Holder<ISkillTree> holder = trees.getHolderOrThrow(key);
            ShapeNode shape = ForeignShapes.read(p.level(), holder);
            if (shape == null) {
                problem = "Vampirism's skill tree shape could not be read; skills are listed without paths";
                shape = flat(region, isLord);
            }
            ShapeNode qualified = NodeIds.qualify(shape, region);
            (isLord ? lord : level).put(region, qualified);
            walk(qualified, null, List.of(), region, isLord, handlers.get(region), nodes, status);
        }
        // a restart sealed these (R596): drawn locked, "Sealed: earn it again"
        for (var e : status.entrySet()) {
            if (e.getValue().state() != NodeState.OWNED && net.ofatech.supernaturalbloodlines.core.restart.SealedAccess.sealed(p,
                    net.ofatech.supernaturalbloodlines.core.restart.Sealed.FACTION, NodeIds.skillOf(e.getKey()))) {
                e.setValue(NodeStatus.SEALED);
            }
        }
        Map<PointKind, Integer> credits = new EnumMap<>(PointKind.class);
        handlers.forEach((r, h) -> credits.put(kindOf(r), h.getLeftSkillPoints()));
        return new ForeignData(nodes, level, lord, status, credits, live, currentId, problem);
    }

    /** A tree whose shape is unknown: its skills as one row under an empty root, no paths. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static ShapeNode flat(Region region, boolean lord) {
        List<ShapeNode> kids = new ArrayList<>();
        for (var entry : VampirismRegistries.SKILL.get().entrySet()) {
            ISkill<?> skill = entry.getValue();
            if (skill.getFaction().filter(f -> region == regionOf(f.getID().toString())).isPresent() && lord == isLordSkill(entry.getKey().location())) {
                String id = entry.getKey().location().toString();
                kids.add(new ShapeNode(id, List.of(id), List.of()));
            }
        }
        return new ShapeNode("flat:" + region + (lord ? ":lord" : ""), List.of(), kids);
    }

    private static boolean isLordSkill(ResourceLocation id) {
        return id.getPath().startsWith("lord") || id.getPath().endsWith("_lord");
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static String actionId(ISkill skill) {
        if (skill instanceof IActionSkill a) {
            ResourceLocation id = VampirismRegistries.ACTION.get().getKey(a.action());
            return id == null ? null : id.toString();
        }
        return null;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void walk(ShapeNode n, ShapeNode parent, List<ShapeNode> above, Region region, boolean lord, ISkillHandler handler, List<MapNode> nodes, Map<String, NodeStatus> status) {
        List<ShapeNode> path = new ArrayList<>(above);
        path.add(n);
        for (String nodeId : n.skills()) {
            ISkill skill = VampirismRegistries.SKILL.get().get(ResourceLocation.parse(NodeIds.skillOf(nodeId)));
            if (skill == null) {
                continue;
            }
            nodes.add(new MapNode(nodeId, region == Region.WEREWOLF ? MapNode.Source.WEREWOLVES : MapNode.Source.VAMPIRISM, region, kindOf(region), skill.getSkillPointCost(),
                    parent == null ? List.of() : parent.skills(), n.skills().size() > 1 ? n.id() + "#" + region.name().toLowerCase() : null,
                    skill instanceof IActionSkill ? NodeKind.ACTION : NodeKind.PASSIVE, lord, skill.getName().getString(), skill.getDescription() == null ? "" : skill.getDescription().getString(), actionId(skill)));
            if (handler != null) {
                // R561-R562: the same adjustment the server's unlock route makes, so the map never offers what the server refuses (nor the other way round)
                NodeStatus st = NodeStatus.ofResult(ShowAccurateSkills.adjust(handler, skill, handler.canSkillBeEnabled(skill).name(), () -> path));
                if (st.state() != NodeState.OWNED && ShowLocks.skillLocked(NodeIds.skillOf(nodeId))) {
                    st = NodeStatus.SHOW_LOCKED;
                }

                status.put(nodeId, st);
            }
        }
        for (ShapeNode c : n.children()) {
            walk(c, n, path, region, lord, handler, nodes, status);
        }
    }
}

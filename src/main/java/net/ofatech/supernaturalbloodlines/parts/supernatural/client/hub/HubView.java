package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import net.ofatech.supernaturalbloodlines.shared.hub.HubPage;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.factions.IPlayableFaction;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.supernatural.VampireSideRules;
import net.ofatech.supernaturalbloodlines.parts.supernatural.vampireside.VampireSide;
import net.ofatech.supernaturalbloodlines.core.supernatural.LadderTable;
import net.ofatech.supernaturalbloodlines.core.supernatural.SkillTable;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalAccess;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalRace;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalState;
import net.ofatech.supernaturalbloodlines.parts.supernatural.net.HubSnapshotPayload;
import net.ofatech.supernaturalbloodlines.shared.supernatural.PlayerRaces;

/**
 * Everything a frame of the hub reads, from the client's synced copies only. Rebuilt every frame, so a sync shows at once.
 *
 * @param real the player's real Vampirism and Werewolves tasks (R609), read-only rows for the Quests page
 */
public record HubView(Player player, BloodlineState bloodline, SupernaturalState state, List<SupernaturalRace> races,
                      List<HubModel.LadderView> ladders, SkillTable skills, HubSnapshotPayload snapshot, HubPage.Context context, List<HubModel.TaskRow> real) {

    public HubView(Player player, BloodlineState bloodline, SupernaturalState state, List<SupernaturalRace> races, List<HubModel.LadderView> ladders, SkillTable skills,
                   HubSnapshotPayload snapshot, HubPage.Context context) {
        this(player, bloodline, state, races, ladders, skills, snapshot, context, List.of());
    }

    public static HubView of(Player p) {
        BloodlineState b = BloodlineAccess.get(p);
        SupernaturalState s = SupernaturalAccess.get(p);
        List<SupernaturalRace> races = PlayerRaces.of(p);
        HubSnapshotPayload snap = HubClient.snapshot();
        HubPage.Context c = new HubPage.Context(races.get(0), races.size() > 1 ? Optional.of(races.get(1)) : Optional.empty(),
                ModList.get().isLoaded("werewolves"), ModList.get().isLoaded("enchanted"),
                net.ofatech.supernaturalbloodlines.shared.hud.LoadoutAccess.available());
        c = c.withOp(p.hasPermissions(2)).withPack(!snap.pack().isEmpty() || net.ofatech.supernaturalbloodlines.parts.supernatural.client.GroupClient.view().hasGroup()
                || net.ofatech.supernaturalbloodlines.parts.supernatural.client.GroupClient.view().viewerRank() == net.ofatech.supernaturalbloodlines.core.group.GroupView.LEADER);
        HubView view = new HubView(p, b, s, races, HubModel.ladders(LadderTable.clientCopy(), s, races, levels(p)), SkillTable.clientCopy(), snap, c,
                HubModel.real(net.ofatech.supernaturalbloodlines.parts.supernatural.client.TaskListClient.tasks()));
        java.util.function.UnaryOperator<HubView> dev = HubDev.view();
        return dev == null ? view : dev.apply(view);
    }

    /** The level of the current faction, from Vampirism's synced client data (Werewolves too: it uses Vampirism's faction API). */
    static Map<String, Integer> levels(Player p) {
        if (!ModList.get().isLoaded("vampirism")) {
            return Map.of();
        }
        var h = VampirismAPI.factionPlayerHandler(p);
        IPlayableFaction<?> f = h.getCurrentFaction();
        Map<String, Integer> out = new java.util.HashMap<>();
        if (f != null) {
            out.put(f.getID().toString(), h.getCurrentLevel());
        }
        if (VampireSide.eligible(p)) { // R612: a hybrid type's vampire side and the vampire tasks it finished, read like a level
            out.put(VampireSideRules.SIDE_LEVEL_ID, VampireSide.level(p));
            out.put(VampireSideRules.TASKS_DONE_ID, p.getData(ModAttachments.VAMPIRE_TASK_POINTS));
        }
        return out;
    }

    public boolean ghoul() {
        return races.get(0) == SupernaturalRace.GHOUL;
    }
}

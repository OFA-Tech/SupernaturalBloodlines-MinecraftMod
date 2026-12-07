package net.ofatech.supernaturalbloodlines.parts.supernatural.skillmap;

import java.util.Locale;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeIds;
import net.ofatech.supernaturalbloodlines.core.skillmap.Region;
import net.ofatech.supernaturalbloodlines.core.skillmap.SkillMapRoute;
import net.ofatech.supernaturalbloodlines.core.supernatural.SkillRules;
import net.ofatech.supernaturalbloodlines.parts.supernatural.skill.ModSkillService;
import net.ofatech.supernaturalbloodlines.parts.supernatural.skill.SkillService;

/**
 * The server end of the skill map's Unlock button. One of our skills is bought by {@link SkillService} (our rules); a Vampirism or Werewolves skill is unlocked by
 * that mod's own skill handler through {@link ModSkillService#unlockAny}: this class never writes another mod's save and computes no cost. A refusal comes back as
 * a message to the player and as a lower-case reason; null means it worked.
 */
public final class SkillMapService {
    private SkillMapService() {
    }

    public static String unlock(ServerPlayer p, String nodeId) {
        boolean vamp = ModList.get().isLoaded("vampirism");
        boolean wolves = ModList.get().isLoaded("werewolves");
        Region region = NodeIds.regionOf(nodeId == null ? "" : nodeId);
        boolean live = region != null && vamp && liveRegions(p).contains(region);
        return switch (SkillMapRoute.route(nodeId, vamp, wolves, live)) {
            case OURS -> {
                SkillRules.BuyResult r = SkillService.buy(p, nodeId);
                yield r.ok() ? null : r.refusal().name().toLowerCase(Locale.ROOT);
            }
            case FOREIGN -> ModSkillService.unlockAny(p, NodeIds.skillOf(nodeId)).reason();
            case REFUSE_UNKNOWN -> refuse(p, "unknown_node");
            case REFUSE_NO_MOD -> refuse(p, "no_mod");
            case REFUSE_NOT_LIVE -> refuse(p, "not_your_region");
        };
    }

    /** The regions this player belongs to, as the map draws them live. */
    public static Set<Region> liveRegions(ServerPlayer p) {
        return ModList.get().isLoaded("vampirism") ? ModSkillService.liveRegions(p) : Set.of(Region.SUPERNATURAL);
    }

    private static String refuse(ServerPlayer p, String reason) {
        p.sendSystemMessage(Component.translatable("supernaturalbloodlines.skillmap.refuse." + reason));
        return reason;
    }
}

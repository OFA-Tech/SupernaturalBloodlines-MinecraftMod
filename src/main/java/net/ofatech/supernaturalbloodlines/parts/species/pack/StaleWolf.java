package net.ofatech.supernaturalbloodlines.parts.species.pack;

import java.util.Set;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BaseFaction;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineEvent;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.WolfRankRules;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesContext;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.VampirismSupernatural;

/**
 * The pack rank of someone who is no werewolf: wiped when they leave the werewolves (see {@link SparkHandler}) and, for a save that still holds one, a
 * tick after login. A True Alpha keeps theirs, dormant. Touched only behind {@code ModList.isLoaded("werewolves")}: without the mod nobody is a werewolf and
 * every rank would look stale.
 */
public final class StaleWolf {
    private StaleWolf() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && !p.level().isClientSide) {
                // a tick later, like the lineage backfill: the faction is read once Vampirism has attached it
                p.server.tell(new TickTask(p.server.getTickCount(), () -> clear(p)));
            }
        });
    }

    /** Applies the rules of leaving the werewolves to a leftover wolf layer; true when there was one. */
    public static boolean clear(ServerPlayer p) {
        BloodlineState s = BloodlineAccess.get(p);
        if (p.level().isClientSide || !WolfRankRules.stale(s.wolf(), s.species(), VampirismSupernatural.isWerewolf(p))) {
            return false;
        }
        // the rank skills this mod granted are tracked in the wolf layer: they stay listed until the skill sync takes them back
        Set<String> granted = s.wolf().grantedSkills();
        BloodlineAccess.applyEvent(p, BloodlineEvent.LEFT_BASE_FACTION, SpeciesContext.of(p, BaseFaction.WEREWOLF, p.level().getGameTime(), null));
        BloodlineState cleared = BloodlineAccess.get(p);
        if (!granted.isEmpty() && cleared.wolf().grantedSkills().isEmpty()) {
            BloodlineAccess.set(p, cleared.toBuilder().wolf(cleared.wolf().toBuilder().grantedSkills(granted).build()).build());
        }
        PackLeader.refresh(p);
        return true;
    }
}

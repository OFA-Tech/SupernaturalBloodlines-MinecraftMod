package net.ofatech.supernaturalbloodlines.restart;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.factions.IFactionPlayerHandler;
import de.teamlapen.vampirism.api.entity.factions.IPlayableFaction;
import de.teamlapen.vampirism.api.entity.player.IFactionPlayer;
import de.teamlapen.vampirism.api.entity.player.skills.ISkill;
import de.teamlapen.vampirism.api.entity.player.skills.ISkillHandler;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineEvent;
import net.ofatech.supernaturalbloodlines.core.bloodline.Outcome;
import net.ofatech.supernaturalbloodlines.core.restart.Scope;
import net.ofatech.supernaturalbloodlines.core.restart.Sealed;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalAccess;
import net.ofatech.supernaturalbloodlines.parts.species.OutcomeExecutor;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesContext;

/**
 * Vampirism and Werewolves (a Werewolves faction is a Vampirism faction): the faction and its level to none with the earned skills disabled through the faction's own
 * skill handler (which gives the points back), and, for the supernatural scope, our species back to human through the rules' own event and {@link OutcomeExecutor}.
 * Linked to Vampirism: installed only after {@code isLoaded("vampirism")}.
 */
final class VampirismSystem implements RestartSystem {
    /** A faction or a level change may bring a skill back; looked at on the next tick. */
    static void listen() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((de.teamlapen.vampirism.api.event.PlayerFactionEvent e) -> {
            if (e.getPlayer().asEntity() instanceof ServerPlayer sp) {
                Restart.mark(sp);
            }
        });
    }

    @Override
    public List<Sealed> seal(ServerPlayer p, Scope scope) {
        List<Sealed> out = new ArrayList<>();
        if (!scope.includes(Scope.VAMPIRISM)) {
            return out;
        }
        IFactionPlayerHandler h = VampirismAPI.factionPlayerHandler(p);
        IPlayableFaction<?> f = h.getCurrentFaction();
        IFactionPlayer<?> fp = h.getCurrentFactionPlayer().orElse(null);
        if (f == null || fp == null) {
            return out;
        }
        int level = h.getCurrentLevel();
        var ours = SupernaturalAccess.get(p).vampirismGranted();
        for (ISkill<?> skill : VampirismRegistries.SKILL.get()) {
            ResourceLocation id = VampirismRegistries.SKILL.get().getKey(skill);
            // a root or a free skill is not earned; one our own hub skill enabled comes and goes with that hub skill
            if (id != null && skill.getSkillPointCost() > 0 && fp.getSkillHandler().isSkillEnabled(skill) && !ours.contains(id.toString())) {
                out.add(new Sealed(Sealed.FACTION, id.toString(), f.getID().toString(), level, false, -1, 0, ""));
            }
        }
        return out;
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void reset(ServerPlayer p, Scope scope, Report report) {
        IFactionPlayerHandler h = VampirismAPI.factionPlayerHandler(p);
        if (scope.includes(Scope.VAMPIRISM) && h.getCurrentFaction() != null) {
            IFactionPlayer<?> fp = h.getCurrentFactionPlayer().orElse(null);
            if (fp != null) {
                ISkillHandler handler = fp.getSkillHandler();
                for (ISkill<?> skill : VampirismRegistries.SKILL.get()) {
                    if (skill.getSkillPointCost() > 0 && handler.isSkillEnabled(skill)) {
                        handler.disableSkill(skill);
                    }
                }
            }
            h.leaveFaction(false);
            report.did("faction");
        }
        if (scope.includes(Scope.SUPERNATURAL) && EnabledParts.isEnabled("species")) {
            Outcome out = BloodlineAccess.applyEvent(p, BloodlineEvent.DRANK_THE_CURE, SpeciesContext.of(p, null).withHumanLike(true).withMaxOriginals(0).withMaxFive(1000));
            if (out.refused()) {
                SupernaturalBloodlines.LOGGER.warn("Restart: the species of {} did not go back to human: {}", p.getGameProfile().getName(), out.refusalKey());
            } else {
                // the faction actions of the cure (leave the faction) are the vampirism scope's: with it not asked for, the faction stays
                if (scope.includes(Scope.VAMPIRISM)) {
                    OutcomeExecutor.run(p, out);
                }
                report.did("species");
            }
        }
    }

    @Override
    public void facts(ServerPlayer p, Facts f) {
        IFactionPlayerHandler h = VampirismAPI.factionPlayerHandler(p);
        IPlayableFaction<?> cur = h.getCurrentFaction();
        if (cur != null) {
            f.factionId = cur.getID().toString();
            f.factionLevel = h.getCurrentLevel();
        }
    }

    @Override
    public boolean handles(String system) {
        return Sealed.FACTION.equals(system);
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public boolean restore(ServerPlayer p, Sealed s) {
        IFactionPlayerHandler h = VampirismAPI.factionPlayerHandler(p);
        ISkill skill = VampirismRegistries.SKILL.get().getOptional(ResourceLocation.parse(s.id())).orElse(null);
        if (skill == null) {
            return true; // the skill no longer exists: nothing to bring back
        }
        IFactionPlayer<?> fp = h.getCurrentFactionPlayer().orElse(null);
        if (fp == null || !fp.getFaction().getID().toString().equals(s.faction())) {
            return false;
        }
        ISkillHandler handler = fp.getSkillHandler();
        if (!handler.isSkillEnabled(skill)) {
            handler.enableSkill(skill, true); // free: it was paid for
        }
        return handler.isSkillEnabled(skill);
    }
}

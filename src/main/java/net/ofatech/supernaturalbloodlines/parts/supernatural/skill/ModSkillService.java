package net.ofatech.supernaturalbloodlines.parts.supernatural.skill;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.player.IFactionPlayer;
import de.teamlapen.vampirism.api.entity.player.skills.ISkill;
import de.teamlapen.vampirism.api.entity.player.skills.ISkillHandler;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.core.skillmap.ShowLocks;
import net.ofatech.supernaturalbloodlines.parts.supernatural.showaccurate.ShowAccurateSkills;
import net.ofatech.supernaturalbloodlines.shared.vampirism.Ghouls;

/**
 * Unlocking a Vampirism or Werewolves skill from the hub: no rules of ours, only the mod's own. The skill is looked up in Vampirism's
 * skill registry (Werewolves registers its skills there too), must belong to the player's current faction, and the faction player's
 * {@link ISkillHandler} decides: {@code canSkillBeEnabled} (points, parents, exclusions, locks) and then {@code enableSkill}, which
 * spends that mod's points. The handler marks itself dirty and Vampirism syncs it to the client. A Ghoul unlocks nothing.
 */
public final class ModSkillService {
    /** @param reason the lower-case reason of a refusal (it is the last part of the lang key), null when unlocked */
    public record Outcome(String reason) {
        public boolean ok() {
            return reason == null;
        }
    }

    private ModSkillService() {
    }

    /** Never throws for bad input: a refusal comes back as a message to the player and in the result. */
    public static Outcome unlock(ServerPlayer p, String skillId) {
        // the payload is registered for Tensura-only installs too; only a modified client sends it there
        return ModList.get().isLoaded("vampirism") ? unlockSkill(p, skillId) : refused(p, "no_vampirism");
    }

    /**
     * The skill map's unlock (R526): a vampire skill from a player whose current faction is not the vampires goes to their {@code VampirePlayer} handler
     * ({@link net.ofatech.supernaturalbloodlines.parts.supernatural.vampireside.VampireSide#unlock}, a hybrid type's vampire side); every other skill is {@link #unlock}.
     */
    public static Outcome unlockAny(ServerPlayer p, String skillId) {
        if (!ModList.get().isLoaded("vampirism")) {
            return refused(p, "no_vampirism");
        }
        ResourceLocation id = ResourceLocation.tryParse(skillId);
        if (id != null && !Ghouls.isGhoul(p) && net.ofatech.supernaturalbloodlines.parts.supernatural.vampireside.VampireSide.claims(p, id)) {
            return new Outcome(net.ofatech.supernaturalbloodlines.parts.supernatural.vampireside.VampireSide.unlock(p, id).reason());
        }
        return unlockSkill(p, skillId);
    }

    /** The map regions this player belongs to: their faction's, the vampire side of a hybrid type, and always Supernatural. Needs Vampirism. */
    public static java.util.Set<net.ofatech.supernaturalbloodlines.core.skillmap.Region> liveRegions(ServerPlayer p) {
        var faction = VampirismAPI.factionPlayerHandler(p).getCurrentFaction();
        return net.ofatech.supernaturalbloodlines.core.skillmap.RegionAccess.live(faction == null ? null : faction.getID().toString(),
                net.ofatech.supernaturalbloodlines.parts.supernatural.vampireside.VampireSide.eligible(p));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Outcome unlockSkill(ServerPlayer p, String skillId) {
        Outcome refused = check(p, skillId);
        if (refused != null) {
            return refused(p, refused.reason());
        }
        ISkill skill = VampirismRegistries.SKILL.get().get(ResourceLocation.parse(skillId));
        IFactionPlayer<?> fp = VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().orElseThrow();
        ISkillHandler handler = fp.getSkillHandler();
        // R562: with show_accurate_skills on, a parent that is only locked skills does not block (the mod's answer is the one used otherwise)
        String result = ShowAccurateSkills.adjust(handler, skill, handler.canSkillBeEnabled(skill).name(), () -> ShowAccurateSkills.pathOf(p.level(), handler, skillId));
        if (!"OK".equals(result)) {
            return refused(p, result.toLowerCase(Locale.ROOT));
        }
        handler.enableSkill(skill);
        p.sendSystemMessage(Component.translatable("supernaturalbloodlines.supernatural.modskill.unlocked", skill.getName()));
        return new Outcome(null);
    }

    /** Everything that is ours to refuse; null when the mod's handler should be asked. */
    private static Outcome check(ServerPlayer p, String skillId) {
        if (Ghouls.isGhoul(p)) {
            return new Outcome("ghoul");
        }
        ResourceLocation id = ResourceLocation.tryParse(skillId);
        ISkill<?> skill = id == null ? null : VampirismRegistries.SKILL.get().getOptional(id).orElse(null);
        if (skill == null) {
            return new Outcome("unknown_skill");
        }
        if (ShowLocks.skillLocked(skillId)) { // R561: refused here, through the same route as every other refusal
            return new Outcome("show_locked");
        }
        if (net.ofatech.supernaturalbloodlines.core.restart.SealedAccess.sealed(p, net.ofatech.supernaturalbloodlines.core.restart.Sealed.FACTION, skillId)) {
            return new Outcome("sealed"); // R596: a restart sealed it; it comes back at its level, not by being bought
        }
        IFactionPlayer<?> fp = VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().orElse(null);
        if (fp == null) {
            return new Outcome("no_faction");
        }
        if (skill.getFaction().filter(f -> f != fp.getFaction()).isPresent()) {
            return new Outcome("wrong_faction");
        }
        return null;
    }

    private static Outcome refused(ServerPlayer p, String reason) {
        p.sendSystemMessage(Component.translatable("supernaturalbloodlines.supernatural.modskill.refuse." + reason));
        return new Outcome(reason);
    }
}
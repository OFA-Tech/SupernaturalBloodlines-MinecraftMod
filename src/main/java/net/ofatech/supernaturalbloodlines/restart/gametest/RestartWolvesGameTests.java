package net.ofatech.supernaturalbloodlines.restart.gametest;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.player.skills.ISkill;
import de.teamlapen.vampirism.api.entity.player.skills.ISkillHandler;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.restart.Scope;
import net.ofatech.supernaturalbloodlines.core.restart.Sealed;
import net.ofatech.supernaturalbloodlines.core.restart.SealedAccess;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.werewolves.WerewolfFaction;
import net.ofatech.supernaturalbloodlines.restart.Restart;

/** The Werewolves side: its faction is a Vampirism faction, its skills are sealed and come back the same way. */
@PrefixGameTestTemplate(false)
public final class RestartWolvesGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private RestartWolvesGameTests() {
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static ISkillHandler handler(ServerPlayer p) {
        return VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().orElseThrow().getSkillHandler();
    }

    /** A werewolf skill with a price. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static ISkill wolfSkill() {
        for (ISkill<?> s : VampirismRegistries.SKILL.get()) {
            if (s.getSkillPointCost() > 0 && s.getFaction().filter(f -> f == WerewolfFaction.faction()).isPresent()) {
                return s;
            }
        }
        throw new IllegalStateException("no werewolf skill with a price");
    }

    @GameTest(template = "empty", templateNamespace = NS)
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void aWerewolfSkillIsSealedAndComesBackAtTheRecordedLevel(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        var h = VampirismAPI.factionPlayerHandler(p);
        helper.assertTrue(h.setFactionAndLevel(WerewolfFaction.faction(), 6), "could not become a werewolf");
        ISkill skill = wolfSkill();
        ResourceLocation id = VampirismRegistries.SKILL.get().getKey(skill);
        handler(p).enableSkill(skill, true);
        helper.assertTrue(handler(p).isSkillEnabled(skill), "setup: the skill is not enabled");
        Restart.run(p, Scope.VAMPIRISM);
        helper.assertTrue(h.getCurrentFaction() == null && SealedAccess.get(p).has(Sealed.FACTION, id.toString()), "not left or not sealed: " + SealedAccess.get(p));
        helper.assertTrue(h.setFactionAndLevel(WerewolfFaction.faction(), 3), "could not rejoin");
        helper.assertTrue(Restart.check(p) == 0, "back at level 3, below the recorded 6");
        helper.assertTrue(h.setFactionAndLevel(WerewolfFaction.faction(), 6), "could not level up");
        helper.assertTrue(Restart.check(p) == 1 && handler(p).isSkillEnabled(skill), "not back at the recorded level");
        helper.succeed();
    }
}

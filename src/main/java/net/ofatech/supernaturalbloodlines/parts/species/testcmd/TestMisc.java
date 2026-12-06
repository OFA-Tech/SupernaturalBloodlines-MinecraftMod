package net.ofatech.supernaturalbloodlines.parts.species.testcmd;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.player.IFactionPlayer;
import de.teamlapen.vampirism.api.entity.player.skills.ISkill;
import de.teamlapen.vampirism.api.entity.player.skills.ISkillHandler;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.core.rite.RiteUnlockTable;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalAccess;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalState;
import net.ofatech.supernaturalbloodlines.parts.species.unlock.RiteUnlockCommand;
import net.ofatech.supernaturalbloodlines.parts.supernatural.skill.ModSkillService;

/**
 * {@code /sb test rite learn|forget|list}, {@code sp add <n>} and {@code skill unlock <id|all>}: the existing services (the rite unlocks of {@code /bloodline rites},
 * the skill points of the ladder, Vampirism's and Werewolves' own skill handler), reached from the one tree. The skill points and the skills exist only with the
 * supernatural part.
 */
final class TestMisc {
    private TestMisc() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> rite() {
        return Commands.literal("rite")
                .then(Commands.literal("learn").then(TestCommand.targeted(riteArg(), (c, p) -> RiteUnlockCommand.change(c.getSource(), p, StringArgumentType.getString(c, "rite"), true))))
                .then(Commands.literal("forget").then(TestCommand.targeted(riteArg(), (c, p) -> RiteUnlockCommand.change(c.getSource(), p, StringArgumentType.getString(c, "rite"), false))))
                .then(TestCommand.targeted(Commands.literal("list"), (c, p) -> RiteUnlockCommand.list(c.getSource(), p)));
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, String> riteArg() {
        return Commands.argument("rite", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(RiteUnlockTable.choices(), b));
    }

    static LiteralArgumentBuilder<CommandSourceStack> sp() {
        return Commands.literal("sp").then(Commands.literal("add").then(TestCommand.targeted(
                Commands.argument("n", IntegerArgumentType.integer(-1_000_000, 1_000_000)), (c, p) -> addSp(c, p, IntegerArgumentType.getInteger(c, "n")))));
    }

    private static int addSp(CommandContext<CommandSourceStack> c, ServerPlayer p, int n) {
        SupernaturalState s = SupernaturalAccess.get(p);
        int sp = Math.max(0, s.sp() + n);
        SupernaturalAccess.set(p, s.toBuilder().sp(sp).spEarned(n > 0 ? s.spEarned() + n : s.spEarned()).build());
        return TestCommand.ok(c, "sp.now", p.getDisplayName(), sp);
    }

    static LiteralArgumentBuilder<CommandSourceStack> skill() {
        return Commands.literal("skill").then(Commands.literal("unlock").then(TestCommand.targeted(
                Commands.argument("skill", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(skillIds(c.getSource().getPlayer()), b)),
                (c, p) -> unlock(c, p, StringArgumentType.getString(c, "skill")))));
    }

    /** {@code all} and the skills of the faction the player is in. */
    private static List<String> skillIds(ServerPlayer p) {
        List<String> out = new ArrayList<>(List.of("all"));
        if (p != null) {
            skillsOf(p).forEach(id -> out.add(id.toString()));
        }
        return out;
    }

    private static List<ResourceLocation> skillsOf(ServerPlayer p) {
        IFactionPlayer<?> fp = VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().orElse(null);
        List<ResourceLocation> out = new ArrayList<>();
        if (fp == null) {
            return out;
        }
        for (ResourceLocation id : VampirismRegistries.SKILL.get().keySet()) {
            ISkill<?> skill = VampirismRegistries.SKILL.get().get(id);
            if (skill != null && skill.getFaction().filter(f -> f != fp.getFaction()).isEmpty()) {
                out.add(id);
            }
        }
        return out;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static boolean enabled(ServerPlayer p, ResourceLocation id) {
        IFactionPlayer<?> fp = VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().orElse(null);
        if (fp == null) {
            return true;
        }
        ISkillHandler handler = fp.getSkillHandler();
        return handler.isSkillEnabled(VampirismRegistries.SKILL.get().get(id));
    }

    private static int unlock(CommandContext<CommandSourceStack> c, ServerPlayer p, String word) {
        if (!word.equals("all")) {
            ModSkillService.Outcome out = ModSkillService.unlock(p, word);
            return out.ok() ? TestCommand.ok(c, "skill.unlocked", p.getDisplayName(), word)
                    : TestCommand.refused(c, p, word, "supernaturalbloodlines.supernatural.modskill.refuse." + out.reason());
        }
        // parents come first: go over the faction's skills until a pass unlocks nothing (the mod's own points still limit them)
        int unlocked = 0;
        for (int pass = 0; pass < 12; pass++) {
            int before = unlocked;
            for (ResourceLocation id : skillsOf(p)) {
                if (enabled(p, id)) {
                    continue;
                }
                if (ModSkillService.unlock(p, id.toString()).ok()) {
                    unlocked++;
                }
            }
            if (unlocked == before) {
                break;
            }
        }
        return TestCommand.ok(c, "skill.unlocked_all", p.getDisplayName(), unlocked);
    }
}

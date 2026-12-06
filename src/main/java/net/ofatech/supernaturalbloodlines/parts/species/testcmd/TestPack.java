package net.ofatech.supernaturalbloodlines.parts.species.testcmd;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.WolfState;
import net.ofatech.supernaturalbloodlines.parts.species.group.Groups;

/**
 * {@code /sb test rank <alpha|beta|omega|true_alpha|none>}, {@code spark give|take} (Werewolves) and {@code group type show}. The rank and the spark count are
 * fields of the wolf layer; the rank effects, the pack bonus and the pack index follow them through the bloodline listeners, as they do in play.
 */
final class TestPack {
    private TestPack() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> rank() {
        LiteralArgumentBuilder<CommandSourceStack> n = Commands.literal("rank");
        for (WolfState.Rank r : WolfState.Rank.values()) {
            n.then(TestCommand.targeted(Commands.literal(r.name().toLowerCase(java.util.Locale.ROOT)), (c, p) -> setRank(c, p, r)));
        }
        return n;
    }

    private static int setRank(CommandContext<CommandSourceStack> c, ServerPlayer p, WolfState.Rank rank) {
        BloodlineState s = BloodlineAccess.get(p);
        WolfState.Builder w = s.wolf().toBuilder().rank(rank);
        if (rank != WolfState.Rank.NONE && s.wolf().lineage() == WolfState.Lineage.NONE) {
            w.lineage(WolfState.Lineage.BORN); // a rank means nothing without a lineage
        }
        BloodlineAccess.set(p, s.toBuilder().wolf(w.build()).build());
        return TestCommand.ok(c, "rank.set", p.getDisplayName(), rank.name().toLowerCase(java.util.Locale.ROOT));
    }

    static LiteralArgumentBuilder<CommandSourceStack> spark() {
        return Commands.literal("spark")
                .then(TestCommand.targeted(Commands.literal("give"), (c, p) -> sparks(c, p, true)))
                .then(TestCommand.targeted(Commands.literal("take"), (c, p) -> sparks(c, p, false)));
    }

    /** A spark more makes at least an Alpha; the last one taken makes a Beta, as giving the spark up does. */
    private static int sparks(CommandContext<CommandSourceStack> c, ServerPlayer p, boolean give) {
        BloodlineState s = BloodlineAccess.get(p);
        WolfState w = s.wolf();
        WolfState.Builder b = w.toBuilder();
        boolean alpha = w.rank() == WolfState.Rank.ALPHA || w.rank() == WolfState.Rank.TRUE_ALPHA;
        if (give) {
            b.sparks(w.sparks() + (alpha ? 1 : 0)).heldSpark(true);
            if (!alpha) {
                b.rank(WolfState.Rank.ALPHA);
            }
            if (w.lineage() == WolfState.Lineage.NONE) {
                b.lineage(WolfState.Lineage.BORN);
            }
        } else if (!alpha) {
            return TestCommand.fail(c, "spark.none", p.getDisplayName());
        } else if (w.sparks() > 1) {
            b.sparks(w.sparks() - 1);
        } else {
            b.rank(WolfState.Rank.BETA);
        }
        BloodlineAccess.set(p, s.toBuilder().wolf(b.build()).build());
        WolfState now = BloodlineAccess.get(p).wolf();
        return TestCommand.ok(c, "spark.now", p.getDisplayName(), now.sparks(), now.rank().name().toLowerCase(java.util.Locale.ROOT));
    }

    static LiteralArgumentBuilder<CommandSourceStack> group() {
        return Commands.literal("group").then(Commands.literal("type").then(TestCommand.targeted(Commands.literal("show"), TestPack::groupType)));
    }

    private static int groupType(CommandContext<CommandSourceStack> c, ServerPlayer p) {
        var set = Groups.typeSetOf(p);
        return TestCommand.ok(c, "group.type", p.getDisplayName(), set.ids().isEmpty() ? "-" : set.ids(), Groups.typeOf(p).name().toLowerCase(java.util.Locale.ROOT));
    }
}

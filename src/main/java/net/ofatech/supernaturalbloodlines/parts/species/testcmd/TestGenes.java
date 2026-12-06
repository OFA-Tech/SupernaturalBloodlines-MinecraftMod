package net.ofatech.supernaturalbloodlines.parts.species.testcmd;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.parts.species.doppelganger.DoppelgangerGene;
import net.ofatech.supernaturalbloodlines.parts.species.ripper.RipperLifecycle;

/**
 * {@code /sb test gene <werewolf|doppelganger|ripper|witch|siphoner|vampire_lineage> <true|false>}, {@code gene reveal|hide <gene|all>} and {@code gene show}. A gene set here counts as rolled, so
 * the roll at login never overwrites it, and is not revealed: the player finds it the way a player does (or with {@code gene reveal}).
 */
final class TestGenes {
    private TestGenes() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> node() {
        LiteralArgumentBuilder<CommandSourceStack> gene = Commands.literal("gene");
        for (String g : Genes.ALL) {
            gene.then(Commands.literal(g).then(TestCommand.targeted(Commands.argument("value", BoolArgumentType.bool()),
                    (c, p) -> set(c, p, g, BoolArgumentType.getBool(c, "value")))));
        }
        List<String> words = new ArrayList<>(Genes.ALL);
        words.add("all");
        LiteralArgumentBuilder<CommandSourceStack> reveal = Commands.literal("reveal");
        LiteralArgumentBuilder<CommandSourceStack> hide = Commands.literal("hide");
        for (String w : words) {
            reveal.then(TestCommand.targeted(Commands.literal(w), (c, p) -> reveal(c, p, w)));
            hide.then(TestCommand.targeted(Commands.literal(w), (c, p) -> hide(c, p, w)));
        }
        return gene.then(reveal).then(hide).then(TestCommand.targeted(Commands.literal("show"), TestGenes::show));
    }

    private static int set(CommandContext<CommandSourceStack> c, ServerPlayer p, String gene, boolean value) {
        BloodlineState s = BloodlineAccess.get(p);
        switch (gene) {
            case Genes.WEREWOLF -> BloodlineAccess.set(p, s.toBuilder().wolf(s.wolf().toBuilder().geneRolled(true).latentGene(value).build()).build());
            case Genes.DOPPELGANGER -> DoppelgangerGene.set(p, value);
            case Genes.WITCH, Genes.SIPHONER, Genes.VAMPIRE_LINEAGE ->
                    // counts as rolled, so the login roll never overwrites it; the Witch and Siphoner genes never sit together
                    BloodlineAccess.set(p, s.toBuilder().magic(s.magic().with(gene, value).withRolled(true)).build());
            default -> {
                // sireRolled too: the sire's second roll must not turn a gene set to false back on
                BloodlineAccess.set(p, s.toBuilder().ripper(s.ripper().withRolled(true).withSireRolled(true).withGene(value)).build());
                RipperLifecycle.recheck(p);
            }
        }
        return TestCommand.ok(c, "gene.set", gene, p.getDisplayName(), Component.translatable("supernaturalbloodlines.gene.command." + value));
    }

    private static int reveal(CommandContext<CommandSourceStack> c, ServerPlayer p, String word) {
        List<String> genes = TestArgs.genes(word).orElseThrow();
        BloodlineAccess.reveal(p, genes.toArray(String[]::new));
        return TestCommand.ok(c, "gene.revealed", String.join(", ", genes), p.getDisplayName());
    }

    private static int hide(CommandContext<CommandSourceStack> c, ServerPlayer p, String word) {
        List<String> genes = TestArgs.genes(word).orElseThrow();
        BloodlineState s = BloodlineAccess.get(p);
        Set<String> left = new HashSet<>(s.revealedGenes());
        left.removeAll(genes);
        if (!left.equals(s.revealedGenes())) {
            BloodlineAccess.set(p, s.toBuilder().revealedGenes(left).build());
        }
        return TestCommand.ok(c, "gene.hidden", String.join(", ", genes), p.getDisplayName());
    }

    private static int show(CommandContext<CommandSourceStack> c, ServerPlayer p) {
        BloodlineState s = BloodlineAccess.get(p);
        List<String> rolled = Genes.rolled(s);
        for (String g : Genes.ALL) {
            c.getSource().sendSuccess(() -> Component.translatable(TestCommand.K + "gene.line", g, p.getDisplayName(), Genes.has(s, g),
                    rolled.contains(g), s.revealedGenes().contains(g)), false);
        }
        return Genes.ALL.size();
    }
}

package net.ofatech.supernaturalbloodlines.gametest;

import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.Part;
import net.ofatech.supernaturalbloodlines.shared.admin.AdminCommands;

/**
 * Walks the real dispatcher: a command form of ours with no row in {@link AdminCommands#ALL} (so no hub button or admin action decided for it)
 * fails here with the form, and so does a row that no registered form has. The forms are the paths below the one root {@code /supernaturalbloodlines}; the operator's {@code edit}
 * tree (the test tree, no hub control by design) needs a row only when a hub row runs it.
 */
@GameTestHolder(SupernaturalBloodlines.MODID)
@PrefixGameTestTemplate(false)
public final class CommandCoverageGameTests {
    /** The shapes of the shared {@code /group} tree are the pack's rows (P1 to P10 and P12): the same literal path under the other root needs no second row. */
    private static final Set<String> SHARED_WITH_PACK = Set.of("invite <>", "accept", "accept <>", "leave", "kick <>", "ally invite <>", "ally accept <>", "ally remove <>",
            "challenge <>", "challenge accept", "challenge decline", "info");

    private CommandCoverageGameTests() {}

    private static void walk(CommandNode<CommandSourceStack> node, String path, Set<String> out) {
        if (node.getCommand() != null) {
            out.add(path);
        }
        for (CommandNode<CommandSourceStack> child : node.getChildren()) {
            walk(child, path + " " + (child instanceof ArgumentCommandNode<?, ?> ? "<>" : child.getName()), out);
        }
    }

    @GameTest(template = "empty")
    public static void everyCommandFormHasAUiRow(GameTestHelper helper) {
        var root = helper.getLevel().getServer().getCommands().getDispatcher().getRoot();
        Set<String> real = new TreeSet<>();
        CommandNode<CommandSourceStack> mod = root.getChild(SupernaturalBloodlines.MODID);
        helper.assertTrue(mod != null, "the one command root is missing");
        for (CommandNode<CommandSourceStack> branch : mod.getChildren()) {
            walk(branch, branch.getName(), real);
        }
        Set<String> rows = new TreeSet<>();
        AdminCommands.ALL.forEach(r -> rows.addAll(r.shapes()));
        real.removeIf(s -> s.startsWith("group ") && SHARED_WITH_PACK.contains(s.substring("group ".length())) && rows.contains("pack " + s.substring("group ".length())) && !rows.contains(s));

        List<String> noRow = new ArrayList<>(real);
        noRow.removeIf(s -> s.startsWith("edit ") && !rows.contains(s));
        noRow.removeAll(rows);
        helper.assertTrue(noRow.isEmpty(), "command forms with no row in AdminCommands.ALL (give each a hub button, an admin action or a reason): " + noRow);

        // a row's declared part and mods (what the Admin page greys its button by) match the dispatcher: with them on every shape is
        // registered, without them none is
        Set<String> parts = new TreeSet<>(EnabledParts.snapshot().stream().map(Part::configKey).toList());
        List<String> noForm = new ArrayList<>();
        List<String> undeclared = new ArrayList<>();
        for (AdminCommands.Row r : AdminCommands.ALL) {
            boolean on = (r.part() == null || parts.contains(r.part())) && r.mods().stream().allMatch(ModList.get()::isLoaded);
            for (String shape : r.shapes()) {
                if (on && !real.contains(shape)) {
                    noForm.add(r.id() + " '" + shape + "'");
                } else if (!on && real.contains(shape)) {
                    undeclared.add(r.id() + " '" + shape + "' (needs part " + r.part() + ", mods " + r.mods() + ")");
                }
            }
        }
        helper.assertTrue(noForm.isEmpty(), "rows in AdminCommands.ALL that no command has (renamed or removed, or a wrong part/mods?): " + noForm);
        helper.assertTrue(undeclared.isEmpty(), "rows registered without the part or mods their AdminCommands row declares: " + undeclared);
        helper.succeed();
    }
}

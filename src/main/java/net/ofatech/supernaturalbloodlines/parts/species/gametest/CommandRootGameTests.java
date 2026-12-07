package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import com.mojang.brigadier.ParseResults;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * The mod has one command root, {@code /supernaturalbloodlines}: the roots the mod used to have ({@code /sb}, {@code /bloodline}, {@code /pack}, {@code /group},
 * {@code /clan}, {@code /coven}, {@code /brotherhood}, {@code /ward}, {@code /humanlike}, {@code /racemap}) are gone, and the new paths parse, with the
 * operator's {@code edit} and {@code admin} branches closed to a player of permission 0.
 */
@PrefixGameTestTemplate(false)
public final class CommandRootGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final String ROOT = SupernaturalBloodlines.MODID + " ";

    private CommandRootGameTests() {
    }

    private static boolean parses(GameTestHelper helper, int permission, String command) {
        var dispatcher = helper.getLevel().getServer().getCommands().getDispatcher();
        CommandSourceStack source = helper.getLevel().getServer().createCommandSourceStack().withPermission(permission);
        ParseResults<CommandSourceStack> parsed = dispatcher.parse(command, source);
        return !parsed.getReader().canRead() && parsed.getExceptions().isEmpty() && parsed.getContext().getLastChild().getCommand() != null;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theOldRootsAreGone(GameTestHelper helper) {
        var root = helper.getLevel().getServer().getCommands().getDispatcher().getRoot();
        for (String old : new String[] {"sb", "bloodline", "pack", "group", "clan", "coven", "brotherhood", "ward", "humanlike", "racemap", "sbprofile"}) {
            helper.assertTrue(root.getChild(old) == null, "/" + old + " is still a command root");
        }
        helper.assertTrue(root.getChild(SupernaturalBloodlines.MODID) != null, "the one root is missing");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theNewPathsParse(GameTestHelper helper) {
        boolean packs = net.neoforged.fml.ModList.get().isLoaded("werewolves");
        for (String path : packs ? new String[] {"pack info", "pack leave", "bloodline tree", "bloodline call", "group info", "clan info", "coven info", "brotherhood info"}
                : new String[] {"bloodline tree", "bloodline call", "group info", "clan info", "coven info", "brotherhood info"}) {
            helper.assertTrue(parses(helper, 0, ROOT + path), "/" + ROOT + path + " does not parse");
        }
        helper.assertTrue(!parses(helper, 4, ROOT + "bloodline nonsense"), "bloodline accepted a word that is not part of the tree");
        helper.assertTrue(parses(helper, 4, ROOT + "edit @a gene werewolf true"), "edit does not take a selector of many players");
        helper.assertTrue(parses(helper, 4, ROOT + "edit @s rite list"), "edit rite list does not parse");
        helper.assertTrue(parses(helper, 4, ROOT + "admin debug get @s"), "admin debug get does not parse");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theOperatorBranchesAreClosedToPlayers(GameTestHelper helper) {
        for (String path : new String[] {"edit @s gene werewolf true", "admin debug get @s"}) {
            helper.assertTrue(!parses(helper, 0, ROOT + path), "a player of permission 0 can parse /" + ROOT + path);
            helper.assertTrue(!parses(helper, 1, ROOT + path), "a player of permission 1 can parse /" + ROOT + path);
        }
        helper.succeed();
    }
}
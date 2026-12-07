package net.ofatech.supernaturalbloodlines.parts.speciestensura.gametest;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.parts.speciestensura.HumanLikeSource;

/** {@code /supernaturalbloodlines admin humanlike}: the OP's edits of the human-like set in a world (R361). */
@PrefixGameTestTemplate(false)
public final class HumanLikeCommandGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private HumanLikeCommandGameTests() {}

    private static boolean runnable(GameTestHelper helper) {
        if (!EnabledParts.isEnabled("species") || !EnabledParts.isEnabled("speciesTensura")) {
            SupernaturalBloodlines.LOGGER.info("PLAN23 T19 SKIPPED: needs species and species_tensura");
            helper.succeed();
            return false;
        }
        return true;
    }

    private static void run(MinecraftServer server, int permission, String command) {
        CommandSourceStack source = server.createCommandSourceStack().withPermission(permission).withSuppressedOutput();
        server.getCommands().performPrefixedCommand(source, net.ofatech.supernaturalbloodlines.core.command.ModCommands.typed("admin " + command));
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void addRemoveAndResetChangeTheSetAtOnce(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        MinecraftServer server = helper.getLevel().getServer();
        try {
            helper.assertTrue(!HumanLikeSource.contains("tensura:slime"), "setup: a slime is human-like");
            run(server, 2, "humanlike add tensura:slime");
            helper.assertTrue(HumanLikeSource.contains("tensura:slime"), "add did not make a slime human-like");
            run(server, 2, "humanlike remove tensura:elf");
            helper.assertTrue(!HumanLikeSource.contains("tensura:elf"), "remove did not take the elf out");
            run(server, 2, "humanlike reset");
            helper.assertTrue(!HumanLikeSource.contains("tensura:slime") && HumanLikeSource.contains("tensura:elf"), "reset did not give back the dynamic default");
        } finally {
            HumanLikeSource.reset(server);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anUnknownRaceIsRefused(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        MinecraftServer server = helper.getLevel().getServer();
        try {
            run(server, 2, "humanlike add nosuchmod:nothing");
            helper.assertTrue(!HumanLikeSource.contains("nosuchmod:nothing"), "an unknown race was added");
        } finally {
            HumanLikeSource.reset(server);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPlayerBelowOperatorCannotEdit(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        MinecraftServer server = helper.getLevel().getServer();
        try {
            run(server, 1, "humanlike add tensura:slime");
            helper.assertTrue(!HumanLikeSource.contains("tensura:slime"), "permission 1 could add a race");
        } finally {
            HumanLikeSource.reset(server);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void resetKeepsTheConfigLists(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        MinecraftServer server = helper.getLevel().getServer();
        net.ofatech.supernaturalbloodlines.parts.speciestensura.SpeciesTensuraConfig.overrideHumanLike(null, java.util.List.of("tensura:slime"), null);
        HumanLikeSource.invalidate();
        try {
            run(server, 2, "humanlike reset");
            helper.assertTrue(HumanLikeSource.contains("tensura:slime"), "a reset cleared the config's list");
        } finally {
            net.ofatech.supernaturalbloodlines.parts.speciestensura.SpeciesTensuraConfig.overrideHumanLike(null, null, null);
            HumanLikeSource.invalidate();
        }
        helper.succeed();
    }
}

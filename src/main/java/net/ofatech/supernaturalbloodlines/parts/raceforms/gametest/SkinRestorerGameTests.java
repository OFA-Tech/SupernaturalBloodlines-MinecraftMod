package net.ofatech.supernaturalbloodlines.parts.raceforms.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.appearance.LookChoices;
import net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormView;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;
import net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved;

/**
 * SkinRestorer's real {@code /skin}, as the server built it with our guard on it (registered only when SkinRestorer is loaded). {@code /skin clear} needs no skin
 * server: any answer of SkinRestorer's own shows the command ran. The targets form is proved in
 * {@code CommandGuardTest} on the same tree shape: a test player is not in the server's player list, so {@code targets} cannot name it here.
 */
@PrefixGameTestTemplate(false)
public class SkinRestorerGameTests {

    /** The keys of the messages a command sent back, failures marked with a leading "!". */
    private static final class Heard implements CommandSource {
        final List<String> keys = new ArrayList<>();

        @Override
        public void sendSystemMessage(Component message) {
            keys.add(key(message));
        }

        /** The translation key, also when the message is wrapped (a failure is red text around it). */
        private static String key(Component c) {
            if (c.getContents() instanceof TranslatableContents t) {
                return t.getKey();
            }
            return c.getSiblings().stream().map(Heard::key).filter(k -> !k.isEmpty()).findFirst().orElse(c.getString());
        }

        @Override
        public boolean acceptsSuccess() {
            return true;
        }

        @Override
        public boolean acceptsFailure() {
            return true;
        }

        @Override
        public boolean shouldInformAdmins() {
            return false;
        }
    }

    /** SkinRestorer answered (loading, ok or a failure of its own): the command ran. */
    private static boolean ran(List<String> keys) {
        return keys.stream().anyMatch(k -> k.startsWith("skinrestorer.command.skin."));
    }

    private static List<String> skinClear(GameTestHelper helper, ServerPlayer p) {
        Heard heard = new Heard();
        CommandSourceStack source = p.createCommandSourceStack().withSource(heard).withPermission(2);
        helper.getLevel().getServer().getCommands().performPrefixedCommand(source, "skin clear");
        return heard.keys;
    }

    @GameTest(template = "empty", templateNamespace = SupernaturalBloodlines.MODID)
    public static void skinIsRefusedInTheTrueFormAndRunsInTheHumanForm(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        p.setData(RaceFormSaved.VIEW, new FormView("dragon", Form.TRUE, Optional.empty()));
        List<String> inTrue = skinClear(helper, p);
        helper.assertTrue(inTrue.contains("supernaturalbloodlines.skinrestorer.refused_self"), "/skin clear in the true form was not refused: " + inTrue);
        helper.assertFalse(ran(inTrue), "SkinRestorer ran in the true form: " + inTrue);

        // in the human form SkinRestorer runs; its answer may come a tick later (its skin service is asynchronous)
        p.setData(RaceFormSaved.VIEW, new FormView("dragon", Form.HUMAN, Optional.empty()));
        List<String> inHuman = skinClear(helper, p);
        helper.assertFalse(inHuman.contains("supernaturalbloodlines.skinrestorer.refused_self"), "/skin clear in the human form was refused");
        helper.succeedWhen(() -> helper.assertTrue(ran(inHuman), "/skin clear in the human form did not run: " + inHuman));
    }

    /** The owner's case: a True Dragonewt (a race with no forms) drawn as the draconic body picked in its Body slot is refused; humanoid or plain, /skin runs. */
    @GameTest(template = "empty", templateNamespace = SupernaturalBloodlines.MODID)
    public static void aDraconicTrueDragonewtIsRefusedAndAHumanoidOneIsNot(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        io.github.manasmods.manascore.race.api.RaceAPI.getRaceFrom(p).setRace(net.minecraft.resources.ResourceLocation.parse("tensura:true_dragonewt"), false);
        p.setData(RaceFormSaved.VIEW, FormView.NONE);
        p.setData(AppearanceSaved.LOOKS, LookChoices.EMPTY.with(Form.HUMAN, Slot.BODY, ShowLooks.choice("dnewt_draconic")));
        List<String> draconic = skinClear(helper, p);
        helper.assertTrue(draconic.contains("supernaturalbloodlines.skinrestorer.refused_self"), "/skin clear on the draconic body was not refused: " + draconic);
        helper.assertFalse(ran(draconic), "SkinRestorer ran on the draconic body: " + draconic);

        p.setData(AppearanceSaved.LOOKS, LookChoices.EMPTY.with(Form.HUMAN, Slot.BODY, ShowLooks.choice("dnewt_humanoid")));
        List<String> humanoid = skinClear(helper, p);
        helper.assertFalse(humanoid.contains("supernaturalbloodlines.skinrestorer.refused_self"), "/skin clear on the humanoid look was refused");
        p.setData(AppearanceSaved.LOOKS, LookChoices.EMPTY);
        List<String> plain = skinClear(helper, p);
        helper.assertFalse(plain.contains("supernaturalbloodlines.skinrestorer.refused_self"), "/skin clear on the player's own skin was refused");
        helper.succeedWhen(() -> {
            helper.assertTrue(ran(humanoid), "/skin clear on the humanoid look did not run: " + humanoid);
            helper.assertTrue(ran(plain), "/skin clear on the own skin did not run: " + plain);
        });
    }
}

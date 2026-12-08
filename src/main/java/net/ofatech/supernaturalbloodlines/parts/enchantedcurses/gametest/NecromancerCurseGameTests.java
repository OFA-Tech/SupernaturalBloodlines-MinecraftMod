package net.ofatech.supernaturalbloodlines.parts.enchantedcurses.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.favouriteless.enchanted.api.curses.Curse;
import net.favouriteless.enchanted.api.curses.CurseInstance;
import net.favouriteless.enchanted.api.curses.CurseManager;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.core.bloodline.MagicGenes;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.network.HallucinationPayload;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.enchantedcurses.EnchantedCursesConfig;
import net.ofatech.supernaturalbloodlines.parts.enchantedcurses.curse.InsanityCurse;
import net.ofatech.supernaturalbloodlines.parts.enchantedcurses.curse.PlagueCurses;

/** R876: the Necromancer trait. A witch kind who carries it takes none of this part's curses; anyone else with the gene is cursed like anybody. */
@PrefixGameTestTemplate(false)
public final class NecromancerCurseGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private NecromancerCurseGameTests() {
    }

    private static void become(ServerPlayer p, Species species, boolean necromancer) {
        MagicGenes genes = new MagicGenes(false, false, false, true).withLine("", necromancer ? Set.of(Genes.TRAIT_NECROMANCER) : Set.of());
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(species).magic(genes).build());
    }

    private static void curse(ServerPlayer p, Curse.Type<?> type) {
        CurseManager.get().applyCurse(type, p.getUUID(), 0, p.serverLevel());
        CurseManager.get().applyCurse(type, p.getUUID(), 1, p.serverLevel());
    }

    private static Curse active(ServerPlayer p, Curse.Type<?> type) {
        for (CurseInstance i : CurseManager.get().getCurses(p.getUUID(), p.serverLevel())) {
            if (!i.isRemoved() && i.getCurse().type() == type) {
                return i.getCurse();
            }
        }
        return null;
    }

    private static float taken(ServerPlayer p, net.minecraft.world.damagesource.DamageSource source) {
        p.setHealth(p.getMaxHealth());
        p.invulnerableTime = 0;
        float before = p.getHealth();
        p.hurt(source, 4f);
        return before - p.getHealth();
    }

    private static void clean(ServerPlayer p) {
        CurseManager.get().removeCurse(PlagueCurses.INSANITY, p.getUUID(), p.serverLevel());
        CurseManager.get().removeCurse(PlagueCurses.SUSCEPTIBILITY, p.getUUID(), p.serverLevel());
        EnchantedCursesConfig.override("insanity_interval_seconds", null);
        HallucinationPayload.overrideSpy(null);
        BloodlineAccess.set(p, BloodlineState.NONE);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aNecromancerWitchTakesNoExtraDamageFromSusceptibility(GameTestHelper helper) {
        ServerPlayer necro = TestPlayers.createMortal(helper);
        ServerPlayer witch = TestPlayers.createMortal(helper);
        ServerPlayer human = TestPlayers.createMortal(helper);
        try {
            become(necro, Species.WITCH, true);
            become(witch, Species.WITCH, false);
            become(human, Species.NONE, true);
            for (ServerPlayer p : List.of(necro, witch, human)) {
                curse(p, PlagueCurses.SUSCEPTIBILITY);
            }
            var hit = helper.getLevel().damageSources().generic();
            helper.assertTrue(Math.abs(taken(necro, hit) - 4f) < 1e-3, "a necromancer took the curse's extra: " + taken(necro, hit));
            helper.assertTrue(Math.abs(taken(witch, hit) - 6f) < 1e-3, "control: a witch without the trait is cursed (+50%): " + taken(witch, hit));
            helper.assertTrue(Math.abs(taken(human, hit) - 6f) < 1e-3, "the trait is dormant in a human, who is cursed like anybody: " + taken(human, hit));
        } finally {
            clean(necro);
            clean(witch);
            clean(human);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aNecromancerWitchSeesNoHallucinationFromInsanity(GameTestHelper helper) {
        ServerPlayer necro = TestPlayers.create(helper);
        ServerPlayer witch = TestPlayers.create(helper);
        List<HallucinationPayload.Kind> seenNecro = new ArrayList<>();
        List<HallucinationPayload.Kind> seenWitch = new ArrayList<>();
        try {
            become(necro, Species.TRIBRID, true);
            become(witch, Species.WITCH, false);
            HallucinationPayload.overrideSpy((who, kind) -> (who == necro ? seenNecro : seenWitch).add(kind));
            EnchantedCursesConfig.override("insanity_interval_seconds", 1);
            curse(necro, PlagueCurses.INSANITY);
            curse(witch, PlagueCurses.INSANITY);
            InsanityCurse a = (InsanityCurse) active(necro, PlagueCurses.INSANITY);
            InsanityCurse b = (InsanityCurse) active(witch, PlagueCurses.INSANITY);
            for (int i = 1; i <= 60; i++) {
                a.tick(necro, 0, i);
                b.tick(witch, 0, i);
            }
            helper.assertTrue(seenNecro.isEmpty(), "a necromancer was sent " + seenNecro.size() + " hallucinations");
            helper.assertTrue(!seenWitch.isEmpty(), "control: the plain witch was sent none");
        } finally {
            clean(necro);
            clean(witch);
        }
        helper.succeed();
    }
}

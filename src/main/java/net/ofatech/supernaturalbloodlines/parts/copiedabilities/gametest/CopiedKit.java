package net.ofatech.supernaturalbloodlines.parts.copiedabilities.gametest;

import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.storage.TensuraStorages;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicBook;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicKey;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicRules.Assume;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.mimicry.MimicService;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicSaved;
import net.ofatech.supernaturalbloodlines.shared.tensura.SkillOwners;

/** Players for the copied abilities tests: one who owns Predator and holds the form of a creature. */
final class CopiedKit {
    private CopiedKit() {
    }

    static MimicKey key(String text) {
        return MimicKey.parse(text).orElseThrow();
    }

    static void own(GameTestHelper helper, ServerPlayer p, String skillId) {
        var skill = SkillAPI.getSkillRegistry().get(ResourceLocation.parse(skillId));
        helper.assertTrue(skill != null && SkillOwners.grant(p, skill), skillId + " could not be granted");
    }

    /** A player who owns Predator and may take every one of these forms (none is held yet). */
    static ServerPlayer mimic(GameTestHelper helper, boolean vulnerable, String... forms) {
        ServerPlayer p = vulnerable ? TestPlayers.createVulnerable(helper) : TestPlayers.create(helper);
        own(helper, p, "tensura:predator");
        MimicBook book = MimicBook.NONE;
        for (String form : forms) {
            book = book.withAbsorbed(key(form), 50).withAnalysed(key(form), 50);
        }
        p.setData(MimicSaved.BOOK, book);
        return p;
    }

    static void magicule(ServerPlayer p, double amount) {
        var existence = TensuraStorages.getExistenceFrom(p);
        existence.setMagicule(amount);
        existence.markDirty();
    }

    static double magicule(ServerPlayer p) {
        return TensuraStorages.getExistenceFrom(p).getMagicule();
    }

    /** A player holding the form. */
    static ServerPlayer holding(GameTestHelper helper, boolean vulnerable, String form) {
        ServerPlayer p = mimic(helper, vulnerable, form);
        helper.assertTrue(MimicService.assume(p, key(form)) == Assume.OK, "the form " + form + " was refused");
        return p;
    }
}

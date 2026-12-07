package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalAccess;
import net.ofatech.supernaturalbloodlines.core.witch.SpellCatalogue;
import net.ofatech.supernaturalbloodlines.core.witch.WitchMagic;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.species.phoenix.EightLivesRuntime;
import net.ofatech.supernaturalbloodlines.parts.species.phoenix.PhoenixRegistries;
import net.ofatech.supernaturalbloodlines.parts.supernatural.witch.WitchCasting;
import net.ofatech.supernaturalbloodlines.parts.supernatural.witch.WitchCooldowns;
import net.ofatech.supernaturalbloodlines.shared.spell.SpellTargets;
import net.ofatech.supernaturalbloodlines.shared.spell.WitchPurse;

/** R824 with the witch spells (R785): a spell on an Eight Lives hunter lands for a quarter (MagicResist.reduce), it is not refused. Supernatural part and Vampirism. */
@PrefixGameTestTemplate(false)
public final class EightLivesSpellGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private EightLivesSpellGameTests() {}

    private static float cannonLoss(GameTestHelper helper, ServerPlayer witch, ServerPlayer target) {
        witch.setPos(helper.absoluteVec(new Vec3(1.5, 2, 0.5)));
        target.setPos(helper.absoluteVec(new Vec3(1.5, 2, 3.5)));
        witch.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
        witch.setData(ModAttachments.WITCH_MAGIC, WitchMagic.NONE.begun(100));
        WitchCooldowns.clear(witch);
        target.setHealth(target.getMaxHealth());
        target.invulnerableTime = 0;
        
        float before = target.getHealth();
        var refusal = WitchCasting.cast(witch, SpellCatalogue.byKey("stone_cannon"), target);
        helper.assertTrue(refusal == null, "the cast was refused: " + refusal);
        return before - target.getHealth();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWitchSpellOnAnEightLivesHunterIsCutByThreeQuarters(GameTestHelper helper) {
        ServerPlayer witch = TestPlayers.createPvpAware(helper);
        ServerPlayer plain = TestPlayers.createPvpAware(helper);
        ServerPlayer holder = TestPlayers.createPvpAware(helper);
        WitchPurse.Magicule saved = WitchPurse.get();
        WitchPurse.set(null);
        BloodlineAccess.set(witch, BloodlineState.NONE.toBuilder().species(Species.WITCH).build());
        SupernaturalAccess.set(witch, SupernaturalAccess.get(witch).toBuilder().skills(Set.of("S-SPL-1", "S-SPL-2", "S-SPL-9")).build());
        EightLivesRuntime.grant(holder);
        try {
            helper.assertTrue(!SpellTargets.resists(holder), "an Eight Lives hunter is immune to spells (R824 wants the 75% cut, not immunity)");
            float[] full = new float[1];
            float[] cut = new float[1];
            TestPlayers.withPvp(helper.getLevel(), true, () -> {
                full[0] = cannonLoss(helper, witch, plain);
                cut[0] = cannonLoss(helper, witch, holder);
            });
            helper.assertTrue(Math.abs(full[0] - 8.0F) < 0.05F, "the spell did nothing to a plain player: " + full[0]);
            helper.assertTrue(Math.abs(cut[0] - full[0] * 0.25F) < 0.05F, "the holder lost " + cut[0] + " against " + full[0] + " for a plain player, not a quarter (8 and 2 expected)");
        } finally {
            WitchPurse.set(saved);
            WitchCooldowns.clear(witch);
            BloodlineAccess.set(witch, BloodlineState.NONE);
            SupernaturalAccess.set(witch, SupernaturalAccess.get(witch).toBuilder().skills(Set.of()).build());
            witch.setData(ModAttachments.WITCH_MAGIC, WitchMagic.NONE);
            holder.setData(PhoenixRegistries.EIGHT_LIVES, 0);
        }
        helper.succeed();
    }
}

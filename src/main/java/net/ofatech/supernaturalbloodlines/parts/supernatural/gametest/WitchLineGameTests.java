package net.ofatech.supernaturalbloodlines.parts.supernatural.gametest;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.core.bloodline.MagicGenes;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalAccess;
import net.ofatech.supernaturalbloodlines.core.witch.SpellCatalogue;
import net.ofatech.supernaturalbloodlines.core.witch.WitchMagic;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.supernatural.witch.SpellZones;
import net.ofatech.supernaturalbloodlines.parts.supernatural.witch.WitchCasting;
import net.ofatech.supernaturalbloodlines.parts.supernatural.witch.WitchCooldowns;
import net.ofatech.supernaturalbloodlines.parts.supernatural.witch.WitchMagicService;
import net.ofatech.supernaturalbloodlines.shared.spell.WitchPurse;

/** R875, R876: a witch family and a rare trait change the pool, the refill, the price and the power of a witch kind, and nothing of anyone else. Needs Enchanted (the spells). */
@PrefixGameTestTemplate(false)
public final class WitchLineGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static WitchPurse.Magicule savedPurse;

    private WitchLineGameTests() {
    }

    private static ServerPlayer player(GameTestHelper helper, Species species, MagicGenes genes, String... skills) {
        ServerPlayer p = TestPlayers.create(helper);
        if (WitchPurse.get() != null) {
            savedPurse = WitchPurse.get();
            WitchPurse.set(null);
        }
        p.setPos(helper.absoluteVec(new Vec3(1.5, 2, 0.5)));
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(species).magic(genes).build());
        SupernaturalAccess.set(p, SupernaturalAccess.get(p).toBuilder().skills(Set.of(skills)).build());
        p.setData(ModAttachments.WITCH_MAGIC, WitchMagic.NONE);
        WitchCooldowns.clear(p);
        return p;
    }

    private static MagicGenes line(String family, String... traits) {
        return new MagicGenes(false, false, false, true).withLine(family, Set.of(traits));
    }

    private static double mana(ServerPlayer p) {
        return WitchMagicService.get(p).mana();
    }

    private static void clean(ServerPlayer p) {
        if (savedPurse != null) {
            WitchPurse.set(savedPurse);
            savedPurse = null;
        }
        SpellZones.reset();
        WitchCooldowns.clear(p);
        BloodlineAccess.set(p, BloodlineState.NONE);
        SupernaturalAccess.set(p, SupernaturalAccess.get(p).toBuilder().skills(Set.of()).build());
        p.setData(ModAttachments.WITCH_MAGIC, WitchMagic.NONE);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aFamilyAndATraitSizeThePoolOfAWitchKindAndNobodyElses(GameTestHelper helper) {
        MagicGenes both = line(Genes.FAMILY_MIKAELSON, Genes.TRAIT_FIRST_BORN);
        ServerPlayer witch = player(helper, Species.WITCH, both);
        ServerPlayer human = player(helper, Species.NONE, both);
        try {
            helper.assertTrue(Math.abs(WitchMagicService.max(witch) - 187.5) < 1e-6, "Mikaelson + First-born pool is " + WitchMagicService.max(witch) + ", expected 100 x 1.25 x 1.5");
            WitchMagicService.tick(witch);
            helper.assertTrue(Math.abs(mana(witch) - 187.5) < 1e-6, "a new witch did not begin full: " + mana(witch));
            for (Species kind : new Species[] {Species.SIPHONER, Species.HERETIC, Species.TRIBRID}) {
                BloodlineAccess.set(witch, BloodlineState.NONE.toBuilder().species(kind).magic(both).build());
                helper.assertTrue(Math.abs(WitchMagicService.max(witch) - 187.5) < 1e-6, kind + " is a witch kind: the line must act");
            }
            helper.assertTrue(Math.abs(WitchMagicService.max(human) - 100) < 1e-6, "a human's pool grew with a family: " + WitchMagicService.max(human));
            WitchMagicService.tick(human);
            helper.assertTrue(WitchMagicService.get(human).equals(WitchMagic.NONE), "a human got a pool");
        } finally {
            clean(witch);
            clean(human);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void bennettRefillsFasterAndClaireFasterBesideAnAltar(GameTestHelper helper) {
        ServerPlayer plain = player(helper, Species.WITCH, line(""));
        ServerPlayer bennett = player(helper, Species.WITCH, line(Genes.FAMILY_BENNETT));
        ServerPlayer claire = player(helper, Species.WITCH, line(Genes.FAMILY_CLAIRE));
        BlockPos altar = helper.absolutePos(new BlockPos(1, 2, 3));
        try {
            for (ServerPlayer p : new ServerPlayer[] {plain, bennett, claire}) {
                p.setData(ModAttachments.WITCH_MAGIC, WitchMagic.NONE.begun(10));
                WitchMagicService.tick(p);
            }
            helper.assertTrue(Math.abs(mana(plain) - 12) < 1e-6, "plain refill " + mana(plain));
            helper.assertTrue(Math.abs(mana(bennett) - 13) < 1e-6, "Bennett refill " + mana(bennett) + ", expected 2 x 1.5");
            helper.assertTrue(Math.abs(mana(claire) - 12.2) < 1e-6, "Claire far from an altar " + mana(claire) + ", expected 2 x 1.1");
            var altarBlock = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("enchanted:altar"));
            helper.getLevel().setBlockAndUpdate(altar, altarBlock.defaultBlockState());
            claire.setPos(altar.getX() + 0.5, altar.getY() + 1, altar.getZ() + 0.5);
            claire.setData(ModAttachments.WITCH_MAGIC, WitchMagic.NONE.begun(10));
            WitchMagicService.tick(claire);
            helper.assertTrue(Math.abs(mana(claire) - 13.5) < 1e-6, "Claire beside an altar " + mana(claire) + ", expected 2 x 1.75");
            helper.getLevel().setBlockAndUpdate(altar, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        } finally {
            clean(plain);
            clean(bennett);
            clean(claire);
        }
        helper.succeed();
    }

    /** Owner 2026-12-13: a tribrid's witch spell is a supernatural action: its eyes flare (the dark sclera, the rank iris and the glow on the client). */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aTribridsSpellFlaresItsEyes(GameTestHelper helper) {
        ServerPlayer tribrid = player(helper, Species.TRIBRID, line(""), "S-SPL-1", "S-SPL-3");
        try {
            tribrid.setData(ModAttachments.WITCH_MAGIC, WitchMagic.NONE.begun(100));
            BloodlineAccess.set(tribrid, BloodlineAccess.get(tribrid).toBuilder().thirst(20).build());
            boolean before = net.ofatech.supernaturalbloodlines.shared.appearance.FlareService.flaring(tribrid);
            helper.assertTrue(WitchCasting.cast(tribrid, SpellCatalogue.byKey("scutum"), null) == null, "Scutum was refused");
            // a tribrid's eyes are a vampire kind's only with Vampirism; without it nothing flares
            if (net.neoforged.fml.ModList.get().isLoaded("vampirism")) {
                helper.assertTrue(!before && net.ofatech.supernaturalbloodlines.shared.appearance.FlareService.flaring(tribrid), "the spell did not flare the tribrid's eyes");
            }
        } finally {
            clean(tribrid);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aFamilysSchoolCostsLessAndOtherSpellsCostTheSame(GameTestHelper helper) {
        ServerPlayer mikaelson = player(helper, Species.WITCH, line(Genes.FAMILY_MIKAELSON), "S-SPL-1", "S-SPL-3");
        ServerPlayer plain = player(helper, Species.WITCH, line(""), "S-SPL-1");
        Zombie target = zombie(helper, 1.5);
        target.setPos(helper.absoluteVec(new Vec3(1.5, 2, 3.5)));
        try {
            for (ServerPlayer p : new ServerPlayer[] {mikaelson, plain}) {
                p.setData(ModAttachments.WITCH_MAGIC, WitchMagic.NONE.begun(100));
                p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
            }
            helper.assertTrue(WitchCasting.cast(mikaelson, SpellCatalogue.byKey("incendia"), null) == null, "Incendia was refused");
            helper.assertTrue(Math.abs(mana(mikaelson) - (100 - 8 * 0.85)) < 1e-6, "Mikaelson's Incendia cost " + (100 - mana(mikaelson)) + ", expected 6.8");
            helper.assertTrue(WitchCasting.cast(mikaelson, SpellCatalogue.byKey("scutum"), null) == null, "Scutum was refused");
            helper.assertTrue(Math.abs(mana(mikaelson) - (100 - 8 * 0.85 - 15)) < 1e-6, "Scutum is not Mikaelson's school: it costs the plain 15: " + (100 - mana(mikaelson)));
            helper.assertTrue(WitchCasting.cast(plain, SpellCatalogue.byKey("incendia"), null) == null && Math.abs(mana(plain) - 92) < 1e-6, "the plain witch paid " + (100 - mana(plain)));
        } finally {
            target.discard();
            clean(mikaelson);
            clean(plain);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void potentMagicHitsHarderAndALineIsDormantInAHuman(GameTestHelper helper) {
        ServerPlayer potent = player(helper, Species.WITCH, line("", Genes.TRAIT_POTENT_MAGIC), "S-SPL-9");
        ServerPlayer plain = player(helper, Species.WITCH, line(""), "S-SPL-9");
        ServerPlayer human = player(helper, Species.NONE, line("", Genes.TRAIT_POTENT_MAGIC), "S-SPL-9");
        Zombie a = zombie(helper, 3);
        Zombie b = zombie(helper, 5);
        try {
            potent.setData(ModAttachments.WITCH_MAGIC, WitchMagic.NONE.begun(100));
            plain.setData(ModAttachments.WITCH_MAGIC, WitchMagic.NONE.begun(100));
            helper.assertTrue(WitchCasting.cast(potent, SpellCatalogue.byKey("stone_cannon"), a) == null, "the potent cast was refused");
            helper.assertTrue(WitchCasting.cast(plain, SpellCatalogue.byKey("stone_cannon"), b) == null, "the plain cast was refused");
            helper.assertTrue(Math.abs((20 - a.getHealth()) - 8 * 1.15) < 1e-3, "Potent magic dealt " + (20 - a.getHealth()) + ", expected 9.2");
            helper.assertTrue(Math.abs((20 - b.getHealth()) - 8) < 1e-3, "the plain witch dealt " + (20 - b.getHealth()));
            helper.assertTrue(WitchCasting.cast(human, SpellCatalogue.byKey("stone_cannon"), a) != null, "a human with the trait cast a spell");
        } finally {
            a.discard();
            b.discard();
            clean(potent);
            clean(plain);
            clean(human);
        }
        helper.succeed();
    }

    private static Zombie zombie(GameTestHelper helper, double x) {
        Zombie z = EntityType.ZOMBIE.create(helper.getLevel());
        z.setPos(helper.absoluteVec(new Vec3(x, 2, 0.5)));
        z.setNoAi(true);
        helper.getLevel().addFreshEntity(z);
        return z;
    }
}

package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.blood.BloodKind;
import net.ofatech.supernaturalbloodlines.core.blood.BloodSource;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.core.bloodline.MagicGenes;
import net.ofatech.supernaturalbloodlines.core.bloodline.NpcOriginal;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.bloodline.WolfState;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.gametest.RecordingPlayer;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;
import net.ofatech.supernaturalbloodlines.parts.species.item.BloodStamp;
import net.ofatech.supernaturalbloodlines.parts.species.item.SiresBloodItem;
import net.ofatech.supernaturalbloodlines.parts.species.original.Downed;
import net.ofatech.supernaturalbloodlines.parts.species.sireline.SireCall;
import net.ofatech.supernaturalbloodlines.parts.speciesrites.rite.ForcedRites;
import net.ofatech.supernaturalbloodlines.shared.rite.RiteTell;

import static net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.gametest.RiteTestSupport.*;

/** The forced rites that need Werewolves (R516): the Moonblood, the Rite of Lineage: Awaken, and Hybrid's Blood from Klaus. */
@PrefixGameTestTemplate(false)
public final class ForcedRiteWerewolfGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private ForcedRiteWerewolfGameTests() {
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theMoonbloodIsForcedOnADownedPlayer(GameTestHelper helper) {
        if (ForcedRiteGameTests.skip(helper, "rite_of_the_moonblood")) {
            return;
        }
        WolfState wolf = WolfState.NONE.toBuilder().geneRolled(true).latentGene(true).lineage(WolfState.Lineage.BORN).build();
        ForcedRiteGameTests.Rig r = ForcedRiteGameTests.rig(helper, BloodlineState.NONE.toBuilder().wolf(wolf).build(), BloodlineState.NONE);
        RecordingPlayer giver = RecordingPlayer.create(helper);
        helper.getLevel().addNewPlayer(giver);
        SireCall.overridePlayerLookup(id -> id.equals(giver.getUUID()) ? giver : null);
        try {
            BloodlineAccess.set(giver, BloodlineState.NONE.toBuilder().wolf(wolf).build());
            List<ItemStack> items = List.of(SiresBloodItem.of(giver.getUUID(), "Giver"), new ItemStack(item("minecraft:bone"), 4), new ItemStack(item("minecraft:amethyst_shard"), 2));
            TestPlayers.withPvp(helper.getLevel(), true, () -> {
                Downed.startSnapped(r.subject(), 600);
                helper.assertTrue(ForcedRites.costFactor(helper.getLevel(), centre(helper), r.caster().getUUID(), "rite_of_the_moonblood") == 1.5, "the force was not charged");
                start(helper, "rite_of_the_moonblood", r.caster(), items);
                BloodlineState s = BloodlineAccess.get(r.subject());
                helper.assertTrue(s.wolf().latentGene() && s.revealedGenes().contains(Genes.WEREWOLF), "the gene was not forced on them");
                helper.assertTrue(r.subject().received(ForcedRites.FORCED_ON) && !r.caster().received(ForcedRites.FORCED_ON), "the victim, and only the victim, was told: " + r.subject().heard());
            });
        } finally {
            SireCall.overridePlayerLookup(null);
            giver.discard();
            BloodlineAccess.set(giver, BloodlineState.NONE);
            ForcedRiteGameTests.clean(helper, r);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theLineageRiteAwakensADownedHumanWhoWouldNotSneak(GameTestHelper helper) {
        if (ForcedRiteGameTests.skip(helper, "rite_of_lineage_awaken")) {
            return;
        }
        ForcedRiteGameTests.Rig r = ForcedRiteGameTests.rig(helper, BloodlineState.NONE, BloodlineState.NONE);
        try {
            TestPlayers.withPvp(helper.getLevel(), true, () -> {
                Downed.startSnapped(r.subject(), 600);
                helper.assertTrue(ForcedRites.costFactor(helper.getLevel(), centre(helper), r.caster().getUUID(), "rite_of_lineage_awaken") == 1.5, "the force was not charged");
                start(helper, "rite_of_lineage_awaken", r.caster(), List.of(new ItemStack(item("supernaturalbloodlines:moonstone")), new ItemStack(Items.BONE, 3)));
                helper.assertTrue(BloodlineAccess.get(r.subject()).wolf().lineage() != WolfState.Lineage.NONE, "the lineage was not awakened: " + r.subject().heard());
                helper.assertTrue(r.subject().received(ForcedRites.FORCED_ON) && !r.caster().received(ForcedRites.FORCED_ON), "the victim, and only the victim, was told: " + r.subject().heard());
            });
        } finally {
            de.teamlapen.vampirism.api.VampirismAPI.factionPlayerHandler(r.subject()).leaveFaction(false);
            ForcedRiteGameTests.clean(helper, r);
        }
        helper.succeed();
    }

    private static List<ItemStack> bottles(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(centre(helper)).inflate(1.5)).stream().map(ItemEntity::getItem)
                .filter(s -> s.is(SpeciesRegistries.VAMPIRE_BLOOD.get())).toList();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void hybridsBloodIsForcedFromDownedKlausOnlyAndSealedAsHis(GameTestHelper helper) {
        if (ForcedRiteGameTests.skip(helper, "hybrid_blood")) {
            return;
        }
        RecordingPlayer caster = RecordingPlayer.createPvpAware(helper);
        place(helper, caster);
        caster.setPos(net.minecraft.world.phys.Vec3.atBottomCenterOf(centre(helper)).add(6, 1, 0));
        try {
            TestPlayers.withPvp(helper.getLevel(), true, () -> {
                for (NpcOriginal which : List.of(NpcOriginal.MIKAEL, NpcOriginal.KLAUS)) {
                    LivingEntity npc = helper.spawn(EntityType.ZOMBIE, new BlockPos(8, 1, 8));
                    ((net.minecraft.world.entity.Mob) npc).setNoAi(true);
                    npc.setData(SpeciesRegistries.ORIGINAL_ROOT, which.id());
                    npc.setData(SpeciesRegistries.NPC_OPEN, true);
                    try {
                        start(helper, "hybrid_blood", caster, List.of(new ItemStack(Items.GLASS_BOTTLE)));
                        List<ItemStack> made = bottles(helper);
                        if (which == NpcOriginal.KLAUS) {
                            BloodSource source = made.size() == 1 ? BloodStamp.read(made.get(0)).orElse(null) : null;
                            helper.assertTrue(source != null && source.kind() == BloodKind.ORIGINAL_HYBRID && source.id().equals(NpcOriginal.KLAUS.uuid()), "Klaus's bottle: " + made);
                        } else {
                            helper.assertTrue(made.isEmpty(), "Mikael is no hybrid, and gave Hybrid's Blood");
                        }
                    } finally {
                        npc.discard();
                        clearDropped(helper);
                    }
                }
            });
        } finally {
            remove(helper, caster);
            BloodlineAccess.set(caster, BloodlineState.NONE);
        }
        helper.succeed();
    }
}

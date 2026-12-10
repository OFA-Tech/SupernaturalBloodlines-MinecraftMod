package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.blood.BloodKind;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.NpcOriginal;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.gametest.RecordingPlayer;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;
import net.ofatech.supernaturalbloodlines.parts.species.item.BloodBottles;
import net.ofatech.supernaturalbloodlines.parts.species.item.BloodStamp;
import net.ofatech.supernaturalbloodlines.parts.species.item.SiresBloodItem;
import net.ofatech.supernaturalbloodlines.parts.species.sireline.SiresBlood;

/**
 * Sire's Blood taken from a vampire is drunk like Vampire Blood (R475): sealed with the source's real kind, decided by the same table and run by the same
 * executor; one taken from a human or a beast is not drinkable. The werewolf's hybrid transition from Klaus's Sire's Blood is in
 * {@link BloodBottleWerewolfGameTests}, the Rite of Severance in {@link SeveranceRiteGameTests}.
 */
@PrefixGameTestTemplate(false)
public final class SiresBloodDrinkGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    static final UUID KLAUS = NpcOriginal.KLAUS.uuid();

    private SiresBloodDrinkGameTests() {
    }

    /** One drink the way a player does it: the item's use, then the end of the drink. @return whether the drink started */
    public static boolean drink(GameTestHelper helper, ServerPlayer p, ItemStack bottle) {
        BloodTestSupport.aTickLater(p);
        p.setItemInHand(InteractionHand.MAIN_HAND, bottle);
        boolean started = bottle.use(helper.getLevel(), p, InteractionHand.MAIN_HAND).getResult().consumesAction();
        if (started) {
            p.setItemInHand(InteractionHand.MAIN_HAND, bottle.finishUsingItem(helper.getLevel(), p));
        }
        return started;
    }

    private static void hit(ServerPlayer attacker, net.minecraft.world.entity.LivingEntity victim) {
        var server = attacker.getServer();
        boolean pvp = server.isPvpAllowed();
        server.setPvpAllowed(true);
        try {
            victim.setHealth(victim.getMaxHealth());
            victim.hurt(attacker.damageSources().playerAttack(attacker), 2f);
        } finally {
            server.setPvpAllowed(pvp);
        }
    }

    private static ItemStack bloodIn(ServerPlayer p) {
        return p.getInventory().items.stream().filter(s -> s.is(SpeciesRegistries.SIRES_BLOOD.get())).findFirst().orElse(ItemStack.EMPTY);
    }

    private static ServerPlayer taker(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createDuelist(helper);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SpeciesRegistries.SILVER_DAGGER.get()));
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.GLASS_BOTTLE, 2));
        return p;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aVampiresSiresBloodHoldsTheRealKindAndAZombiesIsNotDrinkable(GameTestHelper helper) {
        ServerPlayer victim = TestPlayers.createDuelist(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(victim).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1), "could not make a vampire");
        BloodlineAccess.set(victim, BloodlineState.NONE.toBuilder().species(Species.HYBRID).build());
        ServerPlayer taker = taker(helper);
        hit(taker, victim);
        ItemStack blood = bloodIn(taker);
        helper.assertTrue(!blood.isEmpty() && BloodStamp.kindOf(blood) == BloodKind.HYBRID && SiresBloodItem.isDrinkable(blood), "a hybrid vampire's blood is " + BloodStamp.kindOf(blood));
        helper.assertTrue(victim.getUUID().equals(SiresBloodItem.sourceOf(blood)), "the blood is bound to " + SiresBloodItem.sourceOf(blood));

        var zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        zombie.setNoAi(true);
        zombie.hurt(taker.damageSources().playerAttack(taker), 1f);
        ItemStack beast = taker.getInventory().items.stream().filter(s -> s != blood && s.is(SpeciesRegistries.SIRES_BLOOD.get())).findFirst().orElse(ItemStack.EMPTY);
        helper.assertTrue(!beast.isEmpty() && !SiresBloodItem.isDrinkable(beast), "a zombie's blood is drinkable");
        ServerPlayer human = TestPlayers.createMortal(helper);
        // owner 2026-12-10: every bottle can be drunk, so a sealed one is drunk for nothing: the bottle used up, nobody marked
        helper.assertTrue(drink(helper, human, beast) && human.getMainHandItem().is(Items.GLASS_BOTTLE) && BloodlineAccess.get(human).vampireBloodUntil() == 0,
                "a zombie's blood was not drunk for nothing");
        zombie.discard();
        BloodlineAccess.set(victim, BloodlineState.NONE);
        VampirismAPI.factionPlayerHandler(victim).leaveFaction(false);
        helper.succeed();
    }

    /** A human who drinks Klaus's Sire's Blood is marked exactly as by his Vampire Blood and, dying, turns with him as the pending sire. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHumanDrinkingKlausesSiresBloodStartsTurningAsWithVampireBlood(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        try {
            ItemStack blood = SiresBloodItem.of(KLAUS, "Klaus");
            helper.assertTrue(BloodStamp.kindOf(blood) == BloodKind.ORIGINAL_HYBRID && BloodStamp.read(blood).filter(s -> s.npc() && s.id().equals(KLAUS)).isPresent(), "Klaus's bottle is " + BloodStamp.read(blood));
            helper.assertTrue(drink(helper, p, blood) && p.getMainHandItem().is(Items.GLASS_BOTTLE), "the drink did not start or the bottle was not used up");
            helper.assertTrue(BloodlineAccess.get(p).vampireBloodUntil() != 0 && p.hasEffect(SpeciesRegistries.ORIGINAL_BLOOD_EFFECT), "a human is not marked by it");
            p.hurt(helper.getLevel().damageSources().generic(), 1000f);
            helper.assertTrue(BloodlineAccess.get(p).inTurning() && KLAUS.equals(BloodlineAccess.get(p).pendingSire()), "no turning with Klaus as the pending sire: " + BloodlineAccess.get(p));
        } finally {
            VampirismAPI.factionPlayerHandler(p).leaveFaction(false);
            BloodlineAccess.set(p, BloodlineState.NONE);
        }
        helper.succeed();
    }

    /** Owner 2026-12-10: every bottle can be drunk. Where the table refuses Vampire Blood the drink does nothing: the bottle is used up and the drinker told so. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aVampireDrinksItForNothing(GameTestHelper helper) {
        RecordingPlayer vampire = RecordingPlayer.create(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(vampire).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1), "could not make a vampire");
        try {
            ItemStack blood = SiresBloodItem.of(KLAUS, "Klaus");
            helper.assertTrue(drink(helper, vampire, blood) && vampire.getMainHandItem().is(Items.GLASS_BOTTLE), "a vampire could not drink it, or the bottle was kept");
            helper.assertTrue(vampire.receivedOnActionBar(BloodBottles.NO_EFFECT) && !vampire.receivedOnActionBar(BloodBottles.REFUSED), "it was not told to do nothing: " + vampire.heard());
            helper.assertTrue(VampirismAPI.factionPlayerHandler(vampire).getCurrentFaction() == VReference.VAMPIRE_FACTION && BloodlineAccess.get(vampire).vampireBloodUntil() == 0,
                    "the drink changed the vampire: " + BloodlineAccess.get(vampire));
        } finally {
            VampirismAPI.factionPlayerHandler(vampire).leaveFaction(false);
        }
        helper.succeed();
    }

    /** The tooltip keeps the name the taker knows and shows no kind. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void theTooltipNamesTheSourceAndNoKind(GameTestHelper helper) {
        ItemStack blood = SiresBloodItem.of(KLAUS, "Klaus");
        List<Component> lines = new ArrayList<>();
        blood.getItem().appendHoverText(blood, net.minecraft.world.item.Item.TooltipContext.EMPTY, lines, TooltipFlag.NORMAL);
        String text = lines.stream().map(Component::getString).reduce("", (a, b) -> a + " " + b).toLowerCase(java.util.Locale.ROOT);
        helper.assertTrue(text.contains("klaus") && !text.contains("original") && !text.contains("hybrid") && !text.contains("common"), "the tooltip is: " + text);
        helper.succeed();
    }
}

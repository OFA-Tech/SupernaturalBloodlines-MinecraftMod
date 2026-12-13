package net.ofatech.supernaturalbloodlines.parts.artifacts.gametest;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.werewolves.api.WReference;
import de.teamlapen.werewolves.config.WerewolvesConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;
import net.ofatech.supernaturalbloodlines.parts.artifacts.jewellery.Metal;
import net.ofatech.supernaturalbloodlines.parts.artifacts.werewolves.WolfsbaneStrains;

/** Task 3: silver jewellery hurts werewolves like Werewolves' silver armour and tools, in all three cases (spec 3.5). */
@PrefixGameTestTemplate(false)
public final class JewellerySilverGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final ResourceLocation WEREWOLF_MOB = ResourceLocation.parse("werewolves:werewolf_beast");

    private JewellerySilverGameTests() {
    }

    private static Holder<MobEffect> silverEffect() {
        return BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse("werewolves:silver")).orElseThrow();
    }

    private static ServerPlayer werewolf(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createVulnerable(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(WReference.WEREWOLF_FACTION, 1), "could not make a werewolf");
        return p;
    }

    private static ItemStack piece(net.minecraft.world.item.Item item, Metal metal) {
        ItemStack s = new ItemStack(item);
        s.set(ArtifactItems.METAL.get(), metal);
        return s;
    }

    /** A werewolf mob; the id is checked, since an unknown id silently gives the registry's default (a pig). */
    @SuppressWarnings("unchecked")
    private static Mob werewolfMob(GameTestHelper helper, BlockPos at) {
        helper.assertTrue(BuiltInRegistries.ENTITY_TYPE.containsKey(WEREWOLF_MOB), "setup: " + WEREWOLF_MOB + " is not an entity");
        Mob mob = helper.spawnWithNoFreeWill((EntityType<Mob>) BuiltInRegistries.ENTITY_TYPE.get(WEREWOLF_MOB), at);
        helper.assertTrue(WolfsbaneStrains.isWerewolfType(mob), "setup: " + WEREWOLF_MOB + " is not a werewolf type");
        return mob;
    }

    /** Ticks of the player's own tick event: a test player is never ticked by a connection, so its tick event never fires on its own (ServerPlayer.tick skips it). */
    private static void tick(ServerPlayer p, int ticks) {
        for (int i = 0; i < ticks; i++) {
            p.tickCount++;
            NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(p));
        }
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void werewolfWearingSilverGetsSilver(GameTestHelper helper) {
        if (!ModList.get().isLoaded("werewolves")) {
            helper.succeed();
            return;
        }
        ServerPlayer wolf = werewolf(helper);
        helper.assertTrue(!wolf.hasEffect(silverEffect()), "control: Silver before wearing anything");
        // unbound on purpose: silver burns whoever wears it
        wolf.getInventory().items.set(5, piece(ArtifactItems.SUN_RING.get(), Metal.SILVER));
        tick(wolf, 20);
        MobEffectInstance silver = wolf.getEffect(silverEffect());
        helper.assertTrue(silver != null, "a werewolf wearing a silver ring has no Silver");
        helper.assertTrue(silver.getAmplifier() == 1 && silver.getDuration() <= 20, "Silver is not Werewolves' worn-silver effect (20 ticks, amp 1): " + silver);

        ServerPlayer wolf2 = werewolf(helper);
        wolf2.getInventory().items.set(5, piece(ArtifactItems.SUN_RING.get(), Metal.GOLD));
        tick(wolf2, 20);
        helper.assertFalse(wolf2.hasEffect(silverEffect()), "a werewolf wearing a gold ring got Silver");

        ServerPlayer human = TestPlayers.createVulnerable(helper);
        human.getInventory().items.set(5, piece(ArtifactItems.SUN_RING.get(), Metal.SILVER));
        tick(human, 20);
        helper.assertFalse(human.hasEffect(silverEffect()), "a human wearing silver got Silver");
        helper.succeed();
    }

    private static ItemStack bound(net.minecraft.world.item.Item item, Metal metal, ServerPlayer owner) {
        ItemStack s = piece(item, metal);
        s.set(ArtifactItems.BOUND_TO.get(), owner.getUUID());
        return s;
    }

    /**
     * Owner ruling 2026-12-13: a piece never burns the player it is bound to when its stone serves that player's kind. A werewolf's own silver Moon Ring and Locket
     * keep the moon and do not burn; someone else's silver ring and an unbound silver locket still do.
     */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWerewolfsOwnSilverMoonPiecesDoNotBurnThem(GameTestHelper helper) {
        if (!ModList.get().isLoaded("werewolves")) {
            helper.succeed();
            return;
        }
        ServerPlayer wolf = werewolf(helper);
        wolf.getInventory().items.set(5, bound(ArtifactItems.MOON_RING.get(), Metal.SILVER, wolf));
        wolf.getInventory().items.set(6, bound(ArtifactItems.MOON_NECKLACE.get(), Metal.SILVER, wolf));
        tick(wolf, 20);
        helper.assertFalse(wolf.hasEffect(silverEffect()), "a werewolf is burned by their own bound silver Moon Ring and Locket");
        helper.assertTrue(net.ofatech.supernaturalbloodlines.shared.werewolves.MoonControl.of(wolf) != net.ofatech.supernaturalbloodlines.shared.werewolves.MoonControl.Control.NONE,
                "the bound Moon Ring no longer gives control");

        ServerPlayer owner = werewolf(helper);
        ServerPlayer other = werewolf(helper);
        other.getInventory().items.set(5, bound(ArtifactItems.MOON_RING.get(), Metal.SILVER, owner));
        tick(other, 20);
        helper.assertTrue(other.hasEffect(silverEffect()), "someone else's silver Moon Ring does not burn a werewolf");

        ServerPlayer loose = werewolf(helper);
        loose.getInventory().items.set(5, piece(ArtifactItems.MOON_NECKLACE.get(), Metal.SILVER));
        tick(loose, 20);
        helper.assertTrue(loose.hasEffect(silverEffect()), "an unbound silver Moon Locket does not burn a werewolf");

        // the shield is the stone's, not the binding's: a werewolf's own bound silver Sun Ring still burns them (the sun serves no pure werewolf)
        ServerPlayer sunWolf = werewolf(helper);
        sunWolf.getInventory().items.set(5, bound(ArtifactItems.SUN_RING.get(), Metal.SILVER, sunWolf));
        tick(sunWolf, 20);
        helper.assertTrue(sunWolf.hasEffect(silverEffect()), "a werewolf's own silver Sun Ring does not burn them");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridsOwnSilverSunRingDoesNotBurnThem(GameTestHelper helper) {
        if (!ModList.get().isLoaded("werewolves")) {
            helper.succeed();
            return;
        }
        for (var species : new net.ofatech.supernaturalbloodlines.core.bloodline.Species[] {
                net.ofatech.supernaturalbloodlines.core.bloodline.Species.HYBRID, net.ofatech.supernaturalbloodlines.core.bloodline.Species.TRIBRID,
                net.ofatech.supernaturalbloodlines.core.bloodline.Species.ORIGINAL_HYBRID}) {
            ServerPlayer hybrid = TestPlayers.createVulnerable(helper);
            net.ofatech.supernaturalbloodlines.core.BloodlineAccess.set(hybrid,
                    net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState.NONE.toBuilder().species(species).build());
            helper.assertTrue(WolfsbaneStrains.isWerewolfType(hybrid), "setup: a " + species + " is not a werewolf type");
            hybrid.getInventory().items.set(5, bound(ArtifactItems.SUN_RING.get(), Metal.SILVER, hybrid));
            hybrid.getInventory().items.set(6, bound(ArtifactItems.MOON_BRACELET.get(), Metal.SILVER, hybrid));
            tick(hybrid, 20);
            helper.assertFalse(hybrid.hasEffect(silverEffect()), "a " + species + " is burned by their own bound silver Sun Ring or Moon Bracelet");
            // a silver Vervain piece serves nobody's wolf side: it still burns
            hybrid.getInventory().items.set(7, bound(ArtifactItems.VERVAIN_RING.get(), Metal.SILVER, hybrid));
            tick(hybrid, 20);
            helper.assertTrue(hybrid.hasEffect(silverEffect()), "a " + species + "'s own silver Vervain Ring does not burn them");
        }
        helper.succeed();
    }

    /** Old rings: a werewolf's Moon Ring carried at login is bound and given silver by the two one-time migrations, and must not start burning them. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void anOldMoonRingConvertedAtLoginDoesNotBurnItsWerewolf(GameTestHelper helper) {
        if (!ModList.get().isLoaded("werewolves")) {
            helper.succeed();
            return;
        }
        ServerPlayer wolf = werewolf(helper);
        wolf.getInventory().items.set(5, new ItemStack(ArtifactItems.MOON_RING.get()));
        net.ofatech.supernaturalbloodlines.parts.artifacts.RingMigration.run(wolf);
        net.ofatech.supernaturalbloodlines.parts.artifacts.RingMigration.runMetal(wolf);
        ItemStack ring = wolf.getInventory().items.get(5);
        helper.assertTrue(wolf.getUUID().equals(ring.get(ArtifactItems.BOUND_TO.get())) && ring.get(ArtifactItems.METAL.get()) == Metal.SILVER,
                "setup: the migrations did not bind the ring and make it silver");
        tick(wolf, 20);
        helper.assertFalse(wolf.hasEffect(silverEffect()), "an old Moon Ring converted at login burns its werewolf");
        helper.succeed();
    }

    /** The Gilbert signet is netherite or black: even with a silver metal set by hand it burns nobody. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void theGilbertSignetBurnsNobody(GameTestHelper helper) {
        if (!ModList.get().isLoaded("werewolves")) {
            helper.succeed();
            return;
        }
        ServerPlayer wolf = werewolf(helper);
        wolf.getInventory().items.set(5, piece(ArtifactItems.RESURRECTION_RING.get(), Metal.SILVER));
        tick(wolf, 20);
        helper.assertFalse(wolf.hasEffect(silverEffect()), "the Gilbert signet burns a werewolf");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void werewolfHittingSilverWearerGetsSilver(GameTestHelper helper) {
        if (!ModList.get().isLoaded("werewolves")) {
            helper.succeed();
            return;
        }
        ServerPlayer wearer = TestPlayers.createVulnerable(helper);
        wearer.getInventory().items.set(5, piece(ArtifactItems.SUN_BRACELET.get(), Metal.SILVER));
        Mob wolf = werewolfMob(helper, new BlockPos(1, 1, 1));
        wearer.invulnerableTime = 0;
        wearer.hurt(wearer.damageSources().mobAttack(wolf), 1f);
        MobEffectInstance silver = wolf.getEffect(silverEffect());
        helper.assertTrue(silver != null, "a werewolf that hit a silver bracelet wearer has no Silver");
        int perPiece = WerewolvesConfig.BALANCE.UTIL.silverArmorAttackEffectDuration.get();
        helper.assertTrue(silver.getDuration() == perPiece && silver.getAmplifier() == 0, "the attacker's Silver is not Werewolves' silver-armour rule for one piece: " + silver);

        // two silver pieces count twice, as two silver armour pieces do
        ServerPlayer twoPieces = TestPlayers.createVulnerable(helper);
        twoPieces.getInventory().items.set(5, piece(ArtifactItems.SUN_BRACELET.get(), Metal.SILVER));
        twoPieces.getInventory().items.set(6, piece(ArtifactItems.VERVAIN_NECKLACE.get(), Metal.SILVER));
        Mob wolf3 = werewolfMob(helper, new BlockPos(3, 1, 1));
        twoPieces.invulnerableTime = 0;
        twoPieces.hurt(twoPieces.damageSources().mobAttack(wolf3), 1f);
        MobEffectInstance twice = wolf3.getEffect(silverEffect());
        helper.assertTrue(twice != null && twice.getDuration() == 2 * perPiece, "two silver pieces did not double the attacker's Silver: " + twice);

        ServerPlayer goldWearer = TestPlayers.createVulnerable(helper);
        goldWearer.getInventory().items.set(5, piece(ArtifactItems.SUN_BRACELET.get(), Metal.GOLD));
        Mob wolf2 = werewolfMob(helper, new BlockPos(2, 1, 1));
        goldWearer.invulnerableTime = 0;
        goldWearer.hurt(goldWearer.damageSources().mobAttack(wolf2), 1f);
        helper.assertFalse(wolf2.hasEffect(silverEffect()), "a werewolf that hit a gold bracelet wearer got Silver");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void silverRingPunchMarksWerewolf(GameTestHelper helper) {
        if (!ModList.get().isLoaded("werewolves")) {
            helper.succeed();
            return;
        }
        ServerPlayer puncher = TestPlayers.createMortal(helper);
        puncher.getInventory().items.set(5, piece(ArtifactItems.SUN_RING.get(), Metal.SILVER));
        puncher.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        Mob wolf = werewolfMob(helper, new BlockPos(1, 1, 1));
        puncher.attack(wolf);
        MobEffectInstance silver = wolf.getEffect(silverEffect());
        helper.assertTrue(silver != null, "a werewolf punched by a silver ring wearer has no Silver");
        helper.assertTrue(silver.getDuration() <= WerewolvesConfig.BALANCE.UTIL.silverItemEffectDuration.get() && silver.getDuration() > 20,
                "the punched werewolf's Silver is not Werewolves' silver-item duration: " + silver);

        // with a (non-silver) sword in hand only Werewolves' own rule applies, which an iron sword does not trigger
        ServerPlayer armed = TestPlayers.createMortal(helper);
        armed.getInventory().items.set(5, piece(ArtifactItems.SUN_RING.get(), Metal.SILVER));
        armed.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        Mob wolf2 = werewolfMob(helper, new BlockPos(2, 1, 1));
        armed.attack(wolf2);
        helper.assertFalse(wolf2.hasEffect(silverEffect()), "a sword-armed silver ring wearer gave Silver from the ring");

        // a non-werewolf target is not marked
        ServerPlayer other = TestPlayers.createMortal(helper);
        other.getInventory().items.set(5, piece(ArtifactItems.SUN_RING.get(), Metal.SILVER));
        LivingEntity zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 1, 1));
        other.attack(zombie);
        helper.assertFalse(zombie.hasEffect(silverEffect()), "a zombie punched by a silver ring wearer got Silver");
        helper.succeed();
    }
}

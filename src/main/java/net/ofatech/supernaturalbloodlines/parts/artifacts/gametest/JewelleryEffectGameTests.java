package net.ofatech.supernaturalbloodlines.parts.artifacts.gametest;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.CompulsionImmunity;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;
import net.ofatech.supernaturalbloodlines.parts.artifacts.SunRing;
import net.ofatech.supernaturalbloodlines.parts.artifacts.jewellery.JewelleryTags;
import net.ofatech.supernaturalbloodlines.parts.artifacts.jewellery.Metal;
import net.ofatech.supernaturalbloodlines.shared.werewolves.MoonControl;

/** Task 2: effects read the master tags through the bound-worn lookup. */
@PrefixGameTestTemplate(false)
public final class JewelleryEffectGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final ResourceKey<DamageType> SUN_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.parse("vampirism:sun_damage"));

    private JewelleryEffectGameTests() {
    }

    private static ServerPlayer vampire(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createVulnerable(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1), "could not make a vampire");
        return p;
    }

    private static DamageSource sun(GameTestHelper helper) {
        return new DamageSource(helper.getLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(SUN_DAMAGE));
    }

    private static ItemStack bound(ItemStack s, Player p) {
        s.set(ArtifactItems.BOUND_TO.get(), p.getUUID());
        return s;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void sunNecklaceStopsSunDamage(GameTestHelper helper) {
        if (!ModList.get().isLoaded("vampirism")) {
            helper.succeed();
            return;
        }
        ServerPlayer vamp = vampire(helper);
        ItemStack necklace = bound(new ItemStack(ArtifactItems.SUN_NECKLACE.get()), vamp);
        vamp.getInventory().items.set(5, necklace);

        vamp.setHealth(20f);
        vamp.invulnerableTime = 0;
        vamp.hurt(sun(helper), 4f);
        helper.assertTrue(vamp.getHealth() == 20f, "bound sun_necklace did not stop sun damage: " + vamp.getHealth());
        helper.assertTrue(SunRing.wornBy(vamp), "SunRing.wornBy should be true with sun_necklace");

        // unbound: hurts
        ItemStack unbound = new ItemStack(ArtifactItems.SUN_NECKLACE.get());
        vamp.getInventory().items.set(5, unbound);
        vamp.setHealth(20f);
        vamp.invulnerableTime = 0;
        vamp.hurt(sun(helper), 4f);
        helper.assertTrue(vamp.getHealth() < 20f, "unbound sun_necklace should not stop sun damage");

        // someone else's: hurts
        ItemStack foreign = bound(new ItemStack(ArtifactItems.SUN_NECKLACE.get()), TestPlayers.createMortal(helper));
        vamp.getInventory().items.set(5, foreign);
        vamp.setHealth(20f);
        vamp.invulnerableTime = 0;
        vamp.hurt(sun(helper), 4f);
        helper.assertTrue(vamp.getHealth() < 20f, "foreign sun_necklace should not stop sun damage");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void vervainJewelleryBlocksCompulsionOnly(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createVulnerable(helper);
        ItemStack ring = bound(new ItemStack(ArtifactItems.VERVAIN_RING.get()), p);
        p.getInventory().items.set(5, ring);

        helper.assertTrue(ArtifactItems.isBoundWorn(p, JewelleryTags.VERVAIN), "vervain_ring should satisfy isBoundWorn(VERVAIN)");
        // compulsion only: the burn on biters and barehanded hitters (protects) stays the tea's and the offhand herb's
        helper.assertFalse(net.ofatech.supernaturalbloodlines.parts.artifacts.VervainRules.protects(p), "a vervain ring made its wearer burn biters");
        // compulsion immunity is registered at init; players are always immune, so test via the predicate directly
        // The VervainRules.compulsionImmune check is what we need to verify
        helper.assertTrue(net.ofatech.supernaturalbloodlines.parts.artifacts.VervainRules.compulsionImmune(p),
                "bound vervain_ring should grant compulsion immunity");

        // unbound: no immunity from jewellery
        ItemStack unbound = new ItemStack(ArtifactItems.VERVAIN_RING.get());
        p.getInventory().items.set(5, unbound);
        helper.assertFalse(net.ofatech.supernaturalbloodlines.parts.artifacts.VervainRules.compulsionImmune(p),
                "unbound vervain_ring should not grant compulsion immunity");

        // someone else's: no immunity
        ItemStack foreign = bound(new ItemStack(ArtifactItems.VERVAIN_RING.get()), TestPlayers.createMortal(helper));
        p.getInventory().items.set(5, foreign);
        helper.assertFalse(net.ofatech.supernaturalbloodlines.parts.artifacts.VervainRules.compulsionImmune(p),
                "foreign vervain_ring should not grant compulsion immunity");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void vervainJewelleryWeakensVampireWearer(GameTestHelper helper) {
        if (!ModList.get().isLoaded("vampirism")) {
            helper.succeed();
            return;
        }
        // spec 3.5 Touch and Q8: vervain jewellery counts as the sealed pouch; a vampiric wearer or carrier is weakened and never burned, and still compulsion-immune
        ServerPlayer vamp = vampire(helper);
        vamp.getInventory().items.set(5, bound(new ItemStack(ArtifactItems.VERVAIN_BRACELET.get()), vamp));
        vamp.setHealth(vamp.getMaxHealth());
        net.ofatech.supernaturalbloodlines.parts.artifacts.touch.Touch.scan(vamp);
        helper.assertTrue(vamp.hasEffect(MobEffects.WEAKNESS), "a vampire wearing a bound vervain bracelet is not weakened");
        helper.assertTrue(vamp.getHealth() == vamp.getMaxHealth(), "a vampire wearing a vervain bracelet was burned: " + vamp.getHealth());
        helper.assertTrue(net.ofatech.supernaturalbloodlines.parts.artifacts.VervainRules.compulsionImmune(vamp), "the weakened wearer lost compulsion immunity");

        // carried unbound it is still vervain against the skin, as the unbound sealed pouch: weakens, never burns, but gives no immunity (that needs binding)
        ServerPlayer carrier = vampire(helper);
        carrier.getInventory().items.set(5, new ItemStack(ArtifactItems.VERVAIN_BRACELET.get()));
        carrier.setHealth(carrier.getMaxHealth());
        net.ofatech.supernaturalbloodlines.parts.artifacts.touch.Touch.scan(carrier);
        helper.assertTrue(carrier.hasEffect(MobEffects.WEAKNESS) && carrier.getHealth() == carrier.getMaxHealth(), "an unbound carried vervain bracelet did not act as the sealed pouch");
        helper.assertFalse(net.ofatech.supernaturalbloodlines.parts.artifacts.VervainRules.compulsionImmune(carrier), "an unbound vervain bracelet gave compulsion immunity");

        // control: the loose herb in hand does burn, so "never burned" above is the jewellery's rule and not a scan that burns nothing
        ServerPlayer holder = vampire(helper);
        holder.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(ArtifactItems.VERVAIN.get()));
        holder.setHealth(holder.getMaxHealth());
        holder.invulnerableTime = 0;
        net.ofatech.supernaturalbloodlines.parts.artifacts.touch.Touch.scan(holder);
        helper.assertTrue(holder.getHealth() < holder.getMaxHealth(), "control: loose vervain in hand did not burn");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void sameStoneTwiceActsOnce(GameTestHelper helper) {
        if (!ModList.get().isLoaded("vampirism")) {
            helper.succeed();
            return;
        }
        // two bound resurrection rings and one lethal supernatural blow: one revival, one charge from one ring
        ServerPlayer p = TestPlayers.createMortal(helper);
        p.getInventory().items.set(5, ResurrectionVervainGameTests.ring(p, 3));
        p.getInventory().items.set(6, ResurrectionVervainGameTests.ring(p, 3));
        @SuppressWarnings("unchecked")
        net.minecraft.world.entity.Mob vampire = helper.spawnWithNoFreeWill((net.minecraft.world.entity.EntityType<net.minecraft.world.entity.Mob>)
                BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("vampirism:vampire")), new net.minecraft.core.BlockPos(1, 1, 1));
        helper.assertTrue(BuiltInRegistries.ENTITY_TYPE.getKey(vampire.getType()).toString().equals("vampirism:vampire"), "setup: no vampire mob");
        p.setHealth(p.getMaxHealth());
        p.invulnerableTime = 0;
        p.hurt(p.damageSources().mobAttack(vampire), 1000f);
        int a = p.getInventory().items.get(5).getOrDefault(ArtifactItems.CHARGES.get(), -1);
        int b = p.getInventory().items.get(6).getOrDefault(ArtifactItems.CHARGES.get(), -1);
        helper.assertTrue(!p.isDeadOrDying(), "two rings did not bring the wearer back");
        helper.assertTrue(a + b == 5 && (a == 2 || b == 2), "one death should take one charge from one ring, rings now " + a + " and " + b);
        helper.succeed();
    }
    @GameTest(template = "empty", templateNamespace = NS)
    public static void differentStonesCombine(GameTestHelper helper) {
        if (!ModList.get().isLoaded("vampirism")) {
            helper.succeed();
            return;
        }
        ServerPlayer vamp = vampire(helper);
        ItemStack sunRing = bound(new ItemStack(ArtifactItems.SUN_RING.get()), vamp);
        ItemStack vervainNecklace = bound(new ItemStack(ArtifactItems.VERVAIN_NECKLACE.get()), vamp);
        vamp.getInventory().items.set(5, sunRing);
        vamp.getInventory().items.set(6, vervainNecklace);

        vamp.setHealth(20f);
        vamp.invulnerableTime = 0;
        vamp.hurt(sun(helper), 4f);
        helper.assertTrue(vamp.getHealth() == 20f && SunRing.wornBy(vamp), "sun_ring + vervain_necklace: the sun still hurt: " + vamp.getHealth());
        helper.assertTrue(net.ofatech.supernaturalbloodlines.parts.artifacts.VervainRules.compulsionImmune(vamp),
                "sun_ring + vervain_necklace: compulsion immunity should work");
        helper.succeed();
    }
}

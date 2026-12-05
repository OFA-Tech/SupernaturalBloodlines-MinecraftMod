package net.ofatech.supernaturalbloodlines.parts.enchantedcurses.gametest;

import java.util.List;
import net.favouriteless.enchanted.common.enchanted.poppet.PoppetColour;
import net.favouriteless.enchanted.common.enchanted.poppet.PoppetHelper;
import net.favouriteless.enchanted.common.init.EItems;
import net.favouriteless.enchanted.common.items.poppets.PlayerPoppetItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.enchantedcurses.PartItems;

/**
 * The Sun Poppet. Enchanted only consults player poppets on a would-be lethal hit (damage at least the player's health), so a poppet
 * "absorbs" a lethal hit of its damage type: that hit is cancelled and the poppet is used.
 */
@PrefixGameTestTemplate(false)
public final class EnchantedCursesPoppetGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private EnchantedCursesPoppetGameTests() {
    }
    static DamageSource damage(GameTestHelper helper, ResourceKey<DamageType> key) {
        return new DamageSource(helper.getLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key));
    }

    static DamageSource damage(GameTestHelper helper, String id) {
        return damage(helper, ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.parse(id)));
    }

    static void bound(ServerPlayer player, Item poppet) {
        ItemStack stack = new ItemStack(poppet);
        PoppetHelper.bind(stack, player);
        player.getInventory().add(stack);
    }

    /** {@code Inventory.add} copies a damageable stack, so look at what is in the inventory, not the original. */
    static boolean used(ServerPlayer player, Item poppet) {
        for (ItemStack s : player.getInventory().items) {
            if (s.is(poppet)) {
                return s.getDamageValue() > 0;
            }
        }
        return true;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void sunPoppetAbsorbsSunDamage(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.createVulnerable(helper);
        Item poppet = PartItems.SUN_POPPET.get();
        bound(player, poppet);
        float before = player.getHealth();
        player.hurt(damage(helper, "vampirism:sun_damage"), before + 100);
        helper.assertTrue(player.isAlive(), "a lethal sun hit killed a player with a bound sun poppet");
        helper.assertTrue(player.getHealth() == before, "lethal sun damage got through: " + player.getHealth() + " of " + before);
        helper.assertTrue(used(player, poppet), "the sun poppet was not used");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void sunPoppetIgnoresOtherDamage(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.createVulnerable(helper);
        Item poppet = PartItems.SUN_POPPET.get();
        bound(player, poppet);
        float before = player.getHealth();
        player.hurt(damage(helper, DamageTypes.ON_FIRE), before + 100);
        helper.assertTrue(!player.isAlive() && player.getHealth() <= 0, "a lethal fire hit was absorbed by the sun poppet");
        helper.assertTrue(!used(player, poppet), "a non-sun hit used up the sun poppet");

        PlayerPoppetItem item = (PlayerPoppetItem) poppet;
        helper.assertTrue(item.protectsAgainst(damage(helper, "vampirism:sun_damage")), "sun damage is not protected");
        for (String other : List.of("vampirism:holy_water", "vampirism:vampire_on_fire", "vampirism:blood_loss", "minecraft:generic_kill", "minecraft:magic")) {
            helper.assertTrue(!item.protectsAgainst(damage(helper, other)), other + " is protected by the sun poppet");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void sunPoppetIgnoresNonLethalHits(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.createVulnerable(helper);
        Item poppet = PartItems.SUN_POPPET.get();
        bound(player, poppet);
        float before = player.getHealth();
        player.hurt(damage(helper, "vampirism:sun_damage"), 1);
        helper.assertTrue(player.getHealth() < before, "a non-lethal sun hit did no damage");
        helper.assertTrue(!used(player, poppet), "a non-lethal hit used up the poppet");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void poppetsMatchEnchantedStyle(GameTestHelper helper) {
        PlayerPoppetItem sun = PartItems.SUN_POPPET.get();
        int durability = EItems.MAGIC_POPPET.get().getDefaultInstance().getMaxDamage();
        helper.assertTrue(sun.getColour().equals(PoppetColour.FIRE), "the sun poppet is not fire coloured");
        helper.assertTrue(sun.getDefaultInstance().getMaxDamage() == durability, "durability differs from Enchanted's poppets: " + sun.getDefaultInstance().getMaxDamage());
        helper.assertTrue(sun.getDescriptionId().equals("item." + NS + ".sun_poppet"), "wrong item id");
        helper.assertTrue(helper.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(NS, "spinning/sun_poppet")).isPresent(),
                "the sun poppet recipe did not load");

        boolean werewolves = ModList.get().isLoaded("werewolves");
        helper.assertTrue((PartItems.SILVER_POPPET != null) == werewolves, "the silver poppet must exist exactly when Werewolves is loaded");
        helper.assertTrue(BuiltInRegistries.ITEM.containsKey(ResourceLocation.fromNamespaceAndPath(NS, "silver_poppet")) == werewolves,
                "silver_poppet registry entry does not follow Werewolves");
        helper.assertTrue(helper.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(NS, "spinning/silver_poppet")).isPresent() == werewolves,
                "the silver poppet recipe does not follow Werewolves");
        helper.succeed();
    }
}

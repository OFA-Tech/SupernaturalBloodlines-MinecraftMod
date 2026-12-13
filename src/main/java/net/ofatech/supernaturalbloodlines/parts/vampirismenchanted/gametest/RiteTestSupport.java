package net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.gametest;

import java.util.List;
import net.favouriteless.enchanted.common.enchanted.circle_magic.RiteType;
import net.favouriteless.enchanted.common.enchanted.circle_magic.rites.Rite;
import net.favouriteless.enchanted.common.init.EData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/** Shared by the rite GameTests: start the real rite JSON and look at what it left behind. */
public final class RiteTestSupport {
    private static final String NS = SupernaturalBloodlines.MODID;

    private RiteTestSupport() {
    }

    public static RiteType type(GameTestHelper helper, String path) {
        return helper.getLevel().registryAccess().registryOrThrow(EData.RITE_TYPES_REGISTRY)
                .get(ResourceLocation.fromNamespaceAndPath(NS, path));
    }

    public static BlockPos centre(GameTestHelper helper) {
        return helper.absolutePos(new BlockPos(8, 1, 8));
    }

    public static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    /** Starts the rite as {@code caster} with {@code items} as the consumed ingredients. */
    public static Rite start(GameTestHelper helper, String path, ServerPlayer caster, List<ItemStack> items) {
        Rite rite = type(helper, path).create(helper.getLevel(), centre(helper), caster.getUUID(), items);
        rite.start();
        return rite;
    }

    /** FakePlayers are not in the level, which is where the rites look for players: put one there on the circle. */
    public static void place(GameTestHelper helper, ServerPlayer p) {
        p.setPos(Vec3.atBottomCenterOf(centre(helper)).add(0, 1, 0));
        helper.getLevel().addNewPlayer(p);
    }

    public static void remove(GameTestHelper helper, ServerPlayer p) {
        ServerLevel level = helper.getLevel();
        level.removePlayerImmediately(p, Entity.RemovalReason.DISCARDED);
        // every rite test removes its players in a finally: leave no ItemEntity behind for the next test in this cell
        clearDropped(helper);
    }

    /** Items lying within 1.5 blocks of the circle centre (the test cells are further apart than that): what Enchanted gives back when a rite is cancelled. */
    public static int dropped(GameTestHelper helper, String itemId) {
        int n = 0;
        for (ItemEntity i : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(centre(helper)).inflate(1.5))) {
            if (i.getItem().is(item(itemId))) {
                n += i.getItem().getCount();
            }
        }
        return n;
    }

    /**
     * The rite Enchanted would start for {@code items} thrown in a medium chalk circle, read the way {@code RiteType.getFirstMatching} reads it: the registry's rites
     * sorted (more shapes, then more item entries, first; ties keep the registry's order), the first whose items are all among those thrown.
     */
    public static java.util.Optional<String> firstMatching(GameTestHelper helper, List<ItemStack> items) {
        var registry = helper.getLevel().registryAccess().registryOrThrow(EData.RITE_TYPES_REGISTRY);
        ResourceLocation medium = ResourceLocation.parse("enchanted:medium_circle");
        return registry.stream().sorted().filter(rt -> rt.getShapes().size() == 1 && rt.getShapes().keySet().stream().allMatch(h -> h.is(medium)) && covers(rt.getItems(), items)).findFirst()
                .map(rt -> registry.getKey(rt).getPath());
    }

    private static boolean covers(List<ItemStack> required, List<ItemStack> thrown) {
        List<ItemStack> left = new java.util.ArrayList<>(required.stream().map(ItemStack::copy).toList());
        for (ItemStack t : thrown) {
            for (ItemStack r : left) {
                // Enchanted's own comparison (thrown, required), so the rite_item_tags table counts as it does in a real circle
                if (net.favouriteless.enchanted.common.util.ItemUtils.isSameItemPartial(t, r)) {
                    r.shrink(t.getCount());
                }
            }
        }
        left.removeIf(ItemStack::isEmpty);
        return left.isEmpty();
    }

    public static void clearDropped(GameTestHelper helper) {
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(centre(helper)).inflate(1.5)).forEach(Entity::discard);
    }
}

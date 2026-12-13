package net.ofatech.supernaturalbloodlines.parts.artifacts.touch;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.Supernatural;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactSlots;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactsConfig;
import net.ofatech.supernaturalbloodlines.parts.artifacts.MountainAsh;
import net.ofatech.supernaturalbloodlines.parts.artifacts.touch.TouchRules.Carried;
import net.ofatech.supernaturalbloodlines.parts.artifacts.touch.TouchRules.Kind;
import net.ofatech.supernaturalbloodlines.parts.artifacts.touch.TouchRules.Outcome;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.EnchantedGarlic;

/**
 * What a creature feels from what it holds or carries (R551 to R555): the pickup refusal for loose ash, and a scan on the player's own tick that reads the
 * inventory, asks {@link TouchRules} and applies the outcome. Needs Vampirism only; the werewolf kind is handed in by the part when Werewolves is loaded
 * ({@link #setWerewolfKind}), and the items are named by item tags whose entries are all optional.
 */
public final class Touch {
    public static final TagKey<Item> LOOSE_ASH = tag("touch/loose_mountain_ash");
    public static final TagKey<Item> LOOSE_VERVAIN = tag("touch/loose_vervain");
    public static final TagKey<Item> LOOSE_WOLFSBANE = tag("touch/loose_wolfsbane");
    public static final TagKey<Item> GARLIC = tag("touch/garlic");
    public static final TagKey<Item> WOLFSBANE_POUCH = tag("touch/wolfsbane_pouch");
    public static final TagKey<Item> SEALED_VERVAIN = tag("touch/sealed_vervain");
    public static final ResourceKey<DamageType> BURN = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "touch_burn"));

    static final int SCAN_TICKS = 5;
    static final float ASH_DAMAGE = 2.0f;
    static final int ASH_COOLDOWN_TICKS = 40;
    static final float HERB_DAMAGE = 1.0f;
    static final int HERB_COOLDOWN_TICKS = 20;
    static final int EFFECT_TICKS = 60;
    static final int GARLIC_TICKS = 100;

    private static final Map<UUID, Long> ASH_BURNT = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> HERB_BURNT = new ConcurrentHashMap<>();
    private static volatile Predicate<Player> werewolfKind = p -> false;

    private Touch() {
    }

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, path));
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity().tickCount % SCAN_TICKS == 0) {
                scan(e.getEntity());
            }
        });
        NeoForge.EVENT_BUS.addListener((ItemEntityPickupEvent.Pre e) -> {
            if (refusesPickup(e.getPlayer(), e.getItemEntity().getItem())) {
                e.setCanPickup(TriState.FALSE);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            ASH_BURNT.remove(e.getEntity().getUUID());
            HERB_BURNT.remove(e.getEntity().getUUID());
        });
    }

    /** The werewolf kind (werewolves, hybrids, tribrids): set by {@code ArtifactsPart} only when Werewolves is loaded; until then there is none. */
    public static void setWerewolfKind(Predicate<Player> test) {
        werewolfKind = test;
    }

    public static boolean enabled() {
        return ArtifactsConfig.touchWeaknesses();
    }

    private static boolean applies(Player p) {
        return enabled() && !p.isCreative() && !p.isSpectator();
    }

    /**
     * Whether {@code p} may not take {@code stack} up off the ground (R551): loose ash for an ash-bound player. Anything that takes an item up for a player
     * asks it: the pickup event here, and a backpack's pickup and magnet upgrades through the compat mixins (R661).
     */
    public static boolean refusesPickup(Player p, ItemStack stack) {
        return applies(p) && stack.is(LOOSE_ASH) && Supernatural.isAshBound(p);
    }

    /** What the player carries in something that is not a slot of theirs: a backpack and what is in it (R660). One kind of carrier is added by each compat. */
    public interface Carrier {
        /** Every stack inside what {@code p} carries (not the carrying stacks themselves, which the scan already reads). */
        void forEach(Player p, Consumer<ItemStack> each);

        /** Takes out of what {@code p} carries every stack the test accepts and returns them. */
        List<ItemStack> take(Player p, Predicate<ItemStack> accept);
    }

    private static final List<Carrier> CARRIERS = new CopyOnWriteArrayList<>();

    public static void addCarrier(Carrier carrier) {
        CARRIERS.add(carrier);
    }

    /** An ash-bound player may not pour from the jar (R552). */
    public static boolean refusesPour(Player p) {
        return applies(p) && Supernatural.isAshBound(p);
    }

    /** One scan of one player, now (the tick listener runs it every {@link #SCAN_TICKS} ticks; tests call it for a fake player, which does not tick). */
    public static void scan(Player p) {
        // every kind below is ash bound, so a human or a witch leaves here
        if (p.level().isClientSide || !applies(p) || !Supernatural.isAshBound(p)) {
            return;
        }
        boolean[] any = new boolean[4];
        // what sits in a Curios or Accessories slot is carried (a jar, a pouch) and, being worn against the body, touches (loose ash, vervain, wolfsbane, garlic) (R623)
        List<ItemStack> slotted = ArtifactSlots.slotted(p);
        Consumer<ItemStack> carry = s -> {
            any[0] |= s.is(LOOSE_ASH);
            any[1] |= s.is(MountainAsh.JAR.get());
            any[2] |= s.is(SEALED_VERVAIN);
            any[3] |= s.is(WOLFSBANE_POUCH);
        };
        forEachStack(p, carry);
        slotted.forEach(carry);
        ItemStack main = p.getMainHandItem();
        ItemStack off = p.getOffhandItem();
        Carried carried = new Carried(any[0], any[1], main.is(MountainAsh.JAR.get()) || off.is(MountainAsh.JAR.get()),
                touching(main, off, slotted, LOOSE_VERVAIN), touching(main, off, slotted, LOOSE_WOLFSBANE), any[2], any[3], touching(main, off, slotted, GARLIC));
        Outcome o = TouchRules.decide(new Kind(true, Supernatural.isVampiric(p), werewolfKind.test(p)), carried);
        if (o.dropAsh()) {
            dropLooseAsh(p, slotted);
            burn(p, ASH_BURNT, ASH_COOLDOWN_TICKS, ASH_DAMAGE);
        }
        if (o.weakness()) {
            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, EFFECT_TICKS, 0, true, false, true));
        }
        if (o.slowness()) {
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, EFFECT_TICKS, 0, true, false, true));
        }
        if (o.burn()) {
            burn(p, HERB_BURNT, HERB_COOLDOWN_TICKS, HERB_DAMAGE);
        }
        if (o.garlic()) {
            EnchantedGarlic.hit(p, GARLIC_TICKS);
        }
    }

    private static boolean touching(ItemStack main, ItemStack off, List<ItemStack> slotted, TagKey<Item> tag) {
        return main.is(tag) || off.is(tag) || slotted.stream().anyMatch(s -> s.is(tag));
    }

    /** Hands, inventory, armour and the stack on the cursor. */
    private static void forEachStack(Player p, Consumer<ItemStack> each) {
        Inventory inv = p.getInventory();
        inv.items.forEach(each);
        inv.armor.forEach(each);
        inv.offhand.forEach(each);
        each.accept(p.containerMenu.getCarried());
        CARRIERS.forEach(c -> c.forEach(p, each));
    }

    private static void dropLooseAsh(Player p, List<ItemStack> slotted) {
        for (ItemStack worn : slotted) {
            if (worn.is(LOOSE_ASH)) {
                p.drop(worn.copy(), false);
                worn.setCount(0); // the live stack of the slot: emptying it empties the slot
            }
        }
        Inventory inv = p.getInventory();
        for (List<ItemStack> slots : List.of(inv.items, inv.armor, inv.offhand)) {
            for (int i = 0; i < slots.size(); i++) {
                if (slots.get(i).is(LOOSE_ASH)) {
                    p.drop(slots.get(i).copy(), false);
                    slots.set(i, ItemStack.EMPTY);
                }
            }
        }
        ItemStack onCursor = p.containerMenu.getCarried();
        if (onCursor.is(LOOSE_ASH)) {
            p.drop(onCursor.copy(), false);
            p.containerMenu.setCarried(ItemStack.EMPTY);
        }
        CARRIERS.forEach(c -> c.take(p, s -> s.is(LOOSE_ASH)).forEach(s -> p.drop(s, false)));
    }

    private static void burn(Player p, Map<UUID, Long> last, int cooldownTicks, float damage) {
        long now = p.level().getGameTime();
        Long before = last.get(p.getUUID());
        if (before != null && now - before < cooldownTicks) {
            return;
        }
        last.put(p.getUUID(), now);
        p.hurt(p.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolder(BURN).map(DamageSource::new).orElse(p.damageSources().magic()), damage);
    }
}

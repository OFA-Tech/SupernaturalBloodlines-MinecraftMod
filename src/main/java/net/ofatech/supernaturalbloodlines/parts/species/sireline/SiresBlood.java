package net.ofatech.supernaturalbloodlines.parts.species.sireline;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.Supernatural;
import net.ofatech.supernaturalbloodlines.core.blood.BloodKind;
import net.ofatech.supernaturalbloodlines.core.blood.BloodSource;
import net.ofatech.supernaturalbloodlines.core.bloodline.NpcOriginal;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;
import net.ofatech.supernaturalbloodlines.parts.species.item.SiresBloodItem;
import net.ofatech.supernaturalbloodlines.shared.tags.OurTags;

/**
 * R101b: hitting a player or a creature with a silver blade (the {@code supernaturalbloodlines:silver_blades} item tag) while a glass
 * bottle (the {@code empty_bottles} tag) is in the off hand takes a bottle of their blood: the bottle is spent and Sire's Blood, bound to the one hit, is handed over.
 * Only a hit that does damage counts, and only a melee one.
 */
public final class SiresBlood {
    public static final TagKey<Item> SILVER_BLADES =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "silver_blades"));

    private SiresBlood() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(SiresBlood::onDamage);
    }

    private static void onDamage(LivingDamageEvent.Post e) {
        if (e.getEntity().level().isClientSide || e.getNewDamage() <= 0 || !(e.getSource().getEntity() instanceof ServerPlayer taker)
                || e.getSource().getDirectEntity() != taker) {
            return;
        }
        take(taker, e.getEntity());
    }

    /** @return whether the player took blood: a silver blade in the main hand, a glass bottle in the off hand. */
    public static boolean take(ServerPlayer taker, LivingEntity hit) {
        ItemStack bottle = taker.getItemInHand(InteractionHand.OFF_HAND);
        if (hit == taker || !taker.getMainHandItem().is(SILVER_BLADES) || !bottle.is(OurTags.EMPTY_BOTTLES)) {
            return false;
        }
        if (!taker.getAbilities().instabuild) {
            bottle.shrink(1);
        }
        ItemStack blood = bloodOf(hit);
        if (!taker.getInventory().add(blood)) {
            taker.drop(blood, false);
        }
        return true;
    }

    /**
     * The bottle of {@code hit}'s blood (R475): sealed with the real kind of the source, and drinkable only when it is a vampire's. An NPC Original is named by
     * their stable id (the one a sire is named by), with their kind (Klaus an Original hybrid); a player is a vampire by {@link Supernatural#isVampiric}; any other
     * creature by Vampirism's faction.
     */
    static ItemStack bloodOf(LivingEntity hit) {
        String name = nameOf(hit);
        java.util.Optional<NpcOriginal> npc = hit.hasData(SpeciesRegistries.ORIGINAL_ROOT) ? NpcOriginal.byId(hit.getData(SpeciesRegistries.ORIGINAL_ROOT)) : java.util.Optional.empty();
        if (npc.isPresent()) {
            return SiresBloodItem.of(new BloodSource(npc.get().uuid(), name, true, BloodKind.ofNpc(npc.get())), true);
        }
        if (hit instanceof Player p) {
            boolean vampire = Supernatural.isVampiric(p);
            return SiresBloodItem.of(new BloodSource(p.getUUID(), name, false, vampire ? BloodKind.of(BloodlineAccess.get(p).species()) : BloodKind.COMMON_VAMPIRE), vampire);
        }
        return SiresBloodItem.of(new BloodSource(hit.getUUID(), name, false, BloodKind.COMMON_VAMPIRE),
                VampirismAPI.factionRegistry().getFaction(hit) == VReference.VAMPIRE_FACTION);
    }

    private static String nameOf(LivingEntity e) {
        return e instanceof Player p ? p.getGameProfile().getName() : e.getName().getString();
    }
}

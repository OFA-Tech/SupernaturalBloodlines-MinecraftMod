package net.ofatech.supernaturalbloodlines.parts.artifacts.werewolves;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactSlots;
import net.ofatech.supernaturalbloodlines.parts.artifacts.jewellery.JewelleryTags;
import net.ofatech.supernaturalbloodlines.parts.artifacts.jewellery.Metal;

/**
 * Silver jewellery hurts werewolves like silver armour and tools: a werewolf wearing or carrying silver jewellery gets
 * the Silver effect, and a werewolf hit barehanded by a player wearing silver jewellery gets it too. Runs only when
 * Werewolves is loaded (registered behind the mod check in ArtifactsPart).
 */
public final class SilverJewellery {
    private static final int TICK_INTERVAL = 10;
    private static volatile Holder<MobEffect> silver;

    private SilverJewellery() {
    }

    private static Holder<MobEffect> silver() {
        if (silver == null) {
            silver = BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse("werewolves:silver")).orElseThrow();
        }
        return silver;
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity().tickCount % TICK_INTERVAL == 0 && WolfsbaneStrains.isWerewolfType(e.getEntity())) {
                applyIfWearingSilver((Player) e.getEntity());
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post e) -> {
            if (e.getSource().getEntity() instanceof Player attacker
                    && e.getEntity() instanceof LivingEntity target
                    && WolfsbaneStrains.isWerewolfType(target)
                    && attacker.getMainHandItem().isEmpty()
                    && wearsSilver(attacker)) {
                target.addEffect(new MobEffectInstance(silver(), 400, 1));
            }
        });
    }

    /** Does this player wear or carry any silver jewellery (bound or not)? */
    public static boolean wearsSilver(Player p) {
        for (ItemStack s : ArtifactSlots.slotted(p)) {
            if (s.is(JewelleryTags.ALL) && ArtifactItems.metal(s) == Metal.SILVER) {
                return true;
            }
        }
        for (ItemStack s : p.getInventory().items) {
            if (!s.isEmpty() && s.is(JewelleryTags.ALL) && ArtifactItems.metal(s) == Metal.SILVER) {
                return true;
            }
        }
        return false;
    }

    private static void applyIfWearingSilver(Player p) {
        if (wearsSilver(p)) {
            p.addEffect(new MobEffectInstance(silver(), 400, 1));
        }
    }
}
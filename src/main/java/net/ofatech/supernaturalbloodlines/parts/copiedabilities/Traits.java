package net.ofatech.supernaturalbloodlines.parts.copiedabilities;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.copied.CopiedView;
import net.ofatech.supernaturalbloodlines.core.copied.TraitRules;
import net.ofatech.supernaturalbloodlines.shared.copied.CopiedSaved;

/**
 * The nine passive traits of a held form. Fire, drowning and falling are judged on the damage events; speed, step height, jump and swimming are transient
 * attribute modifiers that leave with the form (another source's modifier on the same attribute is never touched); the two drawbacks are checked once a
 * second. Everything reads {@link CopiedSaved#VIEW}, so a trait exists exactly while the form gives it.
 */
public final class Traits {
    static final int PERIOD = 20;

    private record Mod(String trait, Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation) {
        ResourceLocation id() {
            return ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "copied_" + trait);
        }
    }

    private static final List<Mod> MODS = List.of(
            new Mod("swimmer", Attributes.WATER_MOVEMENT_EFFICIENCY, 0.5, AttributeModifier.Operation.ADD_VALUE),
            new Mod("step_up", Attributes.STEP_HEIGHT, 0.4, AttributeModifier.Operation.ADD_VALUE),
            new Mod("leaper", Attributes.JUMP_STRENGTH, 0.15, AttributeModifier.Operation.ADD_VALUE),
            new Mod("swift", Attributes.MOVEMENT_SPEED, 0.12, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));

    private Traits() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent e) -> {
            if (!(e.getEntity() instanceof ServerPlayer p)) {
                return;
            }
            CopiedView view = p.getData(CopiedSaved.VIEW);
            if (view.hasTrait("fire_immune") && e.getSource().is(DamageTypeTags.IS_FIRE)) {
                e.setCanceled(true);
                p.clearFire();
            } else if (view.hasTrait("water_breathing") && e.getSource().is(DamageTypes.DROWN)) {
                e.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingFallEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.getData(CopiedSaved.VIEW).hasTrait("no_fall")) {
                e.setDamageMultiplier(0.0F);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.tickCount % PERIOD == 0) {
                tickSecond(p);
            }
        });
    }

    /** Makes the player's attribute traits those of this view: none when the form leaves. A modifier that is already right is left alone. */
    public static void sync(ServerPlayer p, CopiedView view) {
        for (Mod mod : MODS) {
            AttributeInstance instance = p.getAttribute(mod.attribute());
            if (instance == null) {
                continue;
            }
            AttributeModifier held = instance.getModifier(mod.id());
            if (!view.hasTrait(mod.trait())) {
                if (held != null) {
                    instance.removeModifier(mod.id());
                }
            } else if (held == null) {
                instance.addTransientModifier(new AttributeModifier(mod.id(), mod.amount(), mod.operation()));
            }
        }
    }

    /** The drawbacks and the air of a water breather; public so a test can run one second at once. */
    public static void tickSecond(ServerPlayer p) {
        CopiedView view = p.getData(CopiedSaved.VIEW);
        if (view.hasTrait("water_breathing")) {
            p.setAirSupply(p.getMaxAirSupply());
        }
        if (view.hasTrait("sunburn") && burnsInSun(p)) {
            p.setRemainingFireTicks(80);
        }
        if (view.hasTrait("water_sensitive") && p.isInWaterRainOrBubble()) {
            p.hurt(p.damageSources().generic(), 1.0F);
        }
    }

    /** Daylight on an open sky of a dimension that has a sun (R702), no water, no helmet: what burns an undead creature. */
    public static boolean burnsInSun(ServerPlayer p) {
        return TraitRules.burnsInSun(net.ofatech.supernaturalbloodlines.core.sun.SunWorld.up(p.level()), p.level().canSeeSky(p.blockPosition()), p.isInWaterRainOrBubble(), !p.getItemBySlot(EquipmentSlot.HEAD).isEmpty());
    }
}

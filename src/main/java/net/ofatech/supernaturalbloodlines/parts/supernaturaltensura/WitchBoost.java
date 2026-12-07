package net.ofatech.supernaturalbloodlines.parts.supernaturaltensura;

import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.parts.supernatural.SupernaturalConfig;
import net.ofatech.supernaturalbloodlines.parts.supernatural.witch.WitchMagicService;

/**
 * R784: a witch type's real Tensura magic gets stronger with the mastery tier of her best spell: cheaper (magic cost multiplier), faster to chant, faster magicule
 * regeneration and a boost to five elements, each a permanent modifier {@code supernaturalbloodlines:witch/<attribute>} (add_multiplied_total). Applied at login, when the
 * kind changes and every 100 ticks, taken away when the player is no longer a witch type, the switch is off, or the part is (core's {@code StalePartModifiers}
 * strips the {@code witch/} prefix of this part at login).
 */
public final class WitchBoost {
    public static final String PREFIX = "witch/";
    private static final int RECHECK_TICKS = 100;
    private static boolean installed;

    private WitchBoost() {
    }

    public static ResourceLocation modifierId(String attribute) {
        return ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, PREFIX + attribute);
    }

    /** The attributes boosted, by short name, with the change each gets at a tier. */
    static Map<String, Map.Entry<Holder<Attribute>, Double>> wanted(int tier) {
        Map<String, Map.Entry<Holder<Attribute>, Double>> out = new LinkedHashMap<>();
        out.put("magic_cost_multiplier", Map.entry(TensuraAttributes.MAGIC_COST_MULTIPLIER, net.ofatech.supernaturalbloodlines.core.witch.WitchBoost.costChange(tier)));
        out.put("chant_speed", Map.entry(TensuraAttributes.CHANT_SPEED, net.ofatech.supernaturalbloodlines.core.witch.WitchBoost.chantChange(tier)));
        out.put("magicule_regeneration_multiplier", Map.entry(TensuraAttributes.MAGICULE_REGENERATION_MULTIPLIER, net.ofatech.supernaturalbloodlines.core.witch.WitchBoost.regenChange(tier)));
        double e = net.ofatech.supernaturalbloodlines.core.witch.WitchBoost.elementChange(tier);
        out.put("flame_boost", Map.entry(TensuraAttributes.FLAME_BOOST, e));
        out.put("water_boost", Map.entry(TensuraAttributes.WATER_BOOST, e));
        out.put("wind_boost", Map.entry(TensuraAttributes.WIND_BOOST, e));
        out.put("earth_boost", Map.entry(TensuraAttributes.EARTH_BOOST, e));
        out.put("lightning_boost", Map.entry(TensuraAttributes.LIGHTNING_BOOST, e));
        return out;
    }

    public static void register() {
        if (installed) {
            return;
        }
        installed = true;
        BloodlineAccess.addListener((p, change) -> sync(p));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                sync(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.tickCount % RECHECK_TICKS == 0) {
                sync(p);
            }
        });
    }

    /** Puts the boost on or takes it off, as the player's kind, tier and the switches say. */
    public static void sync(ServerPlayer p) {
        boolean on = SupernaturalConfig.witchTensuraBoost() && WitchMagicService.enabled() && WitchMagicService.witchType(p);
        int tier = WitchMagicService.get(p).bestTier();
        for (Map.Entry<String, Map.Entry<Holder<Attribute>, Double>> w : wanted(tier).entrySet()) {
            AttributeInstance instance = p.getAttribute(w.getValue().getKey());
            if (instance == null) {
                continue;
            }
            ResourceLocation id = modifierId(w.getKey());
            AttributeModifier current = instance.getModifier(id);
            double amount = w.getValue().getValue();
            if (!on) {
                if (current != null) {
                    instance.removeModifier(id);
                }
            } else if (current == null || current.amount() != amount) {
                instance.addOrReplacePermanentModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }
    }
}

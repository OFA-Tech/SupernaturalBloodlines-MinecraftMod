package net.ofatech.supernaturalbloodlines.parts.raceforms;

import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.HumanBonus;

/**
 * In human form a race's positive attribute bonuses are ten percent lower (setting {@code human_form_penalty}). The bonuses are the race's own
 * attribute templates; the penalty is one transient modifier per attribute and operation that takes that share back, so true form is untouched and
 * nothing is saved (it is rebuilt on every refresh). Size is not a bonus: {@code Attributes.SCALE} and Tensura's width and height multipliers are left alone.
 */
public final class HumanFormBonus {
    private static final AttributeModifier.Operation[] OPERATIONS = AttributeModifier.Operation.values();
    private static final String[] SUFFIX = {"add", "mult_base", "mult_total"};

    private HumanFormBonus() {
    }

    public static ResourceLocation id(AttributeModifier.Operation op) {
        return ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "race_form_human_" + SUFFIX[op.ordinal()]);
    }

    /** Makes the player's modifiers match their form: the penalty while in human form, none otherwise. Idempotent. */
    public static void sync(ServerPlayer p) {
        Map<HumanBonus.Key, Double> wanted = FormService.view(p).form() == Form.HUMAN ? offsets(p) : Map.of();
        for (Holder.Reference<Attribute> holder : BuiltInRegistries.ATTRIBUTE.holders().toList()) {
            AttributeInstance instance = p.getAttributes().getInstance(holder);
            if (instance == null) {
                continue;
            }
            String attribute = holder.key().location().toString();
            for (AttributeModifier.Operation op : OPERATIONS) {
                ResourceLocation id = id(op);
                Double amount = wanted.get(new HumanBonus.Key(attribute, op.ordinal()));
                AttributeModifier held = instance.getModifier(id);
                if (amount == null) {
                    if (held != null) {
                        instance.removeModifier(id);
                    }
                } else if (held == null || held.amount() != amount) {
                    instance.removeModifier(id);
                    instance.addTransientModifier(new AttributeModifier(id, amount, op));
                }
            }
        }
    }

    private static Map<HumanBonus.Key, Double> offsets(ServerPlayer p) {
        List<HumanBonus.Template> templates = new ArrayList<>();
        RaceAPI.getRaceFrom(p).getRace().ifPresent(instance -> instance.getRace().getAttributeModifiers().forEach((holder, template) -> {
            if (!holder.is(Attributes.SCALE) && !holder.is(TensuraAttributes.WIDTH_MULTIPLIER) && !holder.is(TensuraAttributes.HEIGHT_MULTIPLIER)) {
                templates.add(new HumanBonus.Template(holder.unwrapKey().map(k -> k.location().toString()).orElse(""), template.operation().ordinal(), template.amount()));
            }
        }));
        return HumanBonus.offsets(templates, RaceFormsConfig.humanFormPenalty());
    }
}

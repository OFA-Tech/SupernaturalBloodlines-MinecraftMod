package net.ofatech.supernaturalbloodlines.parts.species.item;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.Supernatural;
import net.ofatech.supernaturalbloodlines.core.blood.BloodKind;
import net.ofatech.supernaturalbloodlines.core.blood.BloodSource;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;
import net.ofatech.supernaturalbloodlines.parts.species.original.OriginalRules;
import net.ofatech.supernaturalbloodlines.parts.species.skill.ActionClock;
import net.ofatech.supernaturalbloodlines.shared.hud.ExtraActions;
import net.ofatech.supernaturalbloodlines.shared.tags.OurTags;
import org.jetbrains.annotations.Nullable;

/**
 * Bottle my blood (R211): a vampire of any kind but an Original or an Original hybrid fills a glass bottle with their own blood, for some of their health
 * (never all of it) and a cooldown. The bottle is Vampire Blood sealed with their kind (R363, R369), so the hybrid's blood stays a secret to every client. The Rite of Original's
 * Blood stays the only way to bottle an Original, and an Original who asks gets the same line as someone with no bottle, so it never says what they are.
 */
public final class BottleBloodAction implements ExtraActions.Action {
    public static final BottleBloodAction INSTANCE = new BottleBloodAction();
    public static final String NOTHING = "supernaturalbloodlines.bottle.nothing";
    public static final String COOLDOWN = "supernaturalbloodlines.bottle.cooldown";
    public static final String NEED_GLASS = "supernaturalbloodlines.bottle.need_glass";
    public static final String TOO_WEAK = "supernaturalbloodlines.bottle.too_weak";
    public static final String DAILY = "supernaturalbloodlines.bottle.daily";
    public static final String DROPPED = "supernaturalbloodlines.bottle.dropped";
    private static final ResourceLocation ICON = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "textures/gui/hud/bottle_blood.png");

    private BottleBloodAction() {
    }

    @Override
    public ResourceLocation id() {
        return ExtraActions.BOTTLE_BLOOD;
    }

    @Override
    public Component name() {
        return Component.translatable("supernaturalbloodlines.hud.action.bottle_blood");
    }

    @Override
    public Component note() {
        double cost = SpeciesConfig.bottleBloodHealthCost();
        return Component.translatable("supernaturalbloodlines.hud.action.bottle_blood.note", cost == Math.rint(cost) ? Long.toString((long) cost) : Double.toString(cost),
                SpeciesConfig.bottleBloodCooldownSeconds(), SpeciesConfig.bottleBloodDailyLimit());
    }

    @Override
    public ResourceLocation icon() {
        return ICON;
    }

    @Override
    public boolean available(Player p) {
        return Supernatural.isVampiric(p) && !OriginalRules.isOriginal(BloodlineAccess.get(p).species());
    }

    @Nullable
    @Override
    public Component trigger(ServerPlayer p) {
        // an Original, or anyone who is not a vampire, hears the one vague line: it never says what they are
        if (!Supernatural.isVampiric(p) || OriginalRules.isOriginal(BloodlineAccess.get(p).species())) {
            return Component.translatable(NOTHING);
        }
        if (!hasGlassBottle(p)) {
            return Component.translatable(NEED_GLASS);
        }
        if (!ActionClock.ready(p, id())) {
            return Component.translatable(COOLDOWN);
        }
        if (ActionClock.usesToday(p, id()) >= SpeciesConfig.bottleBloodDailyLimit()) {
            return Component.translatable(DAILY);
        }
        float cost = (float) SpeciesConfig.bottleBloodHealthCost();
        if (p.getHealth() <= cost) {
            return Component.translatable(TOO_WEAK);
        }
        if (!p.isCreative()) {
            useUpGlassBottle(p);
        }
        p.setHealth(p.getHealth() - cost);
        ItemStack blood = new ItemStack(SpeciesRegistries.VAMPIRE_BLOOD.get());
        BloodStamp.write(blood, new BloodSource(p.getUUID(), p.getGameProfile().getName(), false, BloodKind.of(BloodlineAccess.get(p).species())));
        if (!p.getInventory().add(blood)) {
            p.drop(blood, false);
            p.displayClientMessage(Component.translatable(DROPPED), true);
        }
        ActionClock.countUse(p, id());
        ActionClock.start(p, id(), cooldownTicks(p));
        return null;
    }

    private static boolean hasGlassBottle(ServerPlayer p) {
        return p.isCreative() || p.getInventory().contains(s -> s.is(OurTags.EMPTY_BOTTLES));
    }

    private static void useUpGlassBottle(ServerPlayer p) {
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(OurTags.EMPTY_BOTTLES)) {
                s.shrink(1);
                return;
            }
        }
    }

    @Override
    public int cooldownTicks(ServerPlayer p) {
        return SpeciesConfig.bottleBloodCooldownSeconds() * 20;
    }

    @Override
    public int cooldownLeft(ServerPlayer p) {
        return ActionClock.left(p, id());
    }
}

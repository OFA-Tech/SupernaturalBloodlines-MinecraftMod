package net.ofatech.supernaturalbloodlines.parts.supernatural.witch;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments;
import net.ofatech.supernaturalbloodlines.core.witch.SpellCatalogue;
import net.ofatech.supernaturalbloodlines.core.witch.SpellCatalogue.Spell;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.witch.WitchCost;
import net.ofatech.supernaturalbloodlines.core.witch.WitchLine;
import net.ofatech.supernaturalbloodlines.core.witch.WitchLink;
import net.ofatech.supernaturalbloodlines.core.witch.WitchMagic;
import net.ofatech.supernaturalbloodlines.core.witch.WitchMana;
import net.ofatech.supernaturalbloodlines.core.witch.WitchTier;
import net.ofatech.supernaturalbloodlines.parts.supernatural.SupernaturalConfig;
import net.ofatech.supernaturalbloodlines.shared.hud.ExtraActions;
import net.ofatech.supernaturalbloodlines.shared.spell.WitchPurse;
import net.ofatech.supernaturalbloodlines.shared.supernatural.LadderQuery;
import org.jetbrains.annotations.Nullable;

/**
 * R780-R783: one cast, in one order, and a refusal costs nothing and starts nothing. The switch, the type and the learned node; the recovery; the pool that pays
 * (one only: {@link WitchCost#source}) and whether it holds enough; the spell itself ({@link SpellEffects}); and only then the price, the recovery, the
 * mastery and the words.
 */
public final class WitchCasting {
    public static final String REFUSED = "supernaturalbloodlines.witch.refused.";

    private WitchCasting() {
    }

    public static ResourceLocation id(Spell spell) {
        return ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, spell.actionPath());
    }

    /** The player may cast it: the switch is on, they are a witch type and have learned the node. Both sides. */
    public static boolean available(net.minecraft.world.entity.player.Player p, Spell spell) {
        if (!WitchMagicService.enabled() || !WitchMagicService.witchType(p)) {
            return false;
        }
        return spell.trait().isEmpty() ? LadderQuery.owns(p, spell.skill()) : hasTrait(p, spell);
    }

    /** R876: the Ancient magic trait gives the ancient spell without a node (a witch kind only). */
    private static boolean hasTrait(net.minecraft.world.entity.player.Player p, Spell spell) {
        BloodlineState s = BloodlineAccess.get(p);
        return SpellCatalogue.TRAIT_ANCIENT.equals(spell.trait()) && WitchLine.ancient(s.magic(), s.species().witchType());
    }

    public static int tier(net.minecraft.world.entity.player.Player p, Spell spell) {
        return WitchMagicService.get(p).tier(spell.key());
    }

    private static Component refuse(String reason) {
        return Component.translatable(REFUSED + reason);
    }

    /** @return the refusal to show, null when the spell was cast */
    @Nullable
    public static Component cast(ServerPlayer p, Spell spell, @Nullable LivingEntity target) {
        if (!WitchMagicService.enabled()) {
            return refuse("off");
        }
        if (!available(p, spell)) {
            return refuse("not_learned");
        }
        if (!WitchCooldowns.ready(p, spell.key())) {
            return refuse("cooldown");
        }
        int tier = tier(p, spell);
        WitchPurse.Magicule purse = WitchPurse.get();
        WitchCost.Source source = WitchCost.source(WitchMagicService.siphonKind(p), purse != null, purse != null && purse.haveStorage(p));
        BloodlineState state = BloodlineAccess.get(p);
        boolean kind = state.species().witchType();
        double cost = WitchCost.amount(source, spell.baseCost() * WitchLine.spellCost(state.magic(), kind, spell.key()), tier, SupernaturalConfig.witchSiphonPerMana(), SupernaturalConfig.witchMagiculePerMana(),
                purse != null ? purse.costMultiplier(p) : 1.0);
        String short_ = switch (source) {
            case MANA -> WitchLink.has(WitchMagicService.get(p).mana(), partnerMana(p), cost) ? null : "no_mana";
            case SIPHON -> BloodlineAccess.get(p).siphonedPower() >= Math.ceil(cost) ? null : "no_siphon";
            case MAGICULE -> purse.have(p) >= cost ? null : "no_magicule";
        };
        if (short_ != null) {
            return refuse(short_);
        }
        double boost = purse != null && purse.haveStorage(p) ? purse.boost(p, spell.element()) : 1.0;
        SpellEffects.Result result = SpellEffects.run(new SpellEffects.Cast(p, spell, tier, WitchTier.power(tier) * boost * WitchLine.spellPower(state.magic(), kind, spell.key()) * WitchLinks.powerFactor(p), WitchTier.area(tier), target));
        if (result != SpellEffects.Result.OK) {
            return refuse(switch (result) {
                case NO_TARGET -> "no_target";
                case RESISTED -> "resists";
                default -> "refused";
            });
        }
        pay(p, source, cost, purse);
        int ticks = WitchTier.cooldownTicks(spell.cooldownSeconds(), tier);
        WitchCooldowns.start(p, spell.key(), ticks);
        ExtraActions.cooldownStarted(p, id(spell), ticks);
        WitchMagic before = WitchMagicService.get(p);
        WitchMagic after = before.cast(spell.key());
        WitchMagicService.set(p, after);
        Incantations.say(p, spell, tier);
        int now = after.tier(spell.key());
        if (now > tier) {
            p.displayClientMessage(Component.translatable("supernaturalbloodlines.witch.tier_up", Component.translatable("supernaturalbloodlines.witch.spell." + spell.key()),
                    Component.translatable("supernaturalbloodlines.witch.tier." + now)), false);
        }
        net.ofatech.supernaturalbloodlines.shared.appearance.FlareService.used(p); // a spell cast from any key, a book or the wheel lights the eyes
        return null;
    }

    /** The mana of the witch {@code p} is linked with (R878), 0 when there is no link. */
    private static double partnerMana(ServerPlayer p) {
        ServerPlayer partner = WitchLinks.partner(p);
        return partner == null ? 0.0 : WitchMagicService.get(partner).mana();
    }

    private static void pay(ServerPlayer p, WitchCost.Source source, double cost, @Nullable WitchPurse.Magicule purse) {
        switch (source) {
            case MANA -> {
                WitchMagic m = WitchMagicService.get(p);
                ServerPlayer partner = WitchLinks.partner(p);
                WitchLink.Pools after = WitchLink.take(m.mana(), partnerMana(p), cost);
                if (partner == null || after == null) {
                    WitchMagicService.set(p, m.withMana(WitchMana.take(m.mana(), cost)));
                } else {
                    WitchMagicService.set(p, m.withMana(after.caster()));
                    WitchMagicService.set(partner, WitchMagicService.get(partner).withMana(after.partner()));
                }
            }
            case SIPHON -> {
                var s = BloodlineAccess.get(p);
                BloodlineAccess.set(p, s.toBuilder().siphonedPower(Math.max(0, s.siphonedPower() - (int) Math.ceil(cost))).build());
            }
            case MAGICULE -> purse.take(p, cost);
        }
    }

    /** Test seam: the attachment type, for a test that reads the raw state. */
    static net.neoforged.neoforge.attachment.AttachmentType<WitchMagic> attachment() {
        return ModAttachments.WITCH_MAGIC.get();
    }

    /** Names the catalogue (a test lists the actions through it). */
    public static java.util.List<Spell> spells() {
        return SpellCatalogue.ALL;
    }
}

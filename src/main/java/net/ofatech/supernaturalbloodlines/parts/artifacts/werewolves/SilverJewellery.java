package net.ofatech.supernaturalbloodlines.parts.artifacts.werewolves;

import de.teamlapen.werewolves.config.WerewolvesConfig;
import de.teamlapen.werewolves.effects.SilverEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactSlots;
import net.ofatech.supernaturalbloodlines.parts.artifacts.jewellery.JewelleryTags;
import net.ofatech.supernaturalbloodlines.parts.artifacts.jewellery.Metal;

/**
 * Silver jewellery burns werewolves the way Werewolves' own silver armour and tools do (spec 3.5), through Werewolves' {@link SilverEffect} and its balance config:
 * a werewolf who wears or carries it has the Silver effect (20 ticks, amplifier 1, renewed every 10 ticks, as holding silver); a werewolf that hits a wearer in melee
 * gets it for {@code silverArmorAttackEffectDuration}; a wearer's barehanded hit on a werewolf gives it for {@code silverItemEffectDuration}. Binding is not needed:
 * silver burns whoever wears it, except its own bound wearer when its stone serves their kind ({@link #shields}). "Werewolf" is every werewolf-like kind ({@link WolfsbaneStrains#isWerewolfType}: werewolves, hybrids, tribrids). Registered only when
 * Werewolves is loaded (ArtifactsPart).
 */
public final class SilverJewellery {
    static final int TICK_INTERVAL = 10;
    static final int WORN_TICKS = 20;
    static final int AMPLIFIER = 1;

    private SilverJewellery() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            Player p = e.getEntity();
            if (!p.level().isClientSide && p.tickCount % TICK_INTERVAL == 0 && WolfsbaneStrains.isWerewolfType(p) && burnsWearer(p)) {
                p.addEffect(SilverEffect.createSilverEffect(p, WORN_TICKS, AMPLIFIER, true));
            }
        });
        // a barehanded punch, as Werewolves' own silver tool rule (also on AttackEntityEvent)
        NeoForge.EVENT_BUS.addListener((AttackEntityEvent e) -> {
            Player attacker = e.getEntity();
            if (!attacker.level().isClientSide && e.getTarget() instanceof LivingEntity target && WolfsbaneStrains.isWerewolfType(target)
                    && attacker.getMainHandItem().isEmpty() && wearsSilver(attacker)) {
                target.addEffect(SilverEffect.createSilverEffect(target, WerewolvesConfig.BALANCE.UTIL.silverItemEffectDuration.get(), AMPLIFIER));
            }
        });
        // a werewolf's melee hit on a wearer, as Werewolves' silver armour rule (its duration times the silver pieces worn, amplifier 0); on the incoming hit so a werewolf
        // mob counts too, not only a player
        NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent e) -> {
            if (!e.getEntity().level().isClientSide && e.getEntity() instanceof Player wearer && e.getSource().getEntity() instanceof LivingEntity attacker
                    && e.getSource().getDirectEntity() == attacker && WolfsbaneStrains.isWerewolfType(attacker)) {
                int pieces = silverPieces(wearer);
                if (pieces > 0) {
                    attacker.addEffect(SilverEffect.createSilverEffect(attacker, WerewolvesConfig.BALANCE.UTIL.silverArmorAttackEffectDuration.get() * pieces, 0));
                }
            }
        });
    }

    /** Does this player wear or carry any silver jewellery (bound or not): a Curios or Accessories slot, the inventory, the armour or the offhand. */
    public static boolean wearsSilver(Player p) {
        return silverPieces(p) > 0;
    }

    /** Does a silver piece this werewolf-like player wears or carries burn them: any silver piece but their own whose stone serves their kind ({@link #shields}). */
    public static boolean burnsWearer(Player p) {
        return pieces(p).stream().anyMatch(s -> silver(s) && !shields(p, s));
    }

    /**
     * Owner ruling 2026-12-13 (the controller's pick, to be confirmed): a piece never burns the player it is bound to when its stone serves that player's kind. A Moon
     * piece serves every werewolf-like (werewolves, hybrids, tribrids, the Original hybrid); a Sun piece serves the hybrid types, the werewolf-likes that walk in daylight
     * by it. Anyone else's piece, an unbound one, and every other stone still burn.
     */
    static boolean shields(Player wearer, ItemStack s) {
        if (!wearer.getUUID().equals(s.get(ArtifactItems.BOUND_TO.get()))) {
            return false;
        }
        if (s.is(JewelleryTags.MOONLIGHT)) {
            return WolfsbaneStrains.isWerewolfType(wearer);
        }
        return s.is(JewelleryTags.SUNLIGHT) && net.ofatech.supernaturalbloodlines.core.BloodlineAccess.get(wearer).species().hybridType();
    }

    /** How many silver pieces the player wears or carries, as Werewolves counts silver armour pieces. */
    static int silverPieces(Player p) {
        return (int) pieces(p).stream().filter(SilverJewellery::silver).count();
    }

    private static java.util.List<ItemStack> pieces(Player p) {
        java.util.List<ItemStack> out = new java.util.ArrayList<>(ArtifactSlots.slotted(p));
        var inv = p.getInventory();
        for (var list : java.util.List.of(inv.items, inv.armor, inv.offhand)) {
            out.addAll(list);
        }
        return out;
    }

    /** Silver jewellery; the Gilbert signet (netherite or black) is never silver for this rule. */
    private static boolean silver(ItemStack s) {
        return !s.isEmpty() && s.is(JewelleryTags.ALL) && !s.is(JewelleryTags.RESURRECTION) && ArtifactItems.metal(s) == Metal.SILVER;
    }
}

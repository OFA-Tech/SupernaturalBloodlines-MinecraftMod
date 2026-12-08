package net.ofatech.supernaturalbloodlines.parts.supernatural.witch;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.witch.WitchLine;
import net.ofatech.supernaturalbloodlines.shared.moon.Celestial;
import net.ofatech.supernaturalbloodlines.core.network.WitchManaPayload;
import net.ofatech.supernaturalbloodlines.core.witch.WitchMagic;
import net.ofatech.supernaturalbloodlines.core.witch.WitchMana;
import net.ofatech.supernaturalbloodlines.parts.supernatural.SupernaturalConfig;

/** R781: a witch's mana pool: who has one, how big it is, how it refills and how its owner is told. */
public final class WitchMagicService {
    private static final int REGEN_EVERY_TICKS = 20;
    private static final ResourceLocation ALTAR = ResourceLocation.parse("enchanted:altar");
    private static final int ALTAR_RANGE = 8;
    private static boolean installed;

    private WitchMagicService() {
    }

    public static void register() {
        if (installed) {
            return;
        }
        installed = true;
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.tickCount % REGEN_EVERY_TICKS == 0) {
                tick(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> syncIfServer(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> syncIfServer(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> syncIfServer(e.getEntity()));
    }

    /** R780: the spells need Enchanted (it brings the witch species) and their switch on. */
    public static boolean enabled() {
        return ModList.get().isLoaded("enchanted") && SupernaturalConfig.witchSpells();
    }

    /** Witch, siphoner, heretic or tribrid. */
    public static boolean witchType(Player p) {
        return BloodlineAccess.get(p).species().witchType();
    }

    /** A siphoner or a heretic: they fuel spells by siphoning. */
    public static boolean siphonKind(Player p) {
        Species s = BloodlineAccess.get(p).species();
        return s == Species.SIPHONER || s == Species.HERETIC;
    }

    public static WitchMagic get(Player p) {
        return p.getData(ModAttachments.WITCH_MAGIC);
    }

    /** The pool: the base and the best tier's bonus, times the witch family's and traits' factors (a witch kind only). */
    public static double max(Player p) {
        BloodlineState s = BloodlineAccess.get(p);
        return WitchLine.manaMax(SupernaturalConfig.witchManaMax(), get(p).bestTier(), s.magic(), s.species().witchType());
    }

    /** R875: Claire's refill is best beside an Enchanted altar. Only looked for when the player is a Claire. */
    private static boolean nearAltar(Player p) {
        Block altar = BuiltInRegistries.BLOCK.getOptional(ALTAR).orElse(null);
        if (altar == null) {
            return false;
        }
        for (BlockPos at : BlockPos.betweenClosed(p.blockPosition().offset(-ALTAR_RANGE, -ALTAR_RANGE, -ALTAR_RANGE), p.blockPosition().offset(ALTAR_RANGE, ALTAR_RANGE, ALTAR_RANGE))) {
            if (p.level().getBlockState(at).is(altar)) {
                return true;
            }
        }
        return false;
    }

    /** Saves the new state and tells the owner when the whole number of mana, or a cast count, changed. */
    public static void set(ServerPlayer p, WitchMagic next) {
        WitchMagic old = get(p);
        p.setData(ModAttachments.WITCH_MAGIC, next);
        if ((int) old.mana() != (int) next.mana() || !old.casts().equals(next.casts()) || old.started() != next.started()) {
            sync(p);
        }
    }

    public static void sync(ServerPlayer p) {
        if (!(p instanceof FakePlayer) && p.connection != null && p.connection.hasChannel(WitchManaPayload.TYPE)) {
            PacketDistributor.sendToPlayer(p, new WitchManaPayload(get(p), max(p)));
        }
    }

    private static void syncIfServer(Player p) {
        if (p instanceof ServerPlayer sp && enabled() && witchType(sp)) {
            sync(sp);
        }
    }

    /** One second: a new witch's pool is filled once, then it refills up to its size. Only for a witch type with the spells on. */
    public static void tick(ServerPlayer p) {
        if (!enabled() || !witchType(p)) {
            return;
        }
        WitchMagic m = get(p);
        double max = max(p);
        if (!m.started()) {
            set(p, m.begun(max));
            return;
        }
        BloodlineState s = BloodlineAccess.get(p);
        boolean claire = Genes.FAMILY_CLAIRE.equals(s.magic().family());
        double perSecond = WitchLine.regenPerSecond(SupernaturalConfig.witchManaRegen(), s.magic(), s.species().witchType(), claire && nearAltar(p), Celestial.manaFactor(p.level()));
        double next = WitchMana.regen(m.mana(), max, perSecond, 1);
        if (next != m.mana()) {
            set(p, m.withMana(next));
        }
    }
}

package net.ofatech.supernaturalbloodlines.parts.copiedabilities;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.copied.AbilityDef;
import net.ofatech.supernaturalbloodlines.core.copied.AbilityRules;
import net.ofatech.supernaturalbloodlines.core.copied.Catalogue;
import net.ofatech.supernaturalbloodlines.core.copied.CopiedState;
import net.ofatech.supernaturalbloodlines.shared.copied.CopiedSaved;
import net.ofatech.supernaturalbloodlines.shared.hud.ExtraActions;
import org.jetbrains.annotations.Nullable;

/**
 * The ten abilities as {@link ExtraActions.Action}s, so they sit on the Supernatural slots and the wheel like every other action of ours. An ability is
 * <em>available</em> exactly while the player's synced {@code copied_view} lists its kind (both sides read the same fact). One rule path, {@link #use},
 * answers every press: the form's entry, the cooldown, a short gap between any two abilities, the magicules, then the kind itself; a refusal costs nothing
 * and starts nothing.
 */
public final class CopiedActions {
    /** Ticks between any two abilities of one player, whatever their kinds. */
    static final long GAP_TICKS = 5;
    public static final String REFUSED = "supernaturalbloodlines.copied.refused.";
    private static final Map<UUID, Long> LAST_USE = new ConcurrentHashMap<>();
    private static boolean installed;

    private CopiedActions() {
    }

    public static ResourceLocation idOf(String kind) {
        return ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "copied_" + kind);
    }

    /** Whether the actions are installed: exactly while the part is on. */
    public static boolean installed() {
        return installed;
    }

    public static void install() {
        installed = true;
        for (String kind : Catalogue.KINDS) {
            ExtraActions.install(new Kind(kind));
        }
        ExtraActions.addStopper(Toggles::stopAll);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            LAST_USE.remove(e.getEntity().getUUID());
            Toggles.stopAll(e.getEntity().getUUID());
        });
    }

    /** @return the refusal's lang key, empty when the ability ran. {@code given} is the creature the HUD named (an aimed kind falls back on the one in sight). */
    public static Optional<String> use(ServerPlayer p, String kind, @Nullable LivingEntity given) {
        AbilityDef def = CopiedService.defOf(p, kind).orElse(null);
        long now = p.level().getGameTime();
        // pressing a running toggle again ends it: free, and never refused for a cooldown or a short purse
        if (def != null && Catalogue.isToggle(kind) && Toggles.on(p, kind)) {
            Toggles.stop(p, kind);
            return Optional.empty();
        }
        CopiedState state = p.getData(CopiedSaved.STATE);
        double cost = def == null ? 0.0 : AbilityRules.cost(def.cost(), CopiedConfig.costFactor());
        Long last = LAST_USE.get(p.getUUID());
        AbilityRules.Use rule = AbilityRules.canUse(new AbilityRules.Facts(CopiedConfig.abilities(), def != null, state.ready(kind, now), last == null || now - last >= GAP_TICKS, Cost.have(p), cost));
        if (rule != AbilityRules.Use.OK) {
            return Optional.of(REFUSED + rule.name().toLowerCase(java.util.Locale.ROOT));
        }
        if (!Kinds.run(p, def, given)) {
            return Optional.of(REFUSED + (Catalogue.isAimed(kind) || kind.equals("coercion") ? "no_target" : "failed"));
        }
        Cost.take(p, cost);
        int cooldown = AbilityRules.cooldown(def.cooldown(), CopiedConfig.cooldownFactor());
        p.setData(CopiedSaved.STATE, state.withReady(kind, now + cooldown));
        LAST_USE.put(p.getUUID(), now);
        ExtraActions.cooldownStarted(p, idOf(kind), cooldown);
        return Optional.empty();
    }

    /** Test seam: forgets the short gap between abilities, so a test can use two in one tick. */
    public static void forgetGap(ServerPlayer p) {
        LAST_USE.remove(p.getUUID());
    }

    /** Whether this toggle is running for the player. */
    public static boolean toggled(ServerPlayer p, String kind) {
        return Toggles.on(p, kind);
    }

    /** Test seam: one second of the running toggles, at once. */
    public static void tickToggles(ServerPlayer p) {
        Toggles.tickSecond(p);
    }

    private record Kind(String kind) implements ExtraActions.Action {
        @Override
        public ResourceLocation id() {
            return idOf(kind);
        }

        @Override
        public Component name() {
            return Component.translatable("supernaturalbloodlines.copied." + kind);
        }

        @Override
        public Component note() {
            return Component.translatable("supernaturalbloodlines.copied." + kind + ".note");
        }

        @Override
        public ResourceLocation icon() {
            return ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "textures/gui/hud/copied_" + kind + ".png");
        }

        @Override
        public boolean available(Player p) {
            return p.getData(CopiedSaved.VIEW).has(kind);
        }

        @Override
        @Nullable
        public Component trigger(ServerPlayer p) {
            return trigger(p, null);
        }

        @Override
        @Nullable
        public Component trigger(ServerPlayer p, @Nullable LivingEntity target) {
            return use(p, kind, target).map(Component::translatable).orElse(null);
        }

        @Override
        public boolean aimed() {
            return Catalogue.isAimed(kind);
        }

        @Override
        public double targetReach() {
            return Kinds.reach(kind);
        }

        @Override
        public int cooldownTicks(ServerPlayer p) {
            return CopiedService.defOf(p, kind).map(d -> AbilityRules.cooldown(d.cooldown(), CopiedConfig.cooldownFactor())).orElse(0);
        }

        @Override
        public int cooldownLeft(ServerPlayer p) {
            long left = p.getData(CopiedSaved.STATE).readyAt().getOrDefault(kind, 0L) - p.level().getGameTime();
            return (int) Math.max(0L, Math.min(left, Integer.MAX_VALUE));
        }
    }
}

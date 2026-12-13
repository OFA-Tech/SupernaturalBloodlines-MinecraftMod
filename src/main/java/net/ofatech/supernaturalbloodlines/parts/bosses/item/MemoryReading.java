package net.ofatech.supernaturalbloodlines.parts.bosses.item;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.boss.LinkRules;
import net.ofatech.supernaturalbloodlines.core.boss.MemoryClawsRules;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactSlots;
import net.ofatech.supernaturalbloodlines.parts.bosses.BossItems;
import net.ofatech.supernaturalbloodlines.parts.species.profile.SpeciesProfiles;
import net.ofatech.supernaturalbloodlines.parts.species.skill.ActionClock;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.VampirismSupernatural;
import net.ofatech.supernaturalbloodlines.shared.appearance.WolfLook;
import net.ofatech.supernaturalbloodlines.shared.hud.ExtraActions;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import org.jetbrains.annotations.Nullable;

/**
 * Memory Reading (owner 2026-12-13): the hidden skill the Memory Claws give while worn (a ring or hand slot). Only a werewolf-like (a werewolf, a hybrid or a tribrid,
 * the Original ones too) has it, and only in Werewolves' human form; it is on the skill wheel then and nowhere else. Aimed at another player who agrees on purpose
 * ({@link MemoryClawsRules}) it gives the user a snapshot of their sire and genes. A use waits {@link MemoryClawsRules#COOLDOWN_TICKS}; nothing is spent.
 */
public final class MemoryReading implements ExtraActions.Action {
    public static final MemoryReading INSTANCE = new MemoryReading();
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "memory_reading");
    public static final String LEARNED = "item.supernaturalbloodlines.memory_claws.learned";
    public static final String USED_ON = "item.supernaturalbloodlines.memory_claws.used_on";
    private static final ResourceLocation ICON = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "textures/gui/hud/memory_reading.png");

    private MemoryReading() {
    }

    public static void register() {
        ExtraActions.install(INSTANCE);
    }

    /** A werewolf, a hybrid or a tribrid (the Original ones included): who the claws work for. Both sides. */
    public static boolean werewolfLike(Player p) {
        return VampirismSupernatural.isWerewolf(p) || BloodlineAccess.get(p).species().hybridType();
    }

    /** Whether the player wears the claws in a ring or hand slot (or, with neither mod, carries them). */
    public static boolean wears(Player p) {
        return ArtifactSlots.isWorn(p, BossItems.MEMORY_CLAWS.get());
    }

    /** In Werewolves' human form now: the only form the skill shows and works in, and the claws are drawn in. */
    public static boolean humanForm(Player p) {
        return WolfLook.current(p).filter("HUMAN"::equals).isPresent();
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public Component name() {
        return Component.translatable("supernaturalbloodlines.hud.action.memory_reading");
    }

    @Override
    public Component note() {
        return Component.translatable("supernaturalbloodlines.hud.action.memory_reading.note", MemoryClawsRules.COOLDOWN_TICKS / 20);
    }

    @Override
    public ResourceLocation icon() {
        return ICON;
    }

    @Override
    public boolean available(Player p) {
        return werewolfLike(p) && humanForm(p) && wears(p);
    }

    @Override
    public boolean placedByDefault() {
        return false;
    }

    @Override
    public boolean aimed() {
        return true;
    }

    @Nullable
    @Override
    public Component trigger(ServerPlayer p) {
        return trigger(p, null);
    }

    @Nullable
    @Override
    public Component trigger(ServerPlayer p, @Nullable LivingEntity target) {
        if (!available(p)) {
            return Component.translatable(MemoryClawsRules.USAGE);
        }
        read(p, target);
        return null;
    }

    /**
     * The read itself, the rules as they were for the item: the wait first and with the same words for every target, then {@link MemoryClawsRules#verdict}. Tells the
     * people involved; true when the snapshot was taken. Asks nothing of the claws or the form (the action does).
     */
    public static boolean read(ServerPlayer user, @Nullable LivingEntity target) {
        if (!(user.level() instanceof ServerLevel level)) {
            return false;
        }
        if (target == null) {
            user.displayClientMessage(Component.translatable(MemoryClawsRules.USAGE), true);
            return false;
        }
        if (!ActionClock.ready(user, ID)) {
            user.displayClientMessage(Component.translatable(MemoryClawsRules.WAIT, Math.max(1, (ActionClock.left(user, ID) + 19) / 20)), true);
            return false;
        }
        MemoryClawsRules.Target kind = target instanceof ServerPlayer ? MemoryClawsRules.Target.PLAYER : MemoryClawsRules.Target.OTHER;
        boolean pvp = level.getServer().isPvpAllowed();
        boolean consent = false;
        boolean facing = false;
        boolean mayHarm = false;
        if (target instanceof ServerPlayer t) {
            consent = LinkRules.consents(false, t.isShiftKeyDown(), t.getMainHandItem().is(Items.LEAD), pvp);
            facing = looksAt(t, user);
            mayHarm = user.canHarmPlayer(t);
        }
        MemoryClawsRules.Verdict verdict = MemoryClawsRules.verdict(kind, target == user, pvp, consent, facing, mayHarm);
        String refusal = MemoryClawsRules.message(verdict);
        if (refusal != null) {
            user.displayClientMessage(Component.translatable(refusal), true);
            return false;
        }
        ServerPlayer subject = (ServerPlayer) target;
        SpeciesProfiles.snapshot(user, subject);
        user.displayClientMessage(Component.translatable(LEARNED, subject.getDisplayName()), true);
        Component told = Component.translatable(USED_ON, user.getDisplayName());
        subject.displayClientMessage(told, true);
        subject.sendSystemMessage(told);
        ActionClock.start(user, ID, MemoryClawsRules.COOLDOWN_TICKS);
        return true;
    }

    /** Whether {@code looker} is looking at {@code user}: the look and the way to their eyes agree, and there is a clear line. Standing on the same spot is looking. */
    private static boolean looksAt(ServerPlayer looker, ServerPlayer user) {
        Vec3 to = user.getEyePosition().subtract(looker.getEyePosition());
        double length = to.length();
        double dot = length < 1.0E-3 ? 1.0 : looker.getLookAngle().dot(to.scale(1.0 / length));
        return MemoryClawsRules.facing(dot, looker.hasLineOfSight(user));
    }

    /** Ends the wait at once (tests). */
    public static void clearCooldown(ServerPlayer p) {
        ActionClock.startSilent(p, ID, 0);
    }

    @Override
    public int cooldownTicks(ServerPlayer p) {
        return MemoryClawsRules.COOLDOWN_TICKS;
    }

    @Override
    public int cooldownLeft(ServerPlayer p) {
        return ActionClock.left(p, ID);
    }
}

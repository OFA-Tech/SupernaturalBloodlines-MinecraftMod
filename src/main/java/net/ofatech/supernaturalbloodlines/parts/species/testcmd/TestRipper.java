package net.ofatech.supernaturalbloodlines.parts.species.testcmd;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.RipperRules;
import net.ofatech.supernaturalbloodlines.core.bloodline.RipperState;
import net.ofatech.supernaturalbloodlines.parts.species.ripper.RipperFeed;
import net.ofatech.supernaturalbloodlines.parts.species.ripper.RipperLifecycle;

/**
 * {@code /sb test ripper wake|sleep|remorse|show} and {@code ripper animalclock reset}. Wake and sleep use the gene's own rules (a human feed wakes it, leaving the
 * carriers puts it to sleep), so what they leave is a state the gene can really be in. A wake on someone who cannot carry the gene says so: the next check puts it
 * back to sleep.
 */
final class TestRipper {
    private TestRipper() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal("ripper")
                .then(TestCommand.targeted(Commands.literal("wake"), TestRipper::wake))
                .then(TestCommand.targeted(Commands.literal("sleep"), TestRipper::sleep))
                .then(TestCommand.targeted(Commands.literal("remorse"), TestRipper::remorse))
                .then(TestCommand.targeted(Commands.literal("show"), TestRipper::show))
                .then(Commands.literal("animalclock").then(TestCommand.targeted(Commands.literal("reset"), TestRipper::resetClock)));
    }

    private static void store(ServerPlayer p, RipperState r) {
        BloodlineState s = BloodlineAccess.get(p);
        BloodlineAccess.set(p, s.toBuilder().ripper(r).build());
    }

    private static int wake(CommandContext<CommandSourceStack> c, ServerPlayer p) {
        RipperState r = BloodlineAccess.get(p).ripper().withGene(true).withRolled(true).withSireRolled(true);
        store(p, RipperRules.onFeed(r, RipperRules.FeedKind.HUMAN, p.level().getGameTime()).state());
        boolean carrier = RipperLifecycle.isCarrier(p);
        if (carrier) {
            RipperLifecycle.recheck(p);
        }
        return TestCommand.ok(c, carrier ? "ripper.woke" : "ripper.woke_not_carrier", p.getDisplayName());
    }

    private static int sleep(CommandContext<CommandSourceStack> c, ServerPlayer p) {
        store(p, RipperRules.leftCarrier(BloodlineAccess.get(p).ripper()));
        return TestCommand.ok(c, "ripper.slept", p.getDisplayName());
    }

    private static int resetClock(CommandContext<CommandSourceStack> c, ServerPlayer p) {
        store(p, BloodlineAccess.get(p).ripper().withAnimalSince(0));
        return TestCommand.ok(c, "ripper.clock_reset", p.getDisplayName());
    }

    /** The Remorse of a Ripper feed, now: Weakness I and Slowness I for a minute, and its line. shortcut: the three lines of RipperFeed's private effects, copied. */
    private static int remorse(CommandContext<CommandSourceStack> c, ServerPlayer p) {
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, RipperRules.REMORSE_TICKS, 0, false, false, true));
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, RipperRules.REMORSE_TICKS, 0, false, false, true));
        p.displayClientMessage(Component.translatable(RipperFeed.REMORSE), true);
        p.sendSystemMessage(Component.translatable(RipperFeed.REMORSE));
        return TestCommand.ok(c, "ripper.remorse", p.getDisplayName());
    }

    private static int show(CommandContext<CommandSourceStack> c, ServerPlayer p) {
        RipperState r = BloodlineAccess.get(p).ripper();
        c.getSource().sendSuccess(() -> Component.translatable(TestCommand.K + "ripper.show", p.getDisplayName(), r.gene(), r.rolled(), r.awake(),
                r.animalSince(), RipperLifecycle.isCarrier(p)), false);
        return 1;
    }
}

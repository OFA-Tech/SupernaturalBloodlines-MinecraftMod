package net.ofatech.supernaturalbloodlines.parts.species.testcmd;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.NpcOriginal;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackAccess;

/** {@code /sb test sire set <player|npc>}, {@code sire clear} and {@code sire show}: the sire is a field of the bloodline, and the sireline listens to it. */
final class TestSire {
    private TestSire() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal("sire")
                .then(Commands.literal("set").then(TestCommand.targeted(TestCommand.who("sire"), (c, p) -> set(c, p, StringArgumentType.getString(c, "sire")))))
                .then(TestCommand.targeted(Commands.literal("clear"), TestSire::clear))
                .then(TestCommand.targeted(Commands.literal("show"), TestSire::show));
    }

    private static int set(CommandContext<CommandSourceStack> c, ServerPlayer p, String word) {
        UUID sire = TestCommand.resolve(c, word);
        if (sire == null) {
            return TestCommand.fail(c, "unknown_who", word);
        }
        if (sire.equals(p.getUUID())) {
            return TestCommand.fail(c, "sire.self");
        }
        BloodlineState s = BloodlineAccess.get(p);
        BloodlineAccess.set(p, s.toBuilder().sire(sire).build());
        return TestCommand.ok(c, "sire.set", p.getDisplayName(), word);
    }

    private static int clear(CommandContext<CommandSourceStack> c, ServerPlayer p) {
        BloodlineAccess.set(p, BloodlineAccess.get(p).toBuilder().sire(null).build());
        return TestCommand.ok(c, "sire.cleared", p.getDisplayName());
    }

    private static int show(CommandContext<CommandSourceStack> c, ServerPlayer p) {
        BloodlineState s = BloodlineAccess.get(p);
        UUID sire = s.sire();
        if (sire == null) {
            return TestCommand.ok(c, "sire.none", p.getDisplayName());
        }
        String name = NpcOriginal.byUuid(sire).map(n -> TestCommand.capitalised(n.id())).orElseGet(() -> {
            String known = PackAccess.nameOf(c.getSource().getServer(), sire);
            return known == null ? sire.toString() : known;
        });
        return TestCommand.ok(c, "sire.show", p.getDisplayName(), name, s.bondBroken());
    }
}

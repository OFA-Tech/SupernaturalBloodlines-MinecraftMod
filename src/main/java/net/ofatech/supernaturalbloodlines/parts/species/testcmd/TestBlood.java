package net.ofatech.supernaturalbloodlines.parts.species.testcmd;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.Supernatural;
import net.ofatech.supernaturalbloodlines.core.blood.BloodKind;
import net.ofatech.supernaturalbloodlines.core.blood.BloodSource;
import net.ofatech.supernaturalbloodlines.core.bloodline.NpcOriginal;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;
import net.ofatech.supernaturalbloodlines.parts.species.blood.VampireBloodBuff;
import net.ofatech.supernaturalbloodlines.parts.species.item.BloodStamp;
import net.ofatech.supernaturalbloodlines.parts.species.item.SiresBloodItem;
import org.jetbrains.annotations.Nullable;

/**
 * {@code /sb test blood give <kind> [source]}, {@code blood sires <source>} and {@code blood effect <seconds>}. The bottle is the real Vampire Blood sealed with
 * the kind and the source the way a bottle is sealed in play (an Original's kind needs an Original as the source: Elijah and Klaus stand in when none is named).
 */
final class TestBlood {
    private TestBlood() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> blood() {
        return Commands.literal("blood")
                .then(Commands.literal("give").then(Commands.argument("kind", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(TestArgs.bloodWords(), b))
                        .executes(c -> TestCommand.each(c, (cc, p) -> give(cc, p, StringArgumentType.getString(cc, "kind"), null)))
                        .then(TestCommand.targeted(TestCommand.who("source"),
                                (c, p) -> give(c, p, StringArgumentType.getString(c, "kind"), StringArgumentType.getString(c, "source"))))))
                .then(Commands.literal("sires").then(TestCommand.targeted(TestCommand.who("source"),
                        (c, p) -> sires(c, p, StringArgumentType.getString(c, "source")))))
                .then(Commands.literal("effect").then(TestCommand.targeted(Commands.argument("seconds", IntegerArgumentType.integer(0)),
                        (c, p) -> effect(c, p, IntegerArgumentType.getInteger(c, "seconds")))));
    }

    private static int give(CommandContext<CommandSourceStack> c, ServerPlayer p, String kindWord, @Nullable String sourceWord) {
        TestArgs.Blood chosen = TestArgs.blood(kindWord).orElse(null);
        if (chosen == null) {
            return TestCommand.fail(c, "blood.unknown_kind", kindWord);
        }
        BloodSource source = sourceFor(c, chosen, sourceWord);
        if (source == null) {
            return TestCommand.fail(c, "unknown_who", sourceWord);
        }
        ItemStack stack = new ItemStack(SpeciesRegistries.VAMPIRE_BLOOD.get());
        if (!BloodStamp.write(stack, source)) {
            return TestCommand.fail(c, "blood.no_key");
        }
        hand(p, stack);
        return TestCommand.ok(c, "blood.given", p.getDisplayName(), source.kind().name().toLowerCase(java.util.Locale.ROOT), source.name());
    }

    /** The source a bottle of this kind is sealed with: the one named, an NPC Original's own, or a fixed stand-in. Null when the name is nobody. */
    @Nullable
    private static BloodSource sourceFor(CommandContext<CommandSourceStack> c, TestArgs.Blood chosen, @Nullable String word) {
        NpcOriginal npc = chosen.npc();
        if (npc == null && word != null) {
            npc = NpcOriginal.byId(word.toLowerCase(java.util.Locale.ROOT)).orElse(null);
            if (npc == null) {
                ServerPlayer who = c.getSource().getServer().getPlayerList().getPlayerByName(word);
                return who == null ? null : new BloodSource(who.getUUID(), who.getGameProfile().getName(), false, chosen.kind());
            }
        }
        if (npc == null && word == null) {
            npc = switch (chosen.kind()) {
                case ORIGINAL -> NpcOriginal.ELIJAH;
                case ORIGINAL_HYBRID -> NpcOriginal.KLAUS;
                default -> null;
            };
        }
        if (npc != null) {
            // an Original's bottle only counts while its source is that Original, so the kind is the NPC's own
            return new BloodSource(npc.uuid(), TestCommand.capitalised(npc.id()), true, BloodKind.ofNpc(npc));
        }
        return new BloodSource(UUID.nameUUIDFromBytes(("supernaturalbloodlines:test:" + chosen.kind()).getBytes(StandardCharsets.UTF_8)),
                "Test " + chosen.kind().name().toLowerCase(java.util.Locale.ROOT), false, chosen.kind());
    }

    private static int sires(CommandContext<CommandSourceStack> c, ServerPlayer p, String word) {
        NpcOriginal npc = NpcOriginal.byId(word.toLowerCase(java.util.Locale.ROOT)).orElse(null);
        ItemStack stack;
        if (npc != null) {
            stack = SiresBloodItem.of(npc.uuid(), TestCommand.capitalised(npc.id()));
        } else {
            ServerPlayer who = c.getSource().getServer().getPlayerList().getPlayerByName(word);
            if (who == null) {
                return TestCommand.fail(c, "unknown_who", word);
            }
            boolean vampire = Supernatural.isVampiric(who);
            BloodKind kind = vampire ? BloodKind.of(BloodlineAccess.get(who).species()) : BloodKind.COMMON_VAMPIRE;
            stack = SiresBloodItem.of(new BloodSource(who.getUUID(), who.getGameProfile().getName(), false, kind), vampire);
        }
        hand(p, stack);
        return TestCommand.ok(c, "blood.sires", p.getDisplayName(), word);
    }

    /** Vampire blood in the system for this long (0 clears it): what a turning and a drink read. */
    private static int effect(CommandContext<CommandSourceStack> c, ServerPlayer p, int seconds) {
        long until = seconds == 0 ? 0 : p.level().getGameTime() + seconds * 20L;
        BloodlineAccess.set(p, BloodlineAccess.get(p).toBuilder().vampireBloodUntil(until).build());
        if (seconds > 0) {
            VampireBloodBuff.drank(p);
        }
        return TestCommand.ok(c, "blood.effect", p.getDisplayName(), seconds);
    }

    private static void hand(ServerPlayer p, ItemStack stack) {
        if (!p.getInventory().add(stack)) {
            p.drop(stack, false);
        }
    }
}

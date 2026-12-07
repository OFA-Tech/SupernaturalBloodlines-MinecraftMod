package net.ofatech.supernaturalbloodlines.restart.gametest;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.core.command.ModCommands;

/** Runs commands as a test player and keeps what they said. */
final class RestartKit {
    private RestartKit() {
    }

    static final class Capture implements CommandSource {
        final List<Component> got = new ArrayList<>();

        @Override
        public void sendSystemMessage(Component c) {
            got.add(c);
        }

        @Override
        public boolean acceptsSuccess() {
            return true;
        }

        @Override
        public boolean acceptsFailure() {
            return true;
        }

        @Override
        public boolean shouldInformAdmins() {
            return false;
        }

        String text() {
            StringBuilder b = new StringBuilder();
            for (Component c : got) {
                flatten(c, b);
                b.append('\n');
            }
            return b.toString();
        }

        private static void flatten(Component c, StringBuilder b) {
            if (c.getContents() instanceof TranslatableContents t) {
                b.append(t.getKey());
                for (Object arg : t.getArgs()) {
                    b.append(' ');
                    if (arg instanceof Component ac) {
                        flatten(ac, b);
                    } else {
                        b.append(arg);
                    }
                }
            } else {
                b.append(c.getContents() instanceof net.minecraft.network.chat.contents.PlainTextContents p ? p.text() : "");
            }
            c.getSiblings().forEach(s -> flatten(s, b));
        }
    }

    /** {@code command} is the path below {@code /supernaturalbloodlines}; the result is the command's, 0 for a refusal or a syntax error (said in {@code out}). */
    static int run(ServerPlayer p, int permission, Capture out, String command) {
        CommandSourceStack stack = new CommandSourceStack(out, p.position(), p.getRotationVector(), (ServerLevel) p.level(), permission,
                p.getGameProfile().getName(), p.getDisplayName(), p.server, p);
        try {
            return p.server.getCommands().getDispatcher().execute(ModCommands.typed(command), stack);
        } catch (CommandSyntaxException e) {
            out.got.add(Component.literal("SYNTAX: " + e.getMessage()));
            return 0;
        }
    }
}

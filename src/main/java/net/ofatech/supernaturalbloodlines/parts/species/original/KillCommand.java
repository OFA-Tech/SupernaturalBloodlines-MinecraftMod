package net.ofatech.supernaturalbloodlines.parts.species.original;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.player.vampire.IVampirePlayer;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.CommandEvent;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;

/**
 * R743: the {@code /kill} command, and only it, is a first blow for the kinds that have a dying state: they go down (Vampirism's state for the vampire
 * faction, our {@link Downed} for the rest) and a second {@code /kill} finishes them. Every other {@code generic_kill} (the mod's own final deaths,
 * {@code kill()} from another mod) stays final. The command is told apart by watching it start, because {@code kill()} cannot say who called it.
 * shortcut: only a {@code kill} typed as the command itself is seen (not one run through {@code execute}), and a random selector may name another player
 * than it kills; upgrade if either matters.
 */
final class KillCommand {
    /** The players the command is about to kill, with the server tick it was given in. */
    private static final Map<UUID, Integer> ASKED = new ConcurrentHashMap<>();

    private KillCommand() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, CommandEvent.class, KillCommand::onCommand);
    }

    private static void onCommand(CommandEvent e) {
        var context = e.getParseResults().getContext();
        if (context.getNodes().isEmpty() || !"kill".equals(context.getNodes().get(0).getNode().getName())) {
            return;
        }
        CommandSourceStack source = context.getSource();
        int now = source.getServer().getTickCount();
        ASKED.values().removeIf(t -> t != now);
        try {
            var targets = context.getArguments().get("targets");
            Collection<? extends Entity> found = targets == null ? List.of(source.getEntityOrException()) : ((EntitySelector) targets.getResult()).findEntities(source);
            for (Entity target : found) {
                if (target instanceof ServerPlayer p) {
                    ASKED.put(p.getUUID(), now);
                }
            }
        } catch (CommandSyntaxException | ClassCastException ex) {
            // the command reports it itself
        }
    }

    /** Whether this death is the command's first blow on a kind that goes down: it is put in its dying state and the caller cancels the death. */
    static boolean takeDown(ServerPlayer p, DamageSource source) {
        Integer asked = ASKED.remove(p.getUUID());
        if (asked == null || asked != p.getServer().getTickCount() || !source.is(DamageTypes.GENERIC_KILL) || source.getEntity() != null) {
            return false;
        }
        IVampirePlayer vampire = VampirismAPI.vampirePlayer(p);
        if (vampire.isDBNO() || Downed.isDowned(p)) {
            return false; // already down: this one finishes them
        }
        // a blow Vampirism's state accepts (magic is one it never lets kill); it refuses a Neonatal vampire and a player who is not in the vampire faction
        if (vampire.onDeadlyHit(p.damageSources().magic())) {
            return true;
        }
        if (OriginalRules.goesDown(BloodlineAccess.get(p).species())) {
            Downed.start(p, source);
            return true;
        }
        return false;
    }
}

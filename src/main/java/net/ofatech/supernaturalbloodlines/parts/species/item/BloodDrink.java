package net.ofatech.supernaturalbloodlines.parts.species.item;

import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;
import net.ofatech.supernaturalbloodlines.parts.species.line.Lines;
import org.jetbrains.annotations.Nullable;

/**
 * What drinking an Original's blood does, for every drinkable blood that names a source (a Vampire Blood sealed with an Original or an Original hybrid): the source is remembered as
 * the drinker's <em>pending</em> sire for as long as the {@code original_blood} effect lasts, and the drinker is told so. Nobody is sired by a drink alone: the
 * source becomes the sire (and the line root, hidden until discovered) only when the blood leads to a turning, at the moment it completes: the hybrid transition
 * ({@code TransitionHandler}, {@code pendingSire}) or the vampire turning ({@code TurningHandler}). A human who drank and never turned has no sire and no line,
 * and nothing is said when the effect simply runs out.
 */
public final class BloodDrink {
    public static final String DRUNK = "supernaturalbloodlines.blood.drunk";
    /** The same, for a drink that also puts vampire blood in a human: it says what that does. */
    public static final String DRUNK_MARKED = "supernaturalbloodlines.blood.drunk_marked";

    /** The same, for a werewolf whose drink starts the hybrid transition if they die while it lasts. */
    public static final String DRUNK_TRANSITION = "supernaturalbloodlines.blood.drunk_transition";

    private BloodDrink() {
    }

    /**
     * @param species the source's species name when the blood records it (a bottle), for the hybrid transition's source check at death; null when it names none.
     *                The message names the source only once the drinker has discovered the line.
     */
    public static void drank(ServerPlayer player, UUID source, @Nullable String species) {
        drank(player, source, species, false);
    }

    /** A werewolf's drink of blood that starts the hybrid transition when they die with it: the message says so. */
    public static void drankForTransition(ServerPlayer player, UUID source, @Nullable String species) {
        drank(player, source, species, false, DRUNK_TRANSITION);
    }

    /** @param marks the drink also marks the drinker with vampire blood: the message warns what dying with it does */
    public static void drank(ServerPlayer player, UUID source, @Nullable String species, boolean marks) {
        drank(player, source, species, marks, marks ? DRUNK_MARKED : DRUNK);
    }

    private static void drank(ServerPlayer player, UUID source, @Nullable String species, boolean marks, String messageKey) {
        player.setData(SpeciesRegistries.BLOOD_SOURCE, source);
        if (species == null) {
            player.removeData(SpeciesRegistries.BLOOD_SOURCE_SPECIES);
        } else {
            player.setData(SpeciesRegistries.BLOOD_SOURCE_SPECIES, species);
        }
        player.addEffect(new MobEffectInstance(SpeciesRegistries.ORIGINAL_BLOOD_EFFECT, OriginalBloodEffect.DURATION_TICKS));
        Component name = Lines.shownName(player.server, player, source);
        if (marks) {
            player.sendSystemMessage(Component.translatable(messageKey, name, OriginalBloodEffect.DURATION_TICKS / 1200, BloodBottles.vampireBloodMinutes()));
        } else {
            player.sendSystemMessage(Component.translatable(messageKey, name, OriginalBloodEffect.DURATION_TICKS / 1200));
        }
    }
}

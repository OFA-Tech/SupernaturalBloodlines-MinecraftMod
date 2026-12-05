package net.ofatech.supernaturalbloodlines.parts.raceforms.catches;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.ofatech.supernaturalbloodlines.core.raceform.FormState;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FormService;
import net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved;

/**
 * The Carved Body catch: a plant's human body is tied to a log within six blocks of the rite's circle. If that block stops being a log the body is lost:
 * the human form locks and the player is back in true form, and a log planted there again does not restore it. A log in a chunk that is not loaded is not
 * looked at (a tree nobody can see is not a tree that fell), so the body is never lost to an unloaded chunk.
 */
public final class CarvedBodyCatch {
    public static final int RADIUS = 6;
    public static final int CHECK_TICKS = 200;
    public static final String ROUTE = "rite:carved_body";
    public static final String LOST = "supernaturalbloodlines.raceform.carved_body_lost";
    public static final String TIED = "supernaturalbloodlines.raceform.carved_body_tied";

    private CarvedBodyCatch() {
    }

    /** The nearest log within {@link #RADIUS} blocks of the centre, if there is one. */
    public static Optional<BlockPos> nearestLog(ServerLevel level, BlockPos centre) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(centre.offset(-RADIUS, -RADIUS, -RADIUS), centre.offset(RADIUS, RADIUS, RADIUS))) {
            if (level.hasChunkAt(p) && level.getBlockState(p).is(BlockTags.LOGS)) {
                double d = p.distSqr(centre);
                if (d < bestDistance) {
                    bestDistance = d;
                    best = p.immutable();
                }
            }
        }
        return Optional.ofNullable(best);
    }

    /** Ties the player's body to the nearest log and says so; false (nothing changed) when there is none. */
    public static boolean tie(ServerPlayer p, ServerLevel level, BlockPos circleCentre) {
        Optional<BlockPos> log = nearestLog(level, circleCentre);
        if (log.isEmpty()) {
            return false;
        }
        BlockPos at = log.get();
        p.setData(RaceFormSaved.STATE, FormService.state(p).withAnchor(Optional.of(new FormState.Anchor(level.dimension().location().toString(), at.getX(), at.getY(), at.getZ()))));
        p.sendSystemMessage(Component.translatable(TIED));
        return true;
    }

    /** Every {@link #CHECK_TICKS} ticks and at login. */
    public static void check(ServerPlayer p) {
        FormState state = FormService.state(p);
        if (state.anchor().isEmpty()) {
            return;
        }
        if (!state.humanUnlocked().contains(ROUTE)) {
            p.setData(RaceFormSaved.STATE, state.withAnchor(Optional.empty()));
            return;
        }
        FormState.Anchor a = state.anchor().get();
        ResourceLocation dimension = ResourceLocation.tryParse(a.dimension());
        ServerLevel level = dimension == null ? null : p.server.getLevel(ResourceKey.create(Registries.DIMENSION, dimension));
        BlockPos at = new BlockPos(a.x(), a.y(), a.z());
        if (level == null || !level.hasChunkAt(at) || level.getBlockState(at).is(BlockTags.LOGS)) {
            return;
        }
        p.setData(RaceFormSaved.STATE, state.withAnchor(Optional.empty()));
        FormService.lock(p, ROUTE);
        FormService.forceTrue(p, "carved body lost");
        p.sendSystemMessage(Component.translatable(LOST));
    }
}

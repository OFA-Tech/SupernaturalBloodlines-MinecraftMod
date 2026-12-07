package net.ofatech.supernaturalbloodlines.core.ward;

import java.lang.reflect.Method;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.bloodline.FailureBreaker;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.VisibleForTesting;

/**
 * The claim check: what Open Parties and Claims decides for us, whether ground is open to an owner (unclaimed, claimed by the owner, or
 * claimed by somebody in the owner's party). There a ward may be raised (R301; it never defines the home) and a Brother may hunt (R148).
 * Reflection, as the pack-party link: every name below was read from the 0.33.0 jar with javap and read again from the pack's 0.34.1 and Team Claims 1.7.0 (OpacApiNamesTest), the mod is not a build dependency, and
 * without it, or when its API is not the one read, there is no check.
 * Five failed calls in a row turn the check off (fail open, one warning), one answer starts the count again.
 */
public final class ClaimGuard {
    /** What a test installs in place of the mod. */
    public interface Check {
        boolean allows(ServerLevel level, BlockPos pos, UUID owner);
    }

    private static final int FAIL_LIMIT = 5;
    private static volatile Check override;
    @Nullable
    private static Opac opac;
    private static boolean tried;

    private ClaimGuard() {
    }

    @VisibleForTesting
    public static void install(@Nullable Check check) {
        override = check;
    }

    /** Whether ground at {@code pos} is open to {@code owner}: a ward may be raised, a Brother may hunt. True when there is no claims mod, the link is off, or the mod's API failed. */
    public static boolean allows(ServerLevel level, BlockPos pos, UUID owner) {
        Check pinned = override;
        if (pinned != null) {
            return pinned.allows(level, pos, owner);
        }
        Opac mod = opac();
        return mod == null || mod.allows(level.getServer(), level.dimension().location(), pos, owner);
    }

    public static boolean allowsBox(ServerLevel level, BlockPos centre, int half, UUID owner) {
        var box = new net.ofatech.supernaturalbloodlines.core.ward.WardRules.Box(centre.getX(), centre.getY(), centre.getZ(), half);
        for (var chunk : net.ofatech.supernaturalbloodlines.core.ward.WardRules.chunksOf(box)) {
            if (!allows(level, new BlockPos(chunk.x() << 4, centre.getY(), chunk.z() << 4), owner)) {
                return false;
            }
        }
        return true;
    }

    @Nullable
    private static synchronized Opac opac() {
        if (!tried) {
            tried = true;
            try {
                opac = new Opac();
            } catch (ReflectiveOperationException | LinkageError missing) {
                opac = null;
                if (net.neoforged.fml.ModList.get().isLoaded("openpartiesandclaims")) {
                    SupernaturalBloodlines.LOGGER.warn("The claim check is off: Open Parties and Claims hooks could not be loaded", missing);
                }
            }
        }
        return opac;
    }

    private static final class Opac {
        private final Method apiGet;
        private final Method claimsManager;
        private final Method claimAt;
        private final Method claimOwner;
        private final Method partyManager;
        private final Method byMember;
        private final Method byOwner;
        private final Method partyId;
        private final FailureBreaker breaker = new FailureBreaker(FAIL_LIMIT);

        Opac() throws ReflectiveOperationException {
            Class<?> api = Class.forName("xaero.pac.common.server.api.OpenPACServerAPI");
            Class<?> claims = Class.forName("xaero.pac.common.server.claims.api.IServerClaimsManagerAPI");
            Class<?> claim = Class.forName("xaero.pac.common.claims.player.api.IPlayerChunkClaimAPI");
            Class<?> parties = Class.forName("xaero.pac.common.server.parties.party.api.IPartyManagerAPI");
            Class<?> party = Class.forName("xaero.pac.common.server.parties.party.api.IServerPartyAPI");
            apiGet = api.getMethod("get", MinecraftServer.class);
            claimsManager = api.getMethod("getServerClaimsManager");
            claimAt = claims.getMethod("get", net.minecraft.resources.ResourceLocation.class, BlockPos.class);
            claimOwner = claim.getMethod("getPlayerId");
            partyManager = api.getMethod("getPartyManager");
            byMember = parties.getMethod("getPartyByMember", UUID.class);
            byOwner = parties.getMethod("getPartyByOwner", UUID.class);
            partyId = party.getMethod("getId");
        }

        boolean allows(MinecraftServer server, net.minecraft.resources.ResourceLocation dimension, BlockPos pos, UUID owner) {
            if (breaker.tripped()) {
                return true;
            }
            try {
                Object serverApi = apiGet.invoke(null, server);
                Object claim = claimAt.invoke(claimsManager.invoke(serverApi), dimension, pos);
                if (claim == null) {
                    breaker.record(true);
                    return true;
                }
                UUID claimant = (UUID) claimOwner.invoke(claim);
                boolean ok = owner.equals(claimant) || sameParty(partyManager.invoke(serverApi), owner, claimant);
                breaker.record(true);
                return ok;
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                if (breaker.record(false)) {
                    SupernaturalBloodlines.LOGGER.warn("The claim check is off: Open Parties and Claims failed {} calls in a row (last: {})", FAIL_LIMIT, e.toString());
                }
                return true;
            }
        }

        private boolean sameParty(Object manager, UUID a, UUID b) throws ReflectiveOperationException {
            Object partyA = partyOf(manager, a);
            Object partyB = partyOf(manager, b);
            return partyA != null && partyB != null && partyId.invoke(partyA).equals(partyId.invoke(partyB));
        }

        private Object partyOf(Object manager, UUID id) throws ReflectiveOperationException {
            Object party = byMember.invoke(manager, id);
            return party != null ? party : byOwner.invoke(manager, id);
        }
    }
}

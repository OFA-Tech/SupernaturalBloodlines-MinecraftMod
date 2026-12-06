package net.ofatech.supernaturalbloodlines.parts.species.group;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.factions.IPlayableFaction;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Lineage;
import net.ofatech.supernaturalbloodlines.core.group.GroupType;
import net.ofatech.supernaturalbloodlines.core.group.GroupKinds;
import net.ofatech.supernaturalbloodlines.core.group.GroupTypeSet;
import net.ofatech.supernaturalbloodlines.core.group.GroupTypes;
import net.ofatech.supernaturalbloodlines.core.group.JoinRules;
import net.ofatech.supernaturalbloodlines.core.rite.RaceLinks;
import net.ofatech.supernaturalbloodlines.shared.species.TensuraRaceId;
import net.ofatech.supernaturalbloodlines.core.group.brotherhood.BrotherhoodFit;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesEligibility;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackIndex;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.VampirismSupernatural;

/** What type a player's group is, or would be: the live facts for {@link GroupTypes}, and the stored type of a group. */
public final class Groups {
    private static final ResourceLocation HUNTER = ResourceLocation.parse("vampirism:hunter");

    private Groups() {
    }

    /** A werewolf, a wolf by lineage, or werewolf kin for a pack (a Moon-Bound wolf in human form, from the race forms part). */
    private static boolean werewolfFact(ServerPlayer p, Lineage lineage) {
        return VampirismSupernatural.isWerewolf(p) || lineage != Lineage.NONE || net.ofatech.supernaturalbloodlines.shared.raceform.PackKin.werewolfLike(p);
    }

    public static boolean isHunter(ServerPlayer p) {
        Species s = BloodlineAccess.get(p).species();
        if (s == Species.HUNTER_OF_THE_FIVE || s == Species.POTENTIAL) {
            return true;
        }
        IPlayableFaction<?> f = VampirismAPI.factionPlayerHandler(p).getCurrentFaction();
        return f != null && HUNTER.equals(f.getID());
    }

    public static boolean isMagicUser(Species s) {
        return s == Species.WITCH || s == Species.SIPHONER || s == Species.HERETIC;
    }

    /** What the brotherhood's fit reads about a player: the hunter fact given, the rest live. */
    public static BrotherhoodFit.Facts brotherFacts(ServerPlayer p, boolean hunter) {
        var state = BloodlineAccess.get(p);
        boolean werewolf = werewolfFact(p, state.wolf().lineage());
        return new BrotherhoodFit.Facts(hunter, state.species(), VampirismSupernatural.isVampire(p), werewolf, SpeciesEligibility.isHumanLike(p));
    }

    /** A plain human: no species, human-like, no vampire and no werewolf fact, and not a hunter. */
    public static boolean isPlainHuman(ServerPlayer p) {
        return BrotherhoodFit.fits(brotherFacts(p, false));
    }

    /** The one set of facts every derivation reads, for a leader and for a member alike. An Ascension Bloodfiend counts as a vampire; no other race is read. */
    public static GroupTypes.Leader facts(ServerPlayer p) {
        var state = BloodlineAccess.get(p);
        boolean werewolf = werewolfFact(p, state.wolf().lineage());
        boolean vampire = VampirismSupernatural.isVampire(p) || RaceLinks.isVampire(TensuraRaceId.of(p));
        return new GroupTypes.Leader(state.species(), vampire, werewolf, isHunter(p), SpeciesEligibility.isHumanLike(p));
    }

    /** The main type this player's own kind leads, from the facts that can be read now. */
    public static GroupType derive(ServerPlayer p) {
        return GroupTypes.of(facts(p));
    }

    /** Every type this player's kinds lead; it holds {@link #derive}. */
    public static GroupTypeSet deriveSet(ServerPlayer p) {
        return GroupTypes.setOf(facts(p));
    }

    /** The types this person personally fits (a pack always). */
    public static GroupTypeSet fitsSet(ServerPlayer p) {
        return GroupKinds.fitsOf(facts(p));
    }

    /** The types of the group {@code leader} leads, as the rules read them: the switches applied, a group with no row a pack. */
    public static GroupTypeSet typeSetOfGroup(ServerLevel level, UUID leader) {
        GroupIndex groups = GroupIndex.get(level);
        return groups.existingGroupOf(leader).map(g -> JoinRules.effective(groups.typeSet(g), Groups::enabled, GroupsConfig.multiOn())).orElse(GroupTypeSet.single(GroupType.PACK));
    }

    /** The types of the group the player is in, else the set their own kinds would lead. */
    public static GroupTypeSet typeSetOf(ServerPlayer p) {
        PackIndex packs = PackIndex.get(p.serverLevel());
        return packs.inPack(p.getUUID()) ? typeSetOfGroup(p.serverLevel(), packs.leaderOf(p.getUUID())) : deriveSet(p);
    }

    /** Whether the type's own switch is on (a pack is always on). */
    public static boolean enabled(GroupType type) {
        return switch (type) {
            case PACK -> true;
            case CLAN -> GroupsConfig.groupsEnabled() && GroupsConfig.clansEnabled();
            case COVEN -> GroupsConfig.groupsEnabled() && GroupsConfig.covensEnabled();
            case BROTHERHOOD -> GroupsConfig.groupsEnabled() && GroupsConfig.brotherhoodEnabled();
        };
    }

    /** The kinds {@link #enabled} says are on, a bit each. */
    public static int enabledMask() {
        int mask = 0;
        for (GroupType type : GroupType.values()) {
            if (enabled(type)) {
                mask |= GroupTypeSet.bit(type);
            }
        }
        return mask;
    }

    /** The type of the group the player is in, else the type their own kind would lead. */
    public static GroupType typeOf(ServerPlayer p) {
        PackIndex packs = PackIndex.get(p.serverLevel());
        return packs.inPack(p.getUUID()) ? typeOfGroup(p.serverLevel(), packs.leaderOf(p.getUUID())) : derive(p);
    }

    /** The stored type of the group {@code leader} leads; a group that has no row yet is a pack. */
    public static GroupType typeOfGroup(ServerLevel level, UUID leader) {
        GroupIndex groups = GroupIndex.get(level);
        return groups.existingGroupOf(leader).map(groups::typeOf).orElse(GroupType.PACK);
    }
}

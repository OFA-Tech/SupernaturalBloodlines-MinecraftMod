package net.ofatech.supernaturalbloodlines.restart;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.ofatech.supernaturalbloodlines.core.restart.Scope;
import net.ofatech.supernaturalbloodlines.core.restart.Sealed;
import net.ofatech.supernaturalbloodlines.core.rite.LoadedRites;
import net.ofatech.supernaturalbloodlines.core.rite.RiteAdvancements;
import net.ofatech.supernaturalbloodlines.core.rite.RiteUnlockTable;
import net.ofatech.supernaturalbloodlines.core.supernatural.SkillTable;
import net.ofatech.supernaturalbloodlines.core.supernatural.SkillTree;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalAccess;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalRace;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalState;
import net.ofatech.supernaturalbloodlines.shared.supernatural.PlayerRaces;

/**
 * The supernatural scope: ladder rungs and skill points back to the start, the hub skills, the known rites and the Rite of Mastery's choice sealed. Names no mod class
 * of its own (the faction is read through {@link PlayerRaces}); the species goes back to human in {@code VampirismSystem}, which has the Vampirism classes.
 */
final class SupernaturalSystem implements RestartSystem {
    /** The Rite of Mastery's choice: a string in the part of the player's data that survives death (the same key as the evolution rites part). */
    static final String MASTERY_KEY = "supernaturalbloodlines_mastery_choice";

    @Override
    public List<Sealed> seal(ServerPlayer p, Scope scope) {
        List<Sealed> out = new ArrayList<>();
        if (!scope.includes(Scope.SUPERNATURAL)) {
            return out;
        }
        SupernaturalState s = SupernaturalAccess.get(p);
        for (String id : s.skills().stream().sorted().toList()) {
            RungOf r = rungOf(p, id);
            out.add(new Sealed(Sealed.HUB_SKILL, id, r.race, r.rung, false, -1, 0, ""));
        }
        for (String rite : RiteUnlockTable.GATED.keySet()) {
            if (LoadedRites.present(p.server, rite) && done(p, RiteAdvancements.known(rite))) {
                out.add(new Sealed(Sealed.RITE, rite, "", 0, false, -1, 0, ""));
            }
        }
        String choice = flags(p).getString(MASTERY_KEY);
        if (!choice.isEmpty()) {
            out.add(new Sealed(Sealed.MASTERY, choice, "", 0, false, -1, 0, ""));
        }
        return out;
    }

    private record RungOf(String race, int rung) {
    }

    /** The race whose tree lists the skill (the player's own races first) and the rung it needs there. */
    private static RungOf rungOf(ServerPlayer p, String skill) {
        List<SupernaturalRace> order = new ArrayList<>(PlayerRaces.of(p));
        for (SupernaturalRace r : SupernaturalRace.values()) {
            if (!order.contains(r)) {
                order.add(r);
            }
        }
        for (SupernaturalRace r : order) {
            SkillTree.Entry e = SkillTable.current().tree(r).entry(skill).orElse(null);
            if (e != null) {
                return new RungOf(r.id(), e.rung());
            }
        }
        return new RungOf(SupernaturalRace.HUMAN.id(), 0);
    }

    @Override
    public void reset(ServerPlayer p, Scope scope, Report report) {
        if (!scope.includes(Scope.SUPERNATURAL)) {
            return;
        }
        SupernaturalState s = SupernaturalAccess.get(p);
        SupernaturalAccess.set(p, s.toBuilder().rungs(Map.of()).raceSince(Map.of()).sp(0).spEarned(0).done(Set.of()).claimed(Set.of())
                .counters(Map.of()).lifetime(Map.of()).skills(Set.of()).build());
        for (String rite : RiteUnlockTable.GATED.keySet()) {
            if (LoadedRites.present(p.server, rite) && done(p, RiteAdvancements.known(rite))) {
                revoke(p, RiteAdvancements.known(rite));
                award(p, RiteAdvancements.sealed(rite));
            }
        }
        flags(p).remove(MASTERY_KEY);
        report.did("ladder");
    }

    @Override
    public void facts(ServerPlayer p, Facts f) {
        SupernaturalState s = SupernaturalAccess.get(p);
        f.rungs.putAll(s.rungs());
        f.raceSince.addAll(s.raceSince().keySet());
        for (String rite : RiteUnlockTable.GATED.keySet()) {
            if (done(p, RiteAdvancements.known(rite))) {
                f.knownRites.add(rite);
            }
        }
    }

    @Override
    public boolean handles(String system) {
        return Sealed.HUB_SKILL.equals(system) || Sealed.RITE.equals(system) || Sealed.MASTERY.equals(system);
    }

    @Override
    public boolean restore(ServerPlayer p, Sealed s) {
        switch (s.system()) {
            case Sealed.HUB_SKILL -> {
                SupernaturalState st = SupernaturalAccess.get(p);
                Set<String> skills = new HashSet<>(st.skills());
                skills.add(s.id());
                SupernaturalAccess.set(p, st.toBuilder().skills(skills).build());
                return true;
            }
            case Sealed.RITE -> {
                if (!done(p, RiteAdvancements.known(s.id()))) {
                    award(p, RiteAdvancements.known(s.id()));
                }
                revoke(p, RiteAdvancements.sealed(s.id()));
                return true;
            }
            case Sealed.MASTERY -> {
                if (flags(p).getString(MASTERY_KEY).isEmpty()) {
                    flags(p).putString(MASTERY_KEY, s.id());
                }
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    private static CompoundTag flags(Player p) {
        CompoundTag data = p.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG, Tag.TAG_COMPOUND)) {
            data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        return data.getCompound(Player.PERSISTED_NBT_TAG);
    }

    private static AdvancementHolder holder(ServerPlayer p, String id) {
        return p.server.getAdvancements().get(ResourceLocation.parse(id));
    }

    private static boolean done(ServerPlayer p, String id) {
        AdvancementHolder h = holder(p, id);
        return h != null && p.getAdvancements().getOrStartProgress(h).isDone();
    }

    private static void award(ServerPlayer p, String id) {
        AdvancementHolder h = holder(p, id);
        if (h != null && !done(p, id)) {
            p.getAdvancements().award(h, RiteAdvancements.CRITERION);
        }
    }

    private static void revoke(ServerPlayer p, String id) {
        AdvancementHolder h = holder(p, id);
        if (h != null && done(p, id)) {
            p.getAdvancements().revoke(h, RiteAdvancements.CRITERION);
        }
    }
}

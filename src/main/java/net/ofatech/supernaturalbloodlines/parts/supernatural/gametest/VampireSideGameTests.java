package net.ofatech.supernaturalbloodlines.parts.supernatural.gametest;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.factions.IPlayableFaction;
import de.teamlapen.vampirism.api.entity.player.IFactionPlayer;
import de.teamlapen.vampirism.api.entity.player.skills.ISkill;
import de.teamlapen.vampirism.api.entity.player.skills.ISkillHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.mixin.SupernaturalMixinPlugin;
import net.ofatech.supernaturalbloodlines.parts.supernatural.vampireside.VampireSide;

/**
 * R520-R523: a hybrid type unlocks and uses Vampirism's real vampire skills on its VampirePlayer handler, next to its Werewolves tree. Needs Vampirism and
 * Werewolves. The unlock goes through Vampirism's own packet handler (the mixin hook), with the packet built by reflection and a context that runs the work at once.
 */
@PrefixGameTestTemplate(false)
public final class VampireSideGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    /** The root-first chain to a passive attribute skill (vampirism:vampire_speed): the tree is a line to it. */
    private static final List<String> TO_SPEED = List.of("vampirism:night_vision", "vampirism:vampire_regeneration", "vampirism:fledgling", "vampirism:sunscreen",
            "vampirism:vampire_speed");

    private VampireSideGameTests() {}

    private static ServerPlayer wolf(GameTestHelper helper, Species species, int level) {
        ServerPlayer p = TestPlayers.create(helper);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(species).turnedAt(1).build());
        IPlayableFaction<?> wolves = de.teamlapen.werewolves.api.WReference.WEREWOLF_FACTION;
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(wolves, level), "could not join the werewolves at level " + level);
        return p;
    }

    private static ISkillHandler<?> vampire(ServerPlayer p) {
        return VampirismAPI.vampirePlayer(p).getSkillHandler();
    }

    private static java.util.Set<ResourceLocation> ids(ServerPlayer p) {
        java.util.Set<ResourceLocation> out = new java.util.HashSet<>();
        p.getAttributes().getSyncableAttributes().forEach(a -> a.getModifiers().forEach(m -> out.add(m.id())));
        return out;
    }

    private static ISkillHandler<?> werewolf(ServerPlayer p) {
        return VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().orElseThrow().getSkillHandler();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static boolean has(ISkillHandler<?> handler, String id) {
        return ((ISkillHandler) handler).isSkillEnabled((ISkill) VampirismRegistries.SKILL.get().get(ResourceLocation.parse(id)));
    }

    /** Vampirism's own packet handler with a context that runs the queued work now, as the server thread would. */
    private static void clickWithTheRealPacket(ServerPlayer p, String id) throws ReflectiveOperationException {
        Object packet = Class.forName("de.teamlapen.vampirism.network.ServerboundUnlockSkillPacket").getConstructor(ResourceLocation.class)
                .newInstance(ResourceLocation.parse(id));
        Class<?> handlerClass = Class.forName("de.teamlapen.vampirism.server.ServerPayloadHandler");
        Object handler = handlerClass.getMethod("getInstance").invoke(null);
        IPayloadContext context = (IPayloadContext) Proxy.newProxyInstance(IPayloadContext.class.getClassLoader(), new Class<?>[] {IPayloadContext.class}, (proxy, m, args) -> {
            switch (m.getName()) {
                case "player":
                    return p;
                case "enqueueWork":
                    if (args[0] instanceof Runnable r) {
                        r.run();
                    } else if (args[0] instanceof java.util.function.Supplier<?> s) {
                        s.get();
                    }
                    return CompletableFuture.completedFuture(null);
                default:
                    return null;
            }
        });
        Method handle = null;
        for (Method m : handlerClass.getMethods()) {
            if (m.getName().equals("handleUnlockSkillPacket")) {
                handle = m;
            }
        }
        handle.invoke(handler, packet, context);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theUnlockHookLandedOnVampirismsPacketHandler(GameTestHelper helper) {
        helper.assertTrue(SupernaturalMixinPlugin.unlockHooked(), "SkillUnlockMixin did not land on ServerPayloadHandler.handleUnlockSkillPacket");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridsVampireHandlerGetsTheLevelTreeAndAPoolOfItsOwn(GameTestHelper helper) {
        ServerPlayer p = wolf(helper, Species.HYBRID, 14);
        helper.assertTrue(vampire(p).unlockedSkillTrees().isEmpty(), "the vampire handler has trees before anything was done");
        VampireSide.sync(p);
        helper.assertTrue(vampire(p).unlockedSkillTrees().size() == 1, "trees: " + vampire(p).unlockedSkillTrees());
        helper.assertTrue(werewolf(p).getLeftSkillPoints() > 0, "the werewolf handler has no points to share");
        helper.assertTrue(vampire(p).getLeftSkillPoints() == werewolf(p).getLeftSkillPoints(),
                "pool " + vampire(p).getLeftSkillPoints() + " is not the werewolf tree's income " + werewolf(p).getLeftSkillPoints());
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridUnlocksARealVampireSkillThroughVampirismsOwnPacket(GameTestHelper helper) throws ReflectiveOperationException {
        ServerPlayer p = wolf(helper, Species.HYBRID, 14);
        VampireSide.sync(p);
        int points = vampire(p).getLeftSkillPoints();
        int werewolfPoints = werewolf(p).getLeftSkillPoints();
        clickWithTheRealPacket(p, "vampirism:night_vision");
        helper.assertTrue(has(vampire(p), "vampirism:night_vision"), "the vampire skill is not enabled on the VampirePlayer handler");
        helper.assertTrue(vampire(p).getLeftSkillPoints() < points, "the click cost no points");
        helper.assertTrue(werewolf(p).getLeftSkillPoints() == werewolfPoints, "the werewolf tree was charged");
        helper.assertTrue(!has(werewolf(p), "vampirism:night_vision"), "the werewolf handler holds a vampire skill");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPlainWerewolfCannotUnlockAVampireSkill(GameTestHelper helper) throws ReflectiveOperationException {
        ServerPlayer p = wolf(helper, Species.NONE, 14);
        VampireSide.sync(p);
        helper.assertTrue(vampire(p).unlockedSkillTrees().isEmpty(), "a plain werewolf has a vampire tree");
        clickWithTheRealPacket(p, "vampirism:night_vision");
        helper.assertTrue(!has(vampire(p), "vampirism:night_vision"), "a plain werewolf unlocked a vampire skill");
        helper.assertTrue(VampireSide.unlock(p, ResourceLocation.parse("vampirism:night_vision")).reason().equals("not_hybrid"), "the refusal is not not_hybrid");
        helper.assertTrue(vampire(p).getLeftSkillPoints() == 0, "a plain werewolf has vampire points");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anOriginalHybridAndATribridHaveItToo(GameTestHelper helper) {
        for (Species s : new Species[] {Species.ORIGINAL_HYBRID, Species.TRIBRID}) {
            ServerPlayer p = wolf(helper, s, 14);
            VampireSide.sync(p);
            helper.assertTrue(vampire(p).unlockedSkillTrees().size() == 1 && vampire(p).getLeftSkillPoints() > 0, s + " has no vampire tree or points");
            helper.assertTrue(VampireSide.unlock(p, ResourceLocation.parse("vampirism:night_vision")).ok(), s + " could not unlock a vampire skill");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aVampireSkillTakesEffectAndIsTakenBackWithTheVampireSide(GameTestHelper helper) {
        ServerPlayer p = wolf(helper, Species.HYBRID, 14);
        VampireSide.sync(p);
        java.util.Set<ResourceLocation> before = ids(p);
        for (String id : TO_SPEED) {
            VampireSide.Outcome o = VampireSide.unlock(p, ResourceLocation.parse(id));
            helper.assertTrue(o.ok(), id + " was refused: " + o.reason() + " (points left " + vampire(p).getLeftSkillPoints() + ")");
        }
        helper.assertTrue(has(vampire(p), "vampirism:vampire_speed"), "the speed skill is not enabled");
        java.util.Set<ResourceLocation> added = new java.util.HashSet<>(ids(p));
        added.removeAll(before);
        helper.assertTrue(!added.isEmpty(), "the speed skill put no modifier on the player");
        // the player stops being a hybrid: the vampire side goes
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(Species.NONE).turnedAt(1).build());
        VampireSide.sync(p);
        helper.assertTrue(!has(vampire(p), "vampirism:vampire_speed") && vampire(p).unlockedSkillTrees().isEmpty(), "the vampire side is still there");
        helper.assertTrue(java.util.Collections.disjoint(ids(p), added), "the modifiers " + added + " are still on the player: " + ids(p));
        helper.assertTrue(werewolf(p).getLeftSkillPoints() >= 0 && VampirismAPI.factionPlayerHandler(p).getCurrentFaction() != null, "the werewolf side was touched");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theVampireSideSurvivesASaveAndReload(GameTestHelper helper) throws ReflectiveOperationException {
        ServerPlayer p = wolf(helper, Species.HYBRID, 14);
        VampireSide.sync(p);
        helper.assertTrue(VampireSide.unlock(p, ResourceLocation.parse("vampirism:night_vision")).ok(), "could not unlock");
        Object vampirePlayer = VampirismAPI.vampirePlayer(p);
        HolderLookup.Provider registries = p.registryAccess();
        CompoundTag saved = (CompoundTag) vampirePlayer.getClass().getMethod("serializeNBT", HolderLookup.Provider.class).invoke(vampirePlayer, registries);
        vampire(p).reset(); // a player who has just logged in: nothing loaded yet
        helper.assertTrue(!has(vampire(p), "vampirism:night_vision"), "the reset did not clear the handler");
        vampirePlayer.getClass().getMethod("deserializeNBT", HolderLookup.Provider.class, CompoundTag.class).invoke(vampirePlayer, registries, saved);
        helper.assertTrue(has(vampire(p), "vampirism:night_vision"), "the skill is gone after the reload");
        VampireSide.sync(p);
        helper.assertTrue(has(vampire(p), "vampirism:night_vision") && vampire(p).unlockedSkillTrees().size() == 1, "the upkeep after the reload lost it");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aRealVampiresHandlerIsLeftToVampirism(GameTestHelper helper) throws ReflectiveOperationException {
        ServerPlayer p = TestPlayers.create(helper);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(Species.NONE).turnedAt(1).build());
        IPlayableFaction<?> vampires = VReference.VAMPIRE_FACTION;
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(vampires, 14), "could not join the vampires");
        IFactionPlayer<?> fp = VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().orElseThrow();
        helper.assertTrue(!VampireSide.eligible(p), "a vampire is eligible for the vampire side");
        helper.assertTrue(!VampireSide.claims(p, ResourceLocation.parse("vampirism:night_vision")), "the hook claims a vampire's own click");
        int trees = fp.getSkillHandler().unlockedSkillTrees().size();
        VampireSide.sync(p);
        helper.assertTrue(fp.getSkillHandler().unlockedSkillTrees().size() == trees && trees > 0, "the upkeep touched a real vampire's trees: " + trees);
        clickWithTheRealPacket(p, "vampirism:night_vision");
        helper.assertTrue(has(fp.getSkillHandler(), "vampirism:night_vision"), "Vampirism's own unlock no longer works for a vampire");
        helper.succeed();
    }
}

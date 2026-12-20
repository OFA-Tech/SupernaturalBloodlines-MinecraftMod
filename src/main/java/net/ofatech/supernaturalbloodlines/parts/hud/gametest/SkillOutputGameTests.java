package net.ofatech.supernaturalbloodlines.parts.hud.gametest;

import dev.architectury.networking.NetworkManager;
import dev.architectury.utils.Env;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.storage.TensuraStorages;
import net.minecraft.core.RegistryAccess;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.hud.tensura.SkillScroll;

/**
 * The skill output key end to end on the server: the packet our client sends ({@link SkillScroll#packet}) is handled by ManasCore's own handler, which runs Tensura's
 * checks and the skill's {@code onScroll}; the value is read back from the skill instance's NBT. Needs Tensura.
 */
@PrefixGameTestTemplate(false)
public final class SkillOutputGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private SkillOutputGameTests() {
    }

    /** Runs a client packet on the server as the network would, for this player. */
    private static void receive(ServerPlayer p, io.github.manasmods.manascore.skill.impl.network.c2s.RequestSkillScrollPacket packet) {
        packet.handle(new NetworkManager.PacketContext() {
            @Override
            public Player getPlayer() {
                return p;
            }

            @Override
            public void queue(Runnable r) {
                r.run();
            }

            @Override
            public Env getEnvironment() {
                return Env.SERVER;
            }

            @Override
            public RegistryAccess registryAccess() {
                return p.registryAccess();
            }
        });
    }

    private static CompoundTag tag(ServerPlayer p, ManasSkillInstance inst) {
        CompoundTag t = SkillAPI.getSkillsFrom(p).getSkill(inst.getSkill()).orElseThrow().getTag();
        return t == null ? new CompoundTag() : t.copy();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void scrollingAScalingSkillChangesItsStoredOutput(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        ManasSkillInstance fighter = WheelTestKit.learn(p, WheelTensuraGameTests.id("fighter"));
        TensuraStorages.getAbilityFrom(p).setAbilitySlot(0, 0, fighter.getSkill(), 0);
        helper.assertTrue(SkillScroll.declares(fighter.getSkill()), "Fighter is not detected as a skill with an output");
        helper.assertTrue(fighter.canScroll(p, 0), "Fighter cannot scroll for this player");
        receive(p, SkillScroll.packet(fighter.getSkillId(), 0, 1));
        float first = tag(p, fighter).getFloat("scale");
        helper.assertTrue(first > 0, "one notch up left Fighter's scale at " + first);
        receive(p, SkillScroll.packet(fighter.getSkillId(), 0, 1));
        float second = tag(p, fighter).getFloat("scale");
        helper.assertTrue(second != first, "a second notch did not move Fighter's scale (" + first + ")");
        String label = SkillScroll.label(SkillAPI.getSkillsFrom(p).getSkill(fighter.getSkill()).orElseThrow());
        helper.assertTrue(label != null && !label.isEmpty(), "the slot shows nothing for Fighter");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aSkillWithoutOutputIsLeftAlone(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        ManasSkillInstance corrosion = WheelTestKit.learn(p, WheelTensuraGameTests.id("corrosion"));
        TensuraStorages.getAbilityFrom(p).setAbilitySlot(0, 0, corrosion.getSkill(), 0);
        helper.assertTrue(!SkillScroll.declares(corrosion.getSkill()), "Corrosion is detected as a skill with an output");
        helper.assertTrue(SkillScroll.label(corrosion) == null, "the slot shows an output for Corrosion");
        CompoundTag before = tag(p, corrosion);
        receive(p, SkillScroll.packet(corrosion.getSkillId(), 0, 1));
        helper.assertTrue(before.equals(tag(p, corrosion)), "a scroll changed Corrosion's tag: " + before + " -> " + tag(p, corrosion));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aScalingSkillOutsideThePresetIsRefusedByTensura(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        ManasSkillInstance fighter = WheelTestKit.learn(p, WheelTensuraGameTests.id("fighter"));
        CompoundTag before = tag(p, fighter);
        receive(p, SkillScroll.packet(fighter.getSkillId(), 0, 1));
        helper.assertTrue(before.equals(tag(p, fighter)), "Tensura's preset check let an unslotted skill scroll: " + tag(p, fighter));
        helper.succeed();
    }
}

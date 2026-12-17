package net.ofatech.supernaturalbloodlines.compat.render;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.Arrays;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * The Infinity classes {@link GauntletOnBody} calls by name are in the pack's real jar, with the signatures it calls. {@code -PpackMods=<mods folder>} says
 * where the jars are and makes a missing one a failure; without it the owner's client instance is tried and a machine without it (CI) skips, as the
 * {@code PackScreensRealJarTest} does. Infinity is All Rights Reserved, so this reads signatures only and never decompiles or copies its code.
 */
class GauntletRealJarTest {
    private static final String DEFAULT = "C:\\Users\\caiom\\curseforge\\minecraft\\Instances\\OFA - Holy Packs (Client)\\mods";
    private static final String PREFIX = "infinity-stones-tensura-";

    private static File mods() {
        String given = System.getProperty("pack.mods");
        File dir = new File(given != null ? given : DEFAULT);
        if (Boolean.getBoolean("pack.mods.required")) {
            assertTrue(dir.isDirectory(), "-PpackMods points at " + dir + ", which is not a folder");
        } else {
            Assumptions.assumeTrue(dir.isDirectory(), "no pack mods folder here");
        }
        return dir;
    }

    private static ClassLoader loader() throws Exception {
        File[] hits = mods().listFiles((d, n) -> n.startsWith(PREFIX) && n.endsWith(".jar"));
        assertTrue(hits != null && hits.length == 1, "one jar named " + PREFIX + "*.jar in the mods folder: "
                + (hits == null ? "none" : Arrays.toString(hits)));
        return new URLClassLoader(new URL[] {hits[0].toURI().toURL()}, GauntletRealJarTest.class.getClassLoader());
    }

    @Test
    void theWornGauntletReaderHasTheMethodsWeCall() throws Exception {
        Class<?> worn = Class.forName("com.infinitystones.tensura.client.render.WornGauntlet", false, loader());
        Method wornStack = worn.getMethod("worn", net.minecraft.world.entity.player.Player.class);
        assertTrue(Modifier.isStatic(wornStack.getModifiers()), "WornGauntlet.worn is static");
        assertEquals(net.minecraft.world.item.ItemStack.class, wornStack.getReturnType());
        Method arm = worn.getMethod("arm", net.minecraft.world.entity.player.Player.class, net.minecraft.world.item.ItemStack.class);
        assertTrue(Modifier.isStatic(arm.getModifiers()), "WornGauntlet.arm is static");
        assertEquals(net.minecraft.world.entity.HumanoidArm.class, arm.getReturnType());
    }

    @Test
    void theGauntletRendererHasTheStaticRenderWeCall() throws Exception {
        Class<?> renderer = Class.forName("com.infinitystones.tensura.client.render.GauntletRenderer", false, loader());
        assertDoesNotThrow(() -> renderer.getMethod("render", com.mojang.blaze3d.vertex.PoseStack.class,
                net.minecraft.client.renderer.MultiBufferSource.class, int.class, int.class,
                net.minecraft.world.entity.player.Player.class, net.minecraft.world.item.ItemDisplayContext.class),
                "GauntletRenderer.render(pose, buffers, light, overlay, player, context) is the signature GauntletOnBody calls");
    }

    @Test
    void theBabyGauntletAndTheVeilHaveTheMethodsWeCall() throws Exception {
        ClassLoader l = loader();
        Class<?> worn = Class.forName("com.infinitystones.tensura.client.render.WornGauntlet", false, l);
        assertDoesNotThrow(() -> worn.getMethod("isAny", net.minecraft.world.item.ItemStack.class));
        assertDoesNotThrow(() -> worn.getMethod("isBaby", net.minecraft.world.item.ItemStack.class));
        Class<?> renderer = Class.forName("com.infinitystones.tensura.client.render.GauntletRenderer", false, l);
        assertDoesNotThrow(() -> renderer.getMethod("renderHolo", net.minecraft.world.item.ItemStack.class, com.mojang.blaze3d.vertex.PoseStack.class,
                net.minecraft.client.renderer.MultiBufferSource.class, int.class, int.class,
                net.minecraft.world.entity.player.Player.class, net.minecraft.world.item.ItemDisplayContext.class));
        Class<?> pose = Class.forName("com.infinitystones.tensura.client.render.BodyPoseClient", false, l);
        assertEquals(boolean.class, pose.getMethod("veiled", int.class).getReturnType());
    }

    @Test
    void infinitysFirstPersonGauntletIsARenderHandHookOfItsOwn() throws Exception {
        // GauntletHands.hand(RenderHandEvent) draws the gauntlet item in the first person itself; our arm is a RenderArmEvent, so the two never meet
        Class<?> hands = Class.forName("com.infinitystones.tensura.client.render.GauntletHands", false, loader());
        assertTrue(Modifier.isStatic(hands.getMethod("hand", net.neoforged.neoforge.client.event.RenderHandEvent.class).getModifiers()));
    }

    @Test
    void theGauntletLayerIsAPlayerRendererLayerSoItNeverRunsForABody() throws Exception {
        // GauntletLayer is a RenderLayer on the player renderer: a body drawn in a player's place never reaches it, which is why we draw it ourselves
        Class<?> layer = Class.forName("com.infinitystones.tensura.client.render.GauntletLayer", false, loader());
        assertTrue(net.minecraft.client.renderer.entity.layers.RenderLayer.class.isAssignableFrom(layer),
                "GauntletLayer is a RenderLayer, so it runs on the player renderer and not on a body drawn instead of the player");
        assertNotNull(layer.getConstructor(net.minecraft.client.renderer.entity.RenderLayerParent.class),
                "GauntletLayer takes the player renderer's parent, confirming it is a player-renderer layer");
    }
}
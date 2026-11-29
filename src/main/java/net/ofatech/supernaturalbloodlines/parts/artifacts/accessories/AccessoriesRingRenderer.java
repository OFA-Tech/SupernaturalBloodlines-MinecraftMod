package net.ofatech.supernaturalbloodlines.parts.artifacts.accessories;

import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;
import net.ofatech.supernaturalbloodlines.parts.artifacts.RingPose;

/** Reflection-based ring renderer for Accessories. Implements AccessoryRenderer via proxy to avoid compile-time coupling. */
public final class AccessoriesRingRenderer {
    private static final Class<?> RENDERER_CLASS;
    private static final Class<?> REGISTRY_CLASS;
    private static final Method REGISTER_METHOD;
    private static final Class<?> SLOT_REF_CLASS;
    private static final Method SLOT_NAME_METHOD;

    static {
        try {
            RENDERER_CLASS = Class.forName("io.wispforest.accessories.api.client.AccessoryRenderer");
            REGISTRY_CLASS = Class.forName("io.wispforest.accessories.api.client.AccessoriesRendererRegistry");
            REGISTER_METHOD = REGISTRY_CLASS.getMethod("registerRenderer", net.minecraft.world.item.Item.class, java.util.function.Supplier.class);
            SLOT_REF_CLASS = Class.forName("io.wispforest.accessories.api.slot.SlotReference");
        } catch (ClassNotFoundException | NoSuchMethodException e) {
            throw new RuntimeException("Failed to initialize Accessories renderer reflection", e);
        }
        // SlotReference.name() may not exist in all Accessories versions; fall back to right arm
        Method nameMethod = null;
        try {
            nameMethod = SLOT_REF_CLASS.getMethod("name");
        } catch (NoSuchMethodException ignored) {
            // older or different Accessories API — default to right arm
        }
        SLOT_NAME_METHOD = nameMethod;
    }

    private AccessoriesRingRenderer() {}

    private static ModelResourceLocation model(String ring, boolean slim, boolean left) {
        return ModelResourceLocation.standalone(
                ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, RingPose.modelFile(ring, slim, left)));
    }

    public static void registerModels(ModelEvent.RegisterAdditional event) {
        for (String ring : RingPose.RINGS) {
            for (int variant = 0; variant < 4; variant++) {
                event.register(model(ring, (variant & 1) != 0, (variant & 2) != 0));
            }
        }
    }

    @SuppressWarnings("unchecked")
    public static void register() {
        try {
            Object sunProxy = java.lang.reflect.Proxy.newProxyInstance(
                    RENDERER_CLASS.getClassLoader(),
                    new Class<?>[]{RENDERER_CLASS},
                    new RingRenderHandler("sun_ring"));
            REGISTER_METHOD.invoke(null, ArtifactItems.SUN_RING.get(), (java.util.function.Supplier<Object>) () -> sunProxy);

            if (ArtifactItems.MOON_RING != null) {
                Object moonProxy = java.lang.reflect.Proxy.newProxyInstance(
                        RENDERER_CLASS.getClassLoader(),
                        new Class<?>[]{RENDERER_CLASS},
                        new RingRenderHandler("moon_ring"));
                REGISTER_METHOD.invoke(null, ArtifactItems.MOON_RING.get(), (java.util.function.Supplier<Object>) () -> moonProxy);
            }

            Object resProxy = java.lang.reflect.Proxy.newProxyInstance(
                    RENDERER_CLASS.getClassLoader(),
                    new Class<?>[]{RENDERER_CLASS},
                    new RingRenderHandler("resurrection_ring"));
            REGISTER_METHOD.invoke(null, ArtifactItems.RESURRECTION_RING.get(), (java.util.function.Supplier<Object>) () -> resProxy);
        } catch (Exception e) {
            SupernaturalBloodlines.LOGGER.error("Failed to register Accessories ring renderers", e);
        }
    }

    private static class RingRenderHandler implements java.lang.reflect.InvocationHandler {
        private final String ring;

        RingRenderHandler(String ring) {
            this.ring = ring;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            if ("render".equals(method.getName()) && args != null && args.length == 12) {
                renderRing((ItemStack) args[0], args[1], (PoseStack) args[2],
                        (EntityModel<?>) args[3], (MultiBufferSource) args[4],
                        (int) args[5], (LivingEntity) args[6]);
                return null;
            }
            if ("shouldRenderInFirstPerson".equals(method.getName())) {
                return true;
            }
            if (method.isDefault()) {
                return java.lang.invoke.MethodHandles.lookup()
                        .unreflectSpecial(method, RENDERER_CLASS)
                        .bindTo(proxy)
                        .invokeWithArguments(args);
            }
            return null;
        }

        private void renderRing(ItemStack stack, Object slotRef, PoseStack poses,
                                EntityModel<?> entityModel, MultiBufferSource buffers,
                                int light, LivingEntity entity) {
            if (!(entity instanceof AbstractClientPlayer player) || entity.isInvisible() || entity.isSpectator()) {
                return;
            }
            if (!(entityModel instanceof PlayerModel<?> playerModel)) {
                return;
            }
            boolean left;
            try {
                String name = (String) SLOT_NAME_METHOD.invoke(slotRef);
                left = "left".equals(name);
            } catch (Exception e) {
                left = false;
            }
            ModelPart arm = left ? playerModel.leftArm : playerModel.rightArm;
            if (!arm.visible) {
                return;
            }
            boolean slim = player.getSkin().model() == PlayerSkin.Model.SLIM;
            BakedModel baked = Minecraft.getInstance().getModelManager().getModel(model(ring, slim, left));
            poses.pushPose();
            arm.translateAndRotate(poses);
            poses.translate(RingPose.offsetX(slim, left) / 16f, RingPose.Y / 16f, 0f);
            poses.mulPose(Axis.XP.rotationDegrees(180f));
            poses.translate(-0.5f, -0.5f, -0.5f);
            Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(
                    poses.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()),
                    null, baked, 1f, 1f, 1f, light,
                    net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
            poses.popPose();
        }
    }
}
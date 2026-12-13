package net.ofatech.supernaturalbloodlines.parts.artifacts.accessories;

import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;
import net.ofatech.supernaturalbloodlines.parts.artifacts.RingPose;
import net.ofatech.supernaturalbloodlines.parts.artifacts.client.FirstPersonRings;
import net.ofatech.supernaturalbloodlines.parts.artifacts.client.RingDraw;

/**
 * Draws the rings from an Accessories ring slot, by reflection so Accessories is never linked. Call it only behind {@code isLoaded("accessories")}. The
 * third person goes through a proxy of {@code AccessoryRenderer} (Accessories' own layer already skips a ring whose toggle is off); the first person
 * is {@link FirstPersonRings}, so the proxy says it does not draw there.
 */
public final class AccessoriesRingRenderer {
    private AccessoriesRingRenderer() {
    }

    /** Registers a renderer proxy for each ring item. A build of Accessories without the API logs once and draws nothing. */
    public static void register() {
        try {
            Class<?> renderer = Class.forName("io.wispforest.accessories.api.client.AccessoryRenderer");
            Method add = Class.forName("io.wispforest.accessories.api.client.AccessoriesRendererRegistry")
                    .getMethod("registerRenderer", Item.class, Supplier.class);
            Handles handles = Handles.resolve();
            for (var list : List.of(RingPose.RINGS, RingPose.BRACELETS, RingPose.NECKLACES)) {
                for (String piece : list) {
                    // the Moon pieces are not registered without Werewolves
                    Optional<Item> item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, piece));
                    if (item.isPresent()) {
                        Object proxy = Proxy.newProxyInstance(renderer.getClassLoader(), new Class<?>[] {renderer}, new RingRenderHandler(piece, handles));
                        add.invoke(null, item.get(), (Supplier<Object>) () -> proxy);
                    }
                }
            }
            FirstPersonRings.register(new Rings(handles));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            SupernaturalBloodlines.LOGGER.error("Failed to register Accessories ring renderers", e);
        }
    }

    /** The Accessories methods this renderer calls, found once. */
    private record Handles(Method slot, Method entity, Method capability, Method containers, Method accessories, Method cosmetics, Method shouldRender) {
        static Handles resolve() throws ReflectiveOperationException {
            Class<?> reference = Class.forName("io.wispforest.accessories.api.slot.SlotReference");
            Class<?> cap = Class.forName("io.wispforest.accessories.api.AccessoriesCapability");
            Class<?> container = Class.forName("io.wispforest.accessories.api.AccessoriesContainer");
            return new Handles(reference.getMethod("slot"), reference.getMethod("entity"), cap.getMethod("get", LivingEntity.class),
                    cap.getMethod("getContainers"), container.getMethod("getAccessories"), container.getMethod("getCosmeticAccessories"),
                    container.getMethod("shouldRender", int.class));
        }
    }

    /** First person: the ring and wrist slots of the wearer, each slot's toggle and cosmetic stack read the way Accessories' own layer reads them. */
    private record Rings(Handles h) implements FirstPersonRings.Source {
        @Override
        public Optional<ItemStack> shown(LivingEntity wearer, boolean left) {
            return shownIn(wearer, left, "ring", RingDraw::ringOf);
        }

        @Override
        public Optional<ItemStack> bracelet(LivingEntity wearer, boolean left) {
            return shownIn(wearer, left, "wrist", RingDraw::braceletOf);
        }

        private Optional<ItemStack> shownIn(LivingEntity wearer, boolean left, String slotName, java.util.function.Function<ItemStack, String> kind) {
            try {
                Object cap = h.capability().invoke(null, wearer);
                if (cap == null) {
                    return Optional.empty();
                }
                Object container = ((Map<?, ?>) h.containers().invoke(cap)).get(slotName);
                if (container == null) {
                    return Optional.empty();
                }
                Container real = (Container) h.accessories().invoke(container);
                Container cosmetic = (Container) h.cosmetics().invoke(container);
                Map<Integer, ItemStack> drawn = new HashMap<>();
                for (int i = 0; i < real.getContainerSize(); i++) {
                    ItemStack dressed = i < cosmetic.getContainerSize() ? cosmetic.getItem(i) : ItemStack.EMPTY;
                    boolean on = (boolean) h.shouldRender().invoke(container, i);
                    ItemStack stack = switch (RingPose.show(dressed.isEmpty(), on, true)) {
                        case NONE -> ItemStack.EMPTY;
                        case REAL -> real.getItem(i);
                        case COSMETIC -> dressed;
                    };
                    if (kind.apply(stack) != null) {
                        drawn.put(i, stack);
                    }
                }
                int index = RingPose.drawnIndex(List.copyOf(drawn.keySet()), left);
                return index < 0 ? Optional.empty() : Optional.of(drawn.get(index));
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                return Optional.empty();
            }
        }
    }

    private record RingRenderHandler(String ring, Handles h) implements InvocationHandler {
        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            switch (method.getName()) {
                case "render" -> {
                    if (args != null && args.length == 12) {
                        renderRing(args);
                    }
                    return null;
                }
                case "shouldRenderInFirstPerson" -> {
                    return false;
                }
                case "hashCode" -> {
                    return System.identityHashCode(proxy);
                }
                case "equals" -> {
                    return proxy == args[0];
                }
                case "toString" -> {
                    return "SupernaturalBloodlines ring renderer " + ring;
                }
                default -> {
                    return method.isDefault() ? InvocationHandler.invokeDefault(proxy, method, args) : null;
                }
            }
        }

        private void renderRing(Object[] args) {
            // render(ItemStack, SlotReference, PoseStack, EntityModel, MultiBufferSource, light, six floats)
            ItemStack stack = (ItemStack) args[0];
            Object slotRef = args[1];
            PoseStack poses = (PoseStack) args[2];
            MultiBufferSource buffers = (MultiBufferSource) args[4];
            int light = (int) args[5];
            try {
                if (!(h.entity().invoke(slotRef) instanceof AbstractClientPlayer player) || player.isInvisible() || player.isSpectator()
                        || !(args[3] instanceof PlayerModel<?> model)) {
                    return;
                }
                if (RingDraw.necklaceOf(stack) != null) {
                    if (model.body.visible) {
                        RingDraw.drawNecklace(poses, buffers, light, stack, model.body);
                    }
                    return;
                }
                boolean left = RingPose.left((int) h.slot().invoke(slotRef));
                ModelPart arm = left ? model.leftArm : model.rightArm;
                if (arm.visible) {
                    boolean slim = player.getSkin().model() == PlayerSkin.Model.SLIM;
                    RingDraw.draw(poses, buffers, light, stack, slim, left, arm);
                    RingDraw.drawBracelet(poses, buffers, light, stack, slim, left, arm);
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                throw new IllegalStateException("ring render failed", e);
            }
        }
    }
}

package net.ofatech.supernaturalbloodlines.parts.species.npc;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.bloodline.HybridSkins;

/**
 * The Hybrid mob's look: the player model in a Werewolves human or Vampirism vampire skin (named, not copied; R550), with glowing gold eyes of our own on top.
 * A skin whose picture is missing (the mod changed its files) falls back to the placeholder boss skin.
 */
public final class HybridMobClient {
    private static final ResourceLocation FALLBACK = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "textures/entity/boss/peter_hale.png");
    private static final ResourceLocation EYES = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, HybridSkins.EYES_PATH);
    private static final Map<Integer, ResourceLocation> RESOLVED = new ConcurrentHashMap<>();

    private HybridMobClient() {
    }

    /** The picture to draw for a variant: the mod's own when it is there, else the fallback. Remembered until the resources reload. */
    static ResourceLocation textureOf(int variant) {
        String path = HybridSkins.path(variant);
        if (path == null) {
            return FALLBACK;
        }
        return RESOLVED.computeIfAbsent(variant, v -> {
            ResourceLocation rl = ResourceLocation.parse(path);
            return Minecraft.getInstance().getResourceManager().getResource(rl).isPresent() ? rl : FALLBACK;
        });
    }

    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(HybridMobs.HYBRID_MOB.get(), HybridRenderer::new);
        event.registerEntityRenderer(HybridMobs.WEREWOLF_VILLAGER.get(), WerewolfVillagerRenderer::new);
        event.registerEntityRenderer(HybridMobs.WEREWOLF_WANDERING_TRADER.get(), WerewolfTraderRenderer::new);
    }

    public static void clearOnReload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) manager -> RESOLVED.clear());
    }

    private static final class HybridRenderer extends HumanoidMobRenderer<HybridMob, PlayerModel<HybridMob>> {
        HybridRenderer(EntityRendererProvider.Context context) {
            super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
            addLayer(new EyesLayer<HybridMob, PlayerModel<HybridMob>>(this) {
                @Override
                public RenderType renderType() {
                    return RenderType.eyes(EYES);
                }
            });
        }

        @Override
        public ResourceLocation getTextureLocation(HybridMob mob) {
            return textureOf(mob.skin());
        }
    }

    private static final ResourceLocation WOLF_EYES = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "textures/entity/werewolf_villager_eyes.png");

    /** A werewolf wandering trader: Minecraft's trader with the same glowing yellow eyes (the trader's head uses the villager's texture layout). */
    private static final class WerewolfTraderRenderer extends net.minecraft.client.renderer.entity.WanderingTraderRenderer {
        WerewolfTraderRenderer(EntityRendererProvider.Context context) {
            super(context);
            addLayer(new EyesLayer<net.minecraft.world.entity.npc.WanderingTrader, net.minecraft.client.model.VillagerModel<net.minecraft.world.entity.npc.WanderingTrader>>(this) {
                @Override
                public RenderType renderType() {
                    return RenderType.eyes(WOLF_EYES);
                }
            });
        }
    }

    /** A werewolf villager is drawn as a villager (profession and all), with glowing yellow eyes on top where Vampirism's vampire villager has red ones. */
    private static final class WerewolfVillagerRenderer extends net.minecraft.client.renderer.entity.VillagerRenderer {
        WerewolfVillagerRenderer(EntityRendererProvider.Context context) {
            super(context);
            addLayer(new EyesLayer<net.minecraft.world.entity.npc.Villager, net.minecraft.client.model.VillagerModel<net.minecraft.world.entity.npc.Villager>>(this) {
                @Override
                public RenderType renderType() {
                    return RenderType.eyes(WOLF_EYES);
                }
            });
        }
    }
}

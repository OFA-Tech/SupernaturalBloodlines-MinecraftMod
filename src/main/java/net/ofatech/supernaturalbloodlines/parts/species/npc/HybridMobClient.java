package net.ofatech.supernaturalbloodlines.parts.species.npc;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/** The Hybrid mob's look: the player model in a placeholder skin (an existing boss skin; the owner approves real art later). */
public final class HybridMobClient {
    private static final ResourceLocation SKIN = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "textures/entity/boss/peter_hale.png");

    private HybridMobClient() {
    }

    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(HybridMobs.HYBRID_MOB.get(), context -> new HumanoidMobRenderer<HybridMob, PlayerModel<HybridMob>>(
                context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F) {
            @Override
            public ResourceLocation getTextureLocation(HybridMob mob) {
                return SKIN;
            }
        });
    }
}

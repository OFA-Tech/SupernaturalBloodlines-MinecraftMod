package net.ofatech.supernaturalbloodlines.parts.bosses.client;

import com.mojang.blaze3d.vertex.PoseStack;
import de.teamlapen.werewolves.client.core.ModModelRender;
import de.teamlapen.werewolves.client.model.WerewolfEarsModel;
import java.util.List;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.ofatech.supernaturalbloodlines.parts.bosses.item.MemoryReading;
import net.ofatech.supernaturalbloodlines.shared.appearance.WolfLook;

/**
 * The Memory Claws drawn on a werewolf-like in Werewolves' human form who wears them: Werewolves' own human-form claws (its ears-and-claws model, the claws only), in the
 * player's human-form skin. Nothing is drawn in another form or for anyone else. Links Werewolves: added only when it is loaded.
 */
public final class MemoryClawsLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private final WerewolfEarsModel<AbstractClientPlayer> claws;

    private MemoryClawsLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, WerewolfEarsModel<AbstractClientPlayer> claws) {
        super(parent);
        this.claws = claws;
        // only the claws: the ears and the rest of the body stay the player's own
        claws.head.visible = false;
        claws.hat.visible = false;
        claws.body.visible = false;
        claws.leftLeg.visible = false;
        claws.rightLeg.visible = false;
    }

    @SuppressWarnings("unchecked")
    public static void addLayers(EntityRenderersEvent.AddLayers e) {
        for (PlayerSkin.Model skin : e.getSkins()) {
            if (e.getSkin(skin) instanceof PlayerRenderer renderer) {
                boolean slim = skin == PlayerSkin.Model.SLIM;
                var model = new WerewolfEarsModel<AbstractClientPlayer>(e.getEntityModels().bakeLayer(slim ? ModModelRender.EARS_CLAWS_SLIM : ModModelRender.EARS_CLAWS));
                renderer.addLayer(new MemoryClawsLayer((RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>) (Object) renderer, model));
            }
        }
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buffers, int light, AbstractClientPlayer p, float limbSwing, float limbSwingAmount, float partialTick, float age, float yaw,
            float pitch) {
        if (p.isInvisible() || !MemoryReading.werewolfLike(p) || !MemoryReading.humanForm(p) || !MemoryReading.wears(p)) {
            return;
        }
        List<ResourceLocation> skins = WerewolfEarsModel.getHumanTextures();
        if (skins.isEmpty()) {
            return;
        }
        int type = WolfLook.read(p, "HUMAN").map(w -> w.skin()).orElse(0);
        getParentModel().copyPropertiesTo(claws);
        claws.renderToBuffer(ps, buffers.getBuffer(RenderType.entityCutoutNoCull(skins.get(Math.floorMod(type, skins.size())))), light, OverlayTexture.NO_OVERLAY, -1);
    }
}

package net.ofatech.supernaturalbloodlines.parts.enchantedtensura.client;

import io.github.manasmods.tensura.client.entity.monster.SylphideRenderer;
import io.github.manasmods.tensura.client.entity.monster.UndineRenderer;
import java.util.OptionalInt;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.spirit.DarknessSpiritEntity;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.spirit.LightSpiritEntity;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.spirit.SpiritEntities;
import net.ofatech.supernaturalbloodlines.shared.hub.HubHooks;

/** Client side of the Rite of Elemental Communion: the two recoloured spirits and the contracts the hub's grid shows. Touched on the client only. */
public final class SpiritClient {
    private static volatile int mask;

    private SpiritClient() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(SpiritEntities.LIGHT_SPIRIT.get(), ctx -> new LightRenderer(ctx));
            e.registerEntityRenderer(SpiritEntities.DARKNESS_SPIRIT.get(), ctx -> new DarknessRenderer(ctx));
        });
        HubHooks.setContracts(() -> OptionalInt.of(mask));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> mask = 0);
    }

    public static void setMask(int m) {
        mask = m;
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "textures/entity/" + name + ".png");
    }

    /** Sylphide's model with the Light Spirit's own texture. */
    private static final class LightRenderer extends SylphideRenderer<LightSpiritEntity> {
        private static final ResourceLocation TEXTURE = texture("light_spirit");

        LightRenderer(EntityRendererProvider.Context ctx) {
            super(ctx);
        }

        @Override
        public ResourceLocation getTextureLocation(LightSpiritEntity entity) {
            return TEXTURE;
        }
    }

    /** Undine's model with the Darkness Spirit's own texture. */
    private static final class DarknessRenderer extends UndineRenderer<DarknessSpiritEntity> {
        private static final ResourceLocation TEXTURE = texture("darkness_spirit");

        DarknessRenderer(EntityRendererProvider.Context ctx) {
            super(ctx);
        }

        @Override
        public ResourceLocation getTextureLocation(DarknessSpiritEntity entity) {
            return TEXTURE;
        }
    }
}

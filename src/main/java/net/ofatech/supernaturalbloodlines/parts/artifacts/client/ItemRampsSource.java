package net.ofatech.supernaturalbloodlines.parts.artifacts.client;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.util.Map;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.FastColor;
import net.neoforged.neoforge.client.event.RegisterSpriteSourceTypesEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.ItemRamps;
import net.ofatech.supernaturalbloodlines.core.raceform.PartRamps;

public record ItemRampsSource(ResourceLocation file) implements SpriteSource {
    private static final SpriteSourceType TYPE = new SpriteSourceType(
            ResourceLocation.CODEC.fieldOf("file").xmap(ItemRampsSource::new, ItemRampsSource::file));

    public static void register(RegisterSpriteSourceTypesEvent event) {
        event.register(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "item_ramps"), TYPE);
    }

    @Override public SpriteSourceType type() {
        return TYPE;
    }

    @Override public void run(ResourceManager resources, Output output) {
        try (var reader = resources.openAsReader(file)) {
            var ramps = ItemRamps.parse(JsonParser.parseReader(reader).getAsJsonObject());
            for (var entry : ramps.textures().entrySet()) {
                try {
                    var id = file.withPath(entry.getKey());
                    var png = resources.getResourceOrThrow(TEXTURE_ID_CONVERTER.idToFile(id));
                    add(output, id, png, entry.getValue());
                    ramps.variants().getOrDefault(entry.getKey(), Map.of()).forEach((suffix, lookup) -> {
                        var variant = id.withSuffix("_" + suffix);
                        add(output, variant, resources.getResource(TEXTURE_ID_CONVERTER.idToFile(variant)).orElse(png), lookup);
                    });
                } catch (IOException | RuntimeException e) {
                    SupernaturalBloodlines.LOGGER.warn("Skipping item texture {}", entry.getKey(), e);
                }
            }
        } catch (IOException | RuntimeException e) {
            SupernaturalBloodlines.LOGGER.warn("Could not load item ramps {}", file, e);
        }
    }

    private static void add(Output output, ResourceLocation id, Resource png, int[] lookup) {
        if (ItemRamps.forPack(png.sourcePackId(), lookup) == null) {
            output.add(id, png);
            return;
        }
        output.add(id, loader -> loader.loadSprite(id, png, (name, size, image, metadata) -> {
            image.applyToAllPixels(abgr -> FastColor.ABGR32.fromArgb32(
                    PartRamps.decode(FastColor.ABGR32.fromArgb32(abgr), lookup)));
            return new SpriteContents(name, size, image, metadata);
        }));
    }
}

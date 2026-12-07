package net.ofatech.supernaturalbloodlines.compat.riteitems;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * Loads {@code data/<ns>/rite_item_tags/*.json} on every data reload into {@link RiteItemTable}. NeoForge does not apply {@code neoforge:conditions} to a plain
 * reload listener, so each file's conditions are read here: a file whose mod is off adds nothing. Files are applied in path order.
 */
@EventBusSubscriber(modid = SupernaturalBloodlines.MODID)
public final class RiteItemTagLoader extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().create();
    private static final String CONDITIONS = "neoforge:conditions";

    private final ICondition.IContext context;

    RiteItemTagLoader(ICondition.IContext context) {
        super(GSON, "rite_item_tags");
        this.context = context;
    }

    @SubscribeEvent
    public static void onReload(AddReloadListenerEvent e) {
        e.addListener(new RiteItemTagLoader(e.getConditionContext()));
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        List<RiteItemTable.Source> sources = new ArrayList<>();
        new TreeMap<>(files).forEach((id, json) -> {
            if (json instanceof JsonObject obj && conditionsHold(id, obj)) {
                sources.add(new RiteItemTable.Source(id.toString(), GSON.toJson(obj)));
            } else if (!(json instanceof JsonObject)) {
                SupernaturalBloodlines.LOGGER.warn("Rite item tags: {} skipped, it is not a JSON object", id);
            }
        });
        RiteItemTable table = RiteItemTable.parse(sources);
        table.problems().forEach(p -> SupernaturalBloodlines.LOGGER.warn("Rite item tags: {}", p));
        RiteItemTable.set(table);
        SupernaturalBloodlines.LOGGER.info("Rite item tags: {} files, {} items fillable through a tag", sources.size(), table.size());
    }

    private boolean conditionsHold(ResourceLocation id, JsonObject obj) {
        if (!obj.has(CONDITIONS)) {
            return true;
        }
        try {
            return ICondition.LIST_CODEC.parse(JsonOps.INSTANCE, obj.get(CONDITIONS)).getOrThrow().stream().allMatch(c -> c.test(context));
        } catch (RuntimeException e) {
            SupernaturalBloodlines.LOGGER.warn("Rite item tags: {} skipped, its conditions do not parse ({})", id, e.getMessage());
            return false;
        }
    }
}

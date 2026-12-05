package net.ofatech.supernaturalbloodlines.parts.copiedabilities;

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
import net.neoforged.neoforge.common.conditions.ICondition;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.copied.AbilityTable;

/**
 * Loads {@code data/<ns>/copied_abilities/*.json} on every data reload into {@link AbilityTables}. NeoForge does not apply {@code neoforge:conditions} to a
 * plain reload listener, so each file's conditions are read here: a file whose mod or part is off adds nothing. Files apply in path order.
 */
public final class AbilityLoader extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().create();
    private static final String CONDITIONS = "neoforge:conditions";

    private final ICondition.IContext context;

    public AbilityLoader(ICondition.IContext context) {
        super(GSON, "copied_abilities");
        this.context = context;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        AbilityTable table = load(files, context, p -> SupernaturalBloodlines.LOGGER.warn("Copied abilities: {}", p));
        table.problems().forEach(p -> SupernaturalBloodlines.LOGGER.warn("Copied abilities: {}", p));
        AbilityTables.set(table);
        SupernaturalBloodlines.LOGGER.info("Copied abilities: {} files, {} creature types", files.size(), table.size());
    }

    /** The table these files give, in path order, leaving out a file whose conditions do not hold. */
    public static AbilityTable load(Map<ResourceLocation, JsonElement> files, ICondition.IContext context, java.util.function.Consumer<String> warn) {
        List<AbilityTable.Source> sources = new ArrayList<>();
        new TreeMap<>(files).forEach((id, json) -> {
            if (json instanceof JsonObject obj && conditionsHold(context, id, obj, warn)) {
                sources.add(new AbilityTable.Source(id.toString(), GSON.toJson(obj)));
            }
        });
        return AbilityTable.parse(sources);
    }

    private static boolean conditionsHold(ICondition.IContext context, ResourceLocation id, JsonObject obj, java.util.function.Consumer<String> warn) {
        if (!obj.has(CONDITIONS)) {
            return true;
        }
        try {
            return ICondition.LIST_CODEC.parse(JsonOps.INSTANCE, obj.get(CONDITIONS)).getOrThrow().stream().allMatch(c -> c.test(context));
        } catch (RuntimeException e) {
            warn.accept(id + " skipped, its conditions do not parse (" + e.getMessage() + ")");
            return false;
        }
    }
}

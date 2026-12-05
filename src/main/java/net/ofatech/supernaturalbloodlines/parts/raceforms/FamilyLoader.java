package net.ofatech.supernaturalbloodlines.parts.raceforms;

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
import net.ofatech.supernaturalbloodlines.core.raceform.FamilyTable;

/**
 * Loads {@code data/<ns>/race_forms/*.json} on every data reload into {@link FamilyTables}. NeoForge does not apply
 * {@code neoforge:conditions} to a plain reload listener, so each file's conditions are read here: a file whose mod or part is
 * off adds nothing. {@code fallback.json} is the pattern list; every other file is a source, applied in path order.
 */
public final class FamilyLoader extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().create();
    private static final String CONDITIONS = "neoforge:conditions";

    private final ICondition.IContext context;

    public FamilyLoader(ICondition.IContext context) {
        super(GSON, "race_forms");
        this.context = context;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        List<FamilyTable.Source> sources = new ArrayList<>();
        StringBuilder fallback = new StringBuilder();
        new TreeMap<>(files).forEach((id, json) -> {
            if (!(json instanceof JsonObject obj) || !conditionsHold(id, obj)) {
                return;
            }
            if (id.getPath().equals("fallback")) {
                fallback.setLength(0);
                fallback.append(GSON.toJson(obj));
            } else {
                sources.add(new FamilyTable.Source(id.toString(), GSON.toJson(obj)));
            }
        });
        FamilyTable table = FamilyTable.parse(sources, fallback.length() == 0 ? "{}" : fallback.toString());
        table.problems().forEach(p -> SupernaturalBloodlines.LOGGER.warn("Race forms: {}", p));
        FamilyTables.set(table);
        SupernaturalBloodlines.LOGGER.info("Race forms: {} files, {} races with a family", sources.size(), table.rowFamilies().size());
    }

    private boolean conditionsHold(ResourceLocation id, JsonObject obj) {
        if (!obj.has(CONDITIONS)) {
            return true;
        }
        try {
            return ICondition.LIST_CODEC.parse(JsonOps.INSTANCE, obj.get(CONDITIONS)).getOrThrow().stream().allMatch(c -> c.test(context));
        } catch (RuntimeException e) {
            SupernaturalBloodlines.LOGGER.warn("Race forms: {} skipped, its conditions do not parse ({})", id, e.getMessage());
            return false;
        }
    }
}

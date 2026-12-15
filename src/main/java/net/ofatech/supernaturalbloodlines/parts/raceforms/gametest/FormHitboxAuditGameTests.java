package net.ofatech.supernaturalbloodlines.parts.raceforms.gametest;

import io.github.manasmods.manascore.race.api.RaceAPI;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.FamilyTable;
import net.ofatech.supernaturalbloodlines.core.raceform.Geometry;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FamilyTables;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FormService;
import net.ofatech.supernaturalbloodlines.parts.raceforms.RaceFormsConfig;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets;

/**
 * The hitbox audit (docs/compat/form-hitbox-audit.md): for every race of a family drawn as a body, Tensura's box (the form system off), the true-form box, and the
 * size of what is drawn (the creature copy's own box at the look's scale, or our body's cubes). Written to form-hitbox-audit.tsv in the game dir; asserts nothing.
 */
@PrefixGameTestTemplate(false)
public final class FormHitboxAuditGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private FormHitboxAuditGameTests() {
    }

    private static String read(String path) throws IOException {
        try (InputStream in = FormHitboxAuditGameTests.class.getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static String f(float v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }

    @GameTest(template = "empty", templateNamespace = NS, timeoutTicks = 600)
    public static void writeTheHitboxAudit(GameTestHelper helper) throws IOException {
        LookAssets.Looks looks = LookAssets.parse(read("/assets/supernaturalbloodlines/race_forms/looks.json"));
        List<String> rows = new ArrayList<>();
        rows.add("race\tfamily\tdims\ttensuraScale\tplainW\tplainH\tplainEye\ttrueW\ttrueH\ttrueEye\tdrawnBy\tdrawnW\tdrawnD\tdrawnH\tkept");
        for (Map.Entry<String, String> row : FamilyTables.current().rowFamilies().entrySet()) {
            String race = row.getKey();
            if (RaceAPI.getRaceRegistry().get(ResourceLocation.parse(race)) == null) {
                continue;
            }
            Optional<FamilyTable.Resolved> found = FamilyTables.current().resolve(race);
            if (found.isEmpty() || found.get().family().unchanged()) {
                continue;
            }
            LookAssets.LookSpec spec = looks.families().get(row.getValue());
            if (spec == null) {
                continue;
            }
            LookAssets.RaceLook look = spec.of(race);
            float[] plain;
            float scale;
            RaceFormsConfig.override("enabled", false);
            try {
                ServerPlayer p = TestPlayers.create(helper);
                RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse(race), false);
                FormService.refresh(p);
                p.refreshDimensions();
                plain = new float[] {p.getBbWidth(), p.getBbHeight(), p.getEyeHeight()};
                scale = p.getScale();
            } finally {
                RaceFormsConfig.override("enabled", null);
            }
            ServerPlayer p = TestPlayers.create(helper);
            RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse(race), false);
            FormService.refresh(p);
            FormService.forceTrue(p, "audit");
            p.refreshDimensions();
            float bodyScale = look.scale() * FormService.view(p).bodyScale();
            String by = "pieces";
            float[] drawn = {0, 0, 0};
            Optional<ResourceLocation> creature = look.pick(BuiltInRegistries.ENTITY_TYPE::containsKey);
            if (look.model().isPresent()) {
                String json = read("/assets/supernaturalbloodlines/race_forms/geo/models/" + look.model().get() + ".json");
                if (json != null) {
                    Geometry g = Geometry.parse(json);
                    float[] b = g.bounds();
                    float k = g.scale() * bodyScale / 16f;
                    drawn = new float[] {(b[1] - b[0]) * k, (b[5] - b[4]) * k, (24f - b[2]) * k};
                    by = "model:" + look.model().get();
                }
            } else if (creature.isPresent()) {
                var e = BuiltInRegistries.ENTITY_TYPE.get(creature.get()).getDimensions();
                drawn = new float[] {e.width() * bodyScale, e.width() * bodyScale, e.height() * bodyScale};
                by = "creature:" + creature.get() + (bodyScale != 1f ? "*" + f(bodyScale) : "");
            }
            String dims = found.get().family().dims().map(d -> d.width() + "x" + d.height() + "/" + d.eye()).orElse("-");
            rows.add(String.join("\t", race, row.getValue(), dims, f(scale), f(plain[0]), f(plain[1]), f(plain[2]), f(p.getBbWidth()), f(p.getBbHeight()), f(p.getEyeHeight()),
                    by, f(drawn[0]), f(drawn[1]), f(drawn[2]), String.valueOf(RaceAPI.getRaceFrom(p).getRace().map(r -> r.getRaceId().toString().equals(race)).orElse(false))));
        }
        Files.writeString(Path.of("form-hitbox-audit.tsv"), String.join("\n", rows) + "\n", StandardCharsets.UTF_8);
        SupernaturalBloodlines.LOGGER.info("Form hitbox audit: {} races written to {}", rows.size() - 1, Path.of("form-hitbox-audit.tsv").toAbsolutePath());
        helper.succeed();
    }
}

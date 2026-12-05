package net.ofatech.supernaturalbloodlines.shared.hub.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicKey;
import net.ofatech.supernaturalbloodlines.shared.hub.profile.MimicryModel.Row;
import net.ofatech.supernaturalbloodlines.shared.hub.profile.MimicryModel.State;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicStatePayload;
import org.junit.jupiter.api.Test;

class MimicryModelTest {
    private static final List<String> FORMS = List.of("minecraft:bat", "minecraft:villager", "minecraft:villager#profession=minecraft:smith", "minecraft:zombie");

    private static MimicStatePayload state(boolean available, String current, String reason) {
        return new MimicStatePayload(available, Optional.ofNullable(current), current == null ? 0 : 6, 0, reason, false, FORMS);
    }

    private static String name(MimicKey k) {
        return MimicryModel.label(k, id -> id.getPath().substring(0, 1).toUpperCase() + id.getPath().substring(1));
    }

    @Test
    void nothingWhenNotAvailable() {
        assertTrue(MimicryModel.rows(state(false, null, "NO_SKILL"), "", 0, MimicryModel::plainName).isEmpty());
    }

    @Test
    void everyFormIsAvailableWhenTheServerSaysOk() {
        List<Row> rows = MimicryModel.rows(state(true, null, "OK"), "", 0, MimicryModel::plainName);
        assertEquals(4, rows.size());
        assertTrue(rows.stream().allMatch(r -> r.state() == State.AVAILABLE));
    }

    @Test
    void theCurrentFormComesFirstAndIsMarked() {
        List<Row> rows = MimicryModel.rows(state(true, "minecraft:zombie", "MIST_UP"), "", 0, MimicryModel::plainName);
        assertEquals("minecraft:zombie", rows.get(0).key());
        assertEquals(State.CURRENT, rows.get(0).state());
        assertTrue(rows.stream().skip(1).allMatch(r -> r.state() == State.MIST_UP));
    }

    @Test
    void cooldownMarksEveryRowButTheCurrentAndCountsSeconds() {
        List<Row> rows = MimicryModel.rows(state(true, null, "COOLDOWN"), "", 41, MimicryModel::plainName);
        assertTrue(rows.stream().allMatch(r -> r.state() == State.COOLDOWN && r.secondsLeft() == 3), "41 ticks is 3 seconds, rounded up");
    }

    @Test
    void searchFiltersByNameAndVariant() {
        assertEquals(List.of("minecraft:villager#profession=minecraft:smith"), MimicryModel.rows(state(true, null, "OK"), "smith", 0, MimicryModel::plainName).stream().map(Row::key).toList());
        assertEquals(List.of("minecraft:villager", "minecraft:villager#profession=minecraft:smith"), MimicryModel.rows(state(true, null, "OK"), "VILLAGER", 0, MimicryModel::plainName).stream().map(Row::key).toList());
        assertTrue(MimicryModel.rows(state(true, null, "OK"), "creeper", 0, MimicryModel::plainName).isEmpty());
    }

    @Test
    void aFormTheServerSentBadlyIsSkipped() {
        MimicStatePayload s = new MimicStatePayload(true, Optional.empty(), 0, 0, "OK", false, List.of("minecraft:bat", "not a form"));
        assertEquals(1, MimicryModel.rows(s, "", 0, MimicryModel::plainName).size());
    }

    @Test
    void labelsNameTheTypeAndItsVariant() {
        assertEquals("Villager", name(MimicKey.parse("minecraft:villager").orElseThrow()));
        assertEquals("Villager (smith)", name(MimicKey.parse("minecraft:villager#profession=minecraft:smith").orElseThrow()));
        assertEquals("Zombie (baby)", name(MimicKey.parse("minecraft:zombie#baby=1").orElseThrow()));
        assertEquals("Villager (baby, smith)", name(MimicKey.parse("minecraft:villager#baby=1,profession=minecraft:smith").orElseThrow()));
    }

    @Test
    void theSummaryLinesFollowTheState() {
        assertEquals(MimicryModel.Summary.HOLDING, MimicryModel.summary(state(true, "minecraft:bat", "MIST_UP"), 0));
        assertEquals(MimicryModel.Summary.COOLING, MimicryModel.summary(state(true, null, "COOLDOWN"), 10));
        assertEquals(MimicryModel.Summary.OWN, MimicryModel.summary(state(true, null, "OK"), 0));
        assertEquals(MimicryModel.Summary.EMPTY, MimicryModel.summary(new MimicStatePayload(true, Optional.empty(), 0, 0, "OK", false, List.of()), 0));
    }
}

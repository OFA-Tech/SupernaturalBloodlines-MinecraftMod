package net.ofatech.supernaturalbloodlines.parts.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import net.ofatech.supernaturalbloodlines.SourceTree;
import org.junit.jupiter.api.Test;

/** Every "is this race human-like" question reaches one reader (R360): the tag is read in one file, and one place installs the check. */
class HumanLikeRoutingTest {
    private static final String HUMAN_LIKE_SOURCE = "parts/speciestensura/HumanLikeSource.java";

    private static List<String> mainFilesContaining(String needle, String... except) {
        List<String> out = new ArrayList<>();
        for (String f : SourceTree.javaFiles("main")) {
            String rel = f.replace('\\', '/');
            boolean skip = false;
            for (String e : except) {
                skip |= rel.endsWith(e);
            }
            if (!skip && !rel.contains("/gametest/") && SourceTree.read(f).contains(needle)) {
                out.add(rel);
            }
        }
        return out;
    }

    @Test
    void onlyTheReaderReadsTheTensuraTag() {
        assertEquals(List.of(), mainFilesContaining("\"human_like\"", HUMAN_LIKE_SOURCE));
    }

    @Test
    void onlyTheReaderAndTheLineAnswerFromTheEvolvedList() {
        assertEquals(List.of(), mainFilesContaining("HumanLikeLine.EVOLVED", HUMAN_LIKE_SOURCE));
        assertEquals(List.of(), mainFilesContaining("isEvolvedMember(", "parts/speciestensura/HumanLikeLine.java"));
    }

    @Test
    void theTensuraCheckAsksTheReader() {
        assertEquals(List.of("parts/speciestensura/TensuraHumanLikeCheck.java"),
                mainFilesContaining("HumanLikeSource.contains(", HUMAN_LIKE_SOURCE, "HumanLikeCommand.java").stream()
                        .map(f -> f.substring(f.indexOf("parts/"))).toList());
    }

    @Test
    void noOneInstallsAnotherCheck() {
        assertEquals(List.of("parts/speciestensura/SpeciesTensuraPart.java"),
                mainFilesContaining("SpeciesEligibility.setCheck(", "parts/species/SpeciesEligibility.java").stream().map(f -> f.substring(f.indexOf("parts/"))).toList());
    }

    @Test
    void theApexTierConstantIsNotCalledHumanLike() {
        assertEquals(List.of(), mainFilesContaining("ApexLines.HUMAN_LIKE"));
    }
}

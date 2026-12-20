package net.ofatech.supernaturalbloodlines.parts.species.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class RankBonusTextTest {
    @Test
    void theBonusIsWordedLikeTheMockup() {
        assertEquals(java.util.List.of("20", "4"), RankEffects.bonusNumbers(0.20, 4));
        assertEquals(java.util.List.of("24", "4.8"), RankEffects.bonusNumbers(0.24, 4.8));
    }

    @Test
    void aSuppressorTakesTheAlphaPerksButNotTheOmegasPenalty() {
        assertEquals(net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Rank.NONE, RankEffects.effectiveRank(net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Rank.ALPHA, true));
        assertEquals(net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Rank.ALPHA, RankEffects.effectiveRank(net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Rank.ALPHA, false));
        assertEquals(net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Rank.OMEGA, RankEffects.effectiveRank(net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Rank.OMEGA, true));
    }

    @Test
    void theScaleStacksTheTrueAlphaAndTheSparks() {
        assertEquals(1.0, RankEffects.alphaScale(net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Rank.ALPHA, -1, 5), 1e-9);
        assertEquals(1.1, RankEffects.alphaScale(net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Rank.TRUE_ALPHA, -1, 5), 1e-9);
        assertEquals(1.2, RankEffects.alphaScale(net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Rank.ALPHA, 3, 5), 1e-9);
    }
}


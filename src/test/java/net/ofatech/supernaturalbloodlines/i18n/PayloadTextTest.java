package net.ofatech.supernaturalbloodlines.i18n;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import java.util.LinkedHashMap;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.ofatech.supernaturalbloodlines.parts.species.pack.RankEffects;
import net.ofatech.supernaturalbloodlines.parts.supernatural.net.HubSnapshotPayload;
import net.ofatech.supernaturalbloodlines.shared.species.TensuraEvolution;
import net.ofatech.supernaturalbloodlines.shared.supernatural.WorldNowHook;
import org.junit.jupiter.api.Test;

/** Payload text the server used to resolve to English now travels as keys or plain data, so the client words it in its own language (Review Focus 2). */
class PayloadTextTest {
    @Test
    void convertedPayloadsCarryNoResolvedEnglish() {
        TensuraEvolution row = new TensuraEvolution(Component.translatable("tensura.race.divine_vampire"), 0.5f,
                List.of(new TensuraEvolution.RequirementLine(Component.translatable("tensura.evolution.requirement", 3), 0.3f)));
        HubSnapshotPayload s = new HubSnapshotPayload(HubSnapshotPayload.Family.NONE, List.of(), 0, new LinkedHashMap<>(), List.of(), WorldNowHook.Flags.NONE, List.of(),
                false, true, List.of(row));
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        HubSnapshotPayload.STREAM_CODEC.encode(buf, s);
        TensuraEvolution back = HubSnapshotPayload.STREAM_CODEC.decode(buf).tensuraProgress().get(0);
        assertEquals("tensura.race.divine_vampire", assertInstanceOf(TranslatableContents.class, back.targetName().getContents()).getKey());
        assertInstanceOf(TranslatableContents.class, back.requirements().get(0).text().getContents());
    }

    @Test
    void packBonusIsSentAsNumbersNotWords() {
        // the profile's BONUS fact: the numbers only, worded by the client's "+%s%% attack, +%s max health"
        List<String> bonus = RankEffects.bonusNumbers(0.24, 4.8);
        assertEquals(List.of("24", "4.8"), bonus);
        assertTrue(bonus.stream().noneMatch(v -> v.matches(".*[A-Za-z].*")));
    }
}

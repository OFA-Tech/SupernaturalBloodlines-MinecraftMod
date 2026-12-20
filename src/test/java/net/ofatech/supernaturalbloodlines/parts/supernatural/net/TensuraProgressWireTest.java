package net.ofatech.supernaturalbloodlines.parts.supernatural.net;

import net.minecraft.network.chat.Component;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.ofatech.supernaturalbloodlines.shared.species.TensuraEvolution;
import net.ofatech.supernaturalbloodlines.shared.supernatural.WorldNowHook;
import org.junit.jupiter.api.Test;

/** A pack with many evolution addons can give a race more targets and requirements than the wire takes: the snapshot is cut, never fails to encode. */
class TensuraProgressWireTest {
    @Test
    void anOversizedTenListEncodesAndDecodesWithinTheCaps() {
        List<TensuraEvolution> rows = new ArrayList<>();
        for (int t = 0; t < 12; t++) {
            List<TensuraEvolution.RequirementLine> reqs = new ArrayList<>();
            for (int r = 0; r < 20; r++) {
                reqs.add(new TensuraEvolution.RequirementLine(Component.literal("target " + t + " requirement " + r), r / 20f));
            }
            rows.add(new TensuraEvolution(Component.literal("Target " + t), t / 12f, reqs));
        }
        HubSnapshotPayload s = new HubSnapshotPayload(HubSnapshotPayload.Family.NONE, List.of(), 0, new LinkedHashMap<>(), List.of(),
                WorldNowHook.Flags.NONE, List.of(), false, true, rows);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        HubSnapshotPayload.STREAM_CODEC.encode(buf, s);
        HubSnapshotPayload back = HubSnapshotPayload.STREAM_CODEC.decode(buf);
        assertEquals(0, buf.readableBytes());
        assertEquals(s, back);
        List<TensuraEvolution> got = back.tensuraProgress();
        assertEquals(TensuraEvolution.MAX_TARGETS, got.size());
        assertTrue(got.get(TensuraEvolution.MAX_TARGETS - 1).isMore(), "the last row says how many more");
        for (TensuraEvolution e : got.subList(0, TensuraEvolution.MAX_TARGETS - 1)) {
            assertEquals(TensuraEvolution.MAX_REQUIREMENTS, e.requirements().size());
            assertTrue(TensuraEvolution.isMore(e.requirements().get(TensuraEvolution.MAX_REQUIREMENTS - 1).text()));
        }
    }
}

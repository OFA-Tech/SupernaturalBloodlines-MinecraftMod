package net.ofatech.supernaturalbloodlines.parts.supernatural.net;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.ofatech.supernaturalbloodlines.core.group.GroupRank;
import net.ofatech.supernaturalbloodlines.core.group.GroupType;
import net.ofatech.supernaturalbloodlines.core.group.GroupTypeSet;
import net.ofatech.supernaturalbloodlines.core.group.GroupView;
import net.ofatech.supernaturalbloodlines.core.group.GroupWire;
import org.junit.jupiter.api.Test;

/** The group view on the wire: whole, bounded, and about the viewer's own group only. */
class GroupViewWireTest {
    private static GroupView.Row row(int n) {
        return new GroupView.Row("Name" + n, n == 0 ? "leader" : "member", n == 1 ? GroupRank.ELDER : GroupRank.NONE, n % 2 == 0, Optional.of(new UUID(0, n)));
    }

    private static GroupViewPayload roundTrip(GroupViewPayload p) {
        ByteBuf buf = Unpooled.buffer();
        GroupViewPayload.STREAM_CODEC.encode(buf, p);
        return GroupViewPayload.STREAM_CODEC.decode(buf);
    }

    @Test
    void roundTrip() {
        GroupView v = new GroupView(GroupType.COVEN, true, GroupView.ELDER, "Morgana", 12, List.of(row(0), row(1), row(2)));
        assertEquals(new GroupViewPayload(v), roundTrip(new GroupViewPayload(v)));
    }

    private static GroupView mixed(int mask, GroupType main) {
        return new GroupView(GroupTypeSet.ofMask(mask, main), true, GroupView.MEMBER, "Morgana", 3,
                List.of(new GroupView.Row("A", "leader", GroupRank.NONE, true, Optional.empty(), (byte) 0), new GroupView.Row("B", "day_walker", GroupRank.DAY_WALKER, true, Optional.empty(), (byte) 3)),
                (byte) (mask & 5), (byte) 2);
    }

    @Test
    void everyValidSetRoundTripsWithItsFitAndRankMasks() {
        for (int mask = 1; mask <= 15; mask++) {
            for (GroupType main : GroupType.values()) {
                if ((mask & GroupTypeSet.bit(main)) != 0) {
                    GroupView v = mixed(mask, main);
                    assertEquals(new GroupViewPayload(v), roundTrip(new GroupViewPayload(v)), mask + " " + main);
                }
            }
        }
    }

    @Test
    void theServersSwitchesRoundTripAndNothingElseRidesWithThem() {
        for (int enabled = 0; enabled <= GroupWire.MAX_MASK; enabled++) {
            for (boolean multi : new boolean[] {false, true}) {
                GroupView v = mixed(3, GroupType.PACK).withSwitches(enabled, multi);
                GroupView back = roundTrip(new GroupViewPayload(v)).view();
                assertEquals(v, back, enabled + " " + multi);
                assertEquals(multi, back.multi());
                for (GroupType t : GroupType.values()) {
                    assertEquals((enabled & GroupTypeSet.bit(t)) != 0, back.enabled(t), enabled + " " + t);
                }
            }
        }
        GroupView plain = roundTrip(new GroupViewPayload(GroupView.none(GroupTypeSet.single(GroupType.BROTHERHOOD)).withSwitches(0b1011, true))).view();
        assertFalse(plain.enabled(GroupType.COVEN));
        assertTrue(plain.enabled(GroupType.PACK) && plain.enabled(GroupType.CLAN) && plain.enabled(GroupType.BROTHERHOOD));
        assertTrue(plain.multi());
    }

    @Test
    void aSwitchMaskOutsideTheFourTypesFailsThatPacketCleanly() {
        assertThrows(DecoderException.class, () -> GroupViewPayload.STREAM_CODEC.decode(withTail(3, GroupType.PACK, 1, 0, 0, 16, 0)));
        assertThrows(DecoderException.class, () -> GroupViewPayload.STREAM_CODEC.decode(withTail(3, GroupType.PACK, 1, 0, 0, -1, 0)));
    }

    private static ByteBuf withTail(int mask, GroupType main, int fit, int ranks, int rowRanks) {
        return withTail(mask, main, fit, ranks, rowRanks, 15, 0);
    }

    private static ByteBuf withTail(int mask, GroupType main, int fit, int ranks, int rowRanks, int enabled, int multi) {
        ByteBuf buf = Unpooled.buffer();
        FriendlyByteBuf f = new FriendlyByteBuf(buf);
        f.writeUtf(main.id(), GroupWire.MAX_RANK);
        f.writeBoolean(true);
        f.writeByte(GroupView.MEMBER);
        f.writeUtf("L", GroupWire.MAX_NAME);
        f.writeVarInt(0);
        f.writeVarInt(1);
        f.writeUtf("A", GroupWire.MAX_NAME);
        f.writeUtf("member", GroupWire.MAX_RANK);
        f.writeUtf("none", GroupWire.MAX_RANK);
        f.writeBoolean(true);
        f.writeBoolean(false);
        f.writeByte(rowRanks);
        f.writeByte(mask);
        f.writeByte(fit);
        f.writeByte(ranks);
        f.writeByte(enabled);
        f.writeByte(multi);
        return buf;
    }

    @Test
    void aBadMaskOrFitOrRankFailsThatPacketCleanly() {
        assertEquals(GroupTypeSet.ofMask(3, GroupType.PACK), GroupViewPayload.STREAM_CODEC.decode(withTail(3, GroupType.PACK, 1, 0, 0)).view().types());
        assertThrows(DecoderException.class, () -> GroupViewPayload.STREAM_CODEC.decode(withTail(0, GroupType.PACK, 0, 0, 0)));
        assertThrows(DecoderException.class, () -> GroupViewPayload.STREAM_CODEC.decode(withTail(16, GroupType.PACK, 0, 0, 0)));
        assertThrows(DecoderException.class, () -> GroupViewPayload.STREAM_CODEC.decode(withTail(2, GroupType.PACK, 0, 0, 0)));
        assertThrows(DecoderException.class, () -> GroupViewPayload.STREAM_CODEC.decode(withTail(3, GroupType.PACK, 4, 0, 0)));
        assertThrows(DecoderException.class, () -> GroupViewPayload.STREAM_CODEC.decode(withTail(3, GroupType.PACK, 1, 4, 0)));
        assertThrows(DecoderException.class, () -> GroupViewPayload.STREAM_CODEC.decode(withTail(3, GroupType.PACK, 1, 0, 4)));
    }

    @Test
    void aViewThatEndsAfterTheMembersIsOneTypeTheViewerFits() {
        ByteBuf buf = Unpooled.buffer();
        FriendlyByteBuf f = new FriendlyByteBuf(buf);
        f.writeUtf("clan", GroupWire.MAX_RANK);
        f.writeBoolean(false);
        f.writeByte(0);
        f.writeUtf("", GroupWire.MAX_NAME);
        f.writeVarInt(0);
        f.writeVarInt(0);
        GroupView v = GroupViewPayload.STREAM_CODEC.decode(buf).view();
        assertEquals(GroupTypeSet.single(GroupType.CLAN), v.types());
        assertTrue(v.fits(GroupType.CLAN));
        assertTrue(v.enabled(GroupType.PACK) && v.enabled(GroupType.CLAN) && v.enabled(GroupType.COVEN) && v.enabled(GroupType.BROTHERHOOD), "no switches sent means none is off");
        assertFalse(v.multi());
    }

    @Test
    void focusRewritesTheRowLabelsAndTheViewersRankAndLeavesAPackAlone() {
        GroupView v = mixed(3, GroupType.PACK);
        GroupView clan = v.focus(GroupType.CLAN);
        assertEquals(GroupType.CLAN, clan.type());
        assertEquals("leader", clan.members().get(0).rank());
        assertEquals("day_walker", clan.members().get(1).rank());
        assertEquals(v, v.focus(GroupType.COVEN));
        assertEquals("day_walker", v.members().get(1).rank());
        assertEquals(GroupType.PACK, clan.focus(GroupType.PACK).type());
    }

    @Test
    void anEmptyViewRoundTrips() {
        GroupViewPayload back = roundTrip(new GroupViewPayload(GroupView.none(GroupType.CLAN)));
        assertFalse(back.view().hasGroup());
        assertEquals(GroupType.CLAN, back.view().type());
        assertTrue(back.view().members().isEmpty());
    }

    @Test
    void maxMembersRoundTrips() {
        List<GroupView.Row> rows = new ArrayList<>();
        for (int i = 0; i < GroupWire.MAX_MEMBERS; i++) {
            rows.add(row(i));
        }
        assertEquals(GroupWire.MAX_MEMBERS, roundTrip(new GroupViewPayload(new GroupView(GroupType.PACK, true, GroupView.MEMBER, "L", 0, rows))).view().members().size());
    }

    @Test
    void theRecordCutsAListOverTheCap() {
        List<GroupView.Row> rows = new ArrayList<>();
        for (int i = 0; i < GroupWire.MAX_MEMBERS + 5; i++) {
            rows.add(row(i));
        }
        assertEquals(GroupWire.MAX_MEMBERS, new GroupView(GroupType.PACK, true, GroupView.MEMBER, "L", 0, rows).members().size());
    }

    @Test
    void aCountOverTheCapIsRejected() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeUtf("coven", GroupWire.MAX_RANK);
        buf.writeBoolean(true);
        buf.writeByte(GroupView.MEMBER);
        buf.writeUtf("L", GroupWire.MAX_NAME);
        buf.writeVarInt(0);
        buf.writeVarInt(GroupWire.MAX_MEMBERS + 1);
        assertThrows(DecoderException.class, () -> GroupViewPayload.STREAM_CODEC.decode(buf));
    }

    @Test
    void aLongNameIsRejected() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeUtf("coven", GroupWire.MAX_RANK);
        buf.writeBoolean(true);
        buf.writeByte(GroupView.MEMBER);
        buf.writeUtf("x".repeat(GroupWire.MAX_NAME + 1), 400);
        buf.writeVarInt(0);
        buf.writeVarInt(0);
        assertThrows(DecoderException.class, () -> GroupViewPayload.STREAM_CODEC.decode(buf));
    }

    @Test
    void anUnknownTypeIsRejected() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeUtf("warband", GroupWire.MAX_RANK);
        assertThrows(DecoderException.class, () -> GroupViewPayload.STREAM_CODEC.decode(buf));
    }

    @Test
    void theClipCutsToTheWireBound() {
        assertEquals(GroupWire.MAX_NAME, GroupView.clip("y".repeat(100), GroupWire.MAX_NAME).length());
        assertEquals("ok", GroupView.clip("ok", GroupWire.MAX_NAME));
    }

    @Test
    void theViewNeverCarriesAMeterOrAVote() {
        for (Class<?> c : new Class<?>[] {GroupView.class, GroupView.Row.class, GroupViewPayload.class}) {
            for (var component : c.getRecordComponents()) {
                String n = component.getName().toLowerCase();
                assertFalse(n.contains("meter") || n.contains("consent") || n.contains("vote"), c.getSimpleName() + "." + n);
            }
        }
    }
}

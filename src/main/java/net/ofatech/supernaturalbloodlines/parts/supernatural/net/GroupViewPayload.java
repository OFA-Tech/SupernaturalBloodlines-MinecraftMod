package net.ofatech.supernaturalbloodlines.parts.supernatural.net;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.List;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.group.GroupRank;
import net.ofatech.supernaturalbloodlines.core.group.GroupType;
import net.ofatech.supernaturalbloodlines.core.group.GroupTypeSet;
import net.ofatech.supernaturalbloodlines.core.group.GroupView;
import net.ofatech.supernaturalbloodlines.core.group.GroupWire;
import net.ofatech.supernaturalbloodlines.shared.supernatural.HubGroups;

/**
 * Server to client: the group the player is in, whole (a client replaces its copy). Pushed with the hub snapshot and when a request
 * changes. It carries nothing about people outside the viewer's group; every list and string is bounded and a decode over a bound
 * fails that packet.
 */
public record GroupViewPayload(GroupView view) implements CustomPacketPayload {
    public static final Type<GroupViewPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "group_view"));

    private static final StreamCodec<ByteBuf, GroupType> GROUP_TYPE = ByteBufCodecs.stringUtf8(GroupWire.MAX_RANK)
            .map(id -> GroupType.parse(id).orElseThrow(() -> new DecoderException("unknown group type " + id)), GroupType::id);
    private static final StreamCodec<ByteBuf, GroupRank> GROUP_RANK = ByteBufCodecs.stringUtf8(GroupWire.MAX_RANK).map(GroupRank::parse, GroupRank::id);

    private static final StreamCodec<ByteBuf, GroupView.Row> ROW = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(GroupWire.MAX_NAME), GroupView.Row::name,
            ByteBufCodecs.stringUtf8(GroupWire.MAX_RANK), GroupView.Row::rank,
            GROUP_RANK, GroupView.Row::groupRank,
            ByteBufCodecs.BOOL, GroupView.Row::online,
            ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), GroupView.Row::id,
            ByteBufCodecs.BYTE, GroupView.Row::ranks,
            GroupView.Row::new);

    private static final StreamCodec<ByteBuf, List<GroupView.Row>> ROWS = ROW.apply(ByteBufCodecs.list(GroupWire.MAX_MEMBERS));

    /**
     * The main type first, as every build wrote it, then the fields in their old order, each row with its rank mask, then (after the members) the
     * type mask, the viewer's fit, the viewer's ranks, and the server's own switches (the kinds it has on, and whether one group may hold several).
     * A view that ends after the members is one type that the viewer fits, with every kind on.
     */
    private static final StreamCodec<ByteBuf, GroupView> VIEW = new StreamCodec<>() {
        @Override
        public GroupView decode(ByteBuf buf) {
            GroupType main = GROUP_TYPE.decode(buf);
            boolean hasGroup = ByteBufCodecs.BOOL.decode(buf);
            byte viewerRank = ByteBufCodecs.BYTE.decode(buf);
            String leader = ByteBufCodecs.stringUtf8(GroupWire.MAX_NAME).decode(buf);
            int since = ByteBufCodecs.VAR_INT.decode(buf);
            List<GroupView.Row> rows = ROWS.decode(buf);
            if (!buf.isReadable()) {
                return new GroupView(main, hasGroup, viewerRank, leader, since, rows);
            }
            int mask = buf.readByte();
            byte fit = buf.readByte();
            byte ranks = buf.readByte();
            byte enabled = buf.readByte();
            boolean multi = buf.readBoolean();
            validate(mask, main, fit, ranks, rows);
            if (enabled < 0 || enabled > GroupWire.MAX_MASK) {
                throw new DecoderException("a group view with the switch mask " + enabled);
            }
            return new GroupView(GroupTypeSet.ofMask(mask, main), hasGroup, viewerRank, leader, since, rows, fit, ranks, enabled, multi);
        }

        @Override
        public void encode(ByteBuf buf, GroupView v) {
            GROUP_TYPE.encode(buf, v.type());
            ByteBufCodecs.BOOL.encode(buf, v.hasGroup());
            ByteBufCodecs.BYTE.encode(buf, v.viewerRank());
            ByteBufCodecs.stringUtf8(GroupWire.MAX_NAME).encode(buf, v.leaderName());
            ByteBufCodecs.VAR_INT.encode(buf, v.sinceDays());
            ROWS.encode(buf, v.members());
            buf.writeByte(v.types().mask());
            buf.writeByte(v.fitMask());
            buf.writeByte(v.viewerRanks());
            buf.writeByte(v.enabledMask());
            buf.writeBoolean(v.multi());
        }
    };

    /** A bad mask fails this one packet cleanly. */
    static void validate(int mask, GroupType main, byte fit, byte ranks, List<GroupView.Row> rows) {
        if (mask < 1 || mask > GroupWire.MAX_MASK || (mask & GroupTypeSet.bit(main)) == 0) {
            throw new DecoderException("a group view with the type mask " + mask + " and the main " + main);
        }
        if ((fit & ~mask) != 0 || (fit & ~GroupWire.MAX_MASK) != 0) {
            throw new DecoderException("a group view with the fit mask " + fit);
        }
        if (ranks < 0 || ranks > GroupWire.MAX_RANK_MASK) {
            throw new DecoderException("a group view with the viewer rank mask " + ranks);
        }
        for (GroupView.Row r : rows) {
            if (r.ranks() < 0 || r.ranks() > GroupWire.MAX_RANK_MASK) {
                throw new DecoderException("a group view row with the rank mask " + r.ranks());
            }
        }
    }

    public static final StreamCodec<ByteBuf, GroupViewPayload> STREAM_CODEC = VIEW.map(GroupViewPayload::new, GroupViewPayload::view);

    public static GroupViewPayload of(ServerPlayer p) {
        return new GroupViewPayload(HubGroups.of(p));
    }

    @Override
    public Type<GroupViewPayload> type() {
        return TYPE;
    }
}

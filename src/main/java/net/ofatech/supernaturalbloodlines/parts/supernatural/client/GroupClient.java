package net.ofatech.supernaturalbloodlines.parts.supernatural.client;

import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.ofatech.supernaturalbloodlines.core.group.GroupView;
import net.ofatech.supernaturalbloodlines.parts.supernatural.net.GroupViewPayload;

/** Client only: the group view the server last pushed. The Group page and the Profile read it; nothing here draws. */
public final class GroupClient {
    private static volatile GroupView view = GroupView.NONE;
    private static volatile boolean demo;
    // Cache invalidation: monotonically increasing counter changed on every group view update
    private static volatile long version = 0;

    private GroupClient() {}

    public static void receive(GroupViewPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!demo) {
                view = payload.view();
                version++;
            }
        });
    }

    public static GroupView view() {
        return view;
    }

    /** Returns the current group view version. Callers can skip rebuild if their cached version matches. */
    public static long version() {
        return version;
    }

    public static void clear() {
        view = GroupView.NONE;
        demo = false;
    }

    /** The development screenshots keep their made-up group. */
    public static void demo(GroupView shown) {
        view = shown;
        demo = true;
    }
}

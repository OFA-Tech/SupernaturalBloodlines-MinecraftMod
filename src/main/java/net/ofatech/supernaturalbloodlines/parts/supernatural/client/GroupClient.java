package net.ofatech.supernaturalbloodlines.parts.supernatural.client;

import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.ofatech.supernaturalbloodlines.core.group.GroupView;
import net.ofatech.supernaturalbloodlines.parts.supernatural.net.GroupViewPayload;

/** Client only: the group view the server last pushed. The Group page and the Profile read it; nothing here draws. */
public final class GroupClient {
    private static volatile GroupView view = GroupView.NONE;
    private static volatile boolean demo;
    private static volatile net.ofatech.supernaturalbloodlines.core.group.GroupType selected;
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

    /** The type whose cards the Group page shows (a pill the player picked); null is the main type. Kept for the session while the type stays in the set. */
    public static net.ofatech.supernaturalbloodlines.core.group.GroupType selected() {
        return selected;
    }

    public static void select(net.ofatech.supernaturalbloodlines.core.group.GroupType type) {
        selected = type;
    }

    public static void clear() {
        selected = null;
        view = GroupView.NONE;
        demo = false;
    }

    /** The development screenshots keep their made-up group. */
    public static void demo(GroupView shown) {
        view = shown;
        demo = true;
    }
}

package net.ofatech.supernaturalbloodlines.gametest;

import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

import java.lang.reflect.Field;
import java.util.UUID;

public final class TestPlayers {
    private TestPlayers() {
    }

    /**
     * A player in the test level that never fires the login event. {@code makeMockServerPlayerInLevel} does, and
     * other mods then send packets to its mock connection, which throws.
     */
    public static ServerPlayer create(GameTestHelper helper) {
        UUID id = UUID.randomUUID();
        return place(helper, FakePlayerFactory.get(helper.getLevel(), new GameProfile(id, "test-" + id.toString().substring(0, 8))));
    }

    /**
     * A new ServerPlayer is put at a random spot within the spawn radius (10), so two test players could stand 28 blocks
     * apart and fall outside a 24 block range check. Every test player starts at the same spot in its own structure instead.
     */
    private static <P extends ServerPlayer> P place(GameTestHelper helper, P p) {
        p.setPos(helper.absoluteVec(new Vec3(1.5, 1, 1.5)));
        withChannel(p);
        return p;
    }

    /**
     * A fake player's connection has no netty channel, so a mod that answers a login event the way it does for a real player (Balm's config sync, which
     * Waystones runs on) throws when a test posts that event. An embedded channel with nothing registered on it answers "no such channel" instead.
     */
    private static void withChannel(ServerPlayer p) {
        net.minecraft.network.Connection connection = p.connection == null ? null : p.connection.getConnection();
        if (connection == null || connection.channel() != null) {
            return;
        }
        try {
            for (Field f : net.minecraft.network.Connection.class.getDeclaredFields()) {
                if (io.netty.channel.Channel.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    f.set(connection, new io.netty.channel.embedded.EmbeddedChannel());
                    return;
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Like {@link #create}, but it takes damage (a plain FakePlayer is invulnerable, so no damage event ever fires). */
    public static ServerPlayer createVulnerable(GameTestHelper helper) {
        UUID id = UUID.randomUUID();
        return noSpawnProtection(helper, new FakePlayer(helper.getLevel(), new GameProfile(id, "test-" + id.toString().substring(0, 8))) {
            @Override
            public boolean isInvulnerableTo(DamageSource source) {
                return false;
            }
        });
    }

    /**
     * Like {@link #createVulnerable}, but its death is announced like a real player's: FakePlayer.die does nothing,
     * so no LivingDeathEvent ever fires for the others. A cancelled event keeps the player alive.
     */
    public static ServerPlayer createMortal(GameTestHelper helper) {
        UUID id = UUID.randomUUID();
        return noSpawnProtection(helper, new FakePlayer(helper.getLevel(), new GameProfile(id, "test-" + id.toString().substring(0, 8))) {
            @Override
            public boolean isInvulnerableTo(DamageSource source) {
                return false;
            }

            @Override
            public void die(DamageSource source) {
                CommonHooks.onLivingDeath(this, source);
            }
        });
    }

    /**
     * Like {@link #createMortal}, but other players can hurt it: FakePlayer.canHarmPlayer is always false. The test must
     * also turn the server's PvP on while it hits (the GameTest server has it off).
     */
    public static ServerPlayer createDuelist(GameTestHelper helper) {
        UUID id = UUID.randomUUID();
        return noSpawnProtection(helper, new FakePlayer(helper.getLevel(), new GameProfile(id, "test-" + id.toString().substring(0, 8))) {
            @Override
            public boolean isInvulnerableTo(DamageSource source) {
                return false;
            }

            @Override
            public boolean canHarmPlayer(net.minecraft.world.entity.player.Player other) {
                return true;
            }

            @Override
            public void die(DamageSource source) {
                CommonHooks.onLivingDeath(this, source);
            }
        });
    }

    /** Like {@link #createDuelist}, but {@code canHarmPlayer} follows the server's PvP setting, as a real player's does. */
    public static ServerPlayer createPvpAware(GameTestHelper helper) {
        UUID id = UUID.randomUUID();
        return noSpawnProtection(helper, new FakePlayer(helper.getLevel(), new GameProfile(id, "test-" + id.toString().substring(0, 8))) {
            @Override
            public boolean isInvulnerableTo(DamageSource source) {
                return false;
            }

            @Override
            public boolean canHarmPlayer(net.minecraft.world.entity.player.Player other) {
                // the server's PvP setting and a team's friendly fire, as a real player's
                var mine = getTeam();
                boolean friendly = mine != null && mine.isAlliedTo(other.getTeam()) && !mine.isAllowFriendlyFire();
                return level().getServer().isPvpAllowed() && !friendly;
            }

            @Override
            public void die(DamageSource source) {
                CommonHooks.onLivingDeath(this, source);
            }
        });
    }

    /** A duelist that keeps the translation keys of the messages it is sent, so a test can read what a player was told. */
    public static final class TalkingDuelist extends FakePlayer {
        private final java.util.List<String> chatKeys = new java.util.ArrayList<>();

        private TalkingDuelist(GameTestHelper helper, UUID id) {
            super(helper.getLevel(), new GameProfile(id, "test-" + id.toString().substring(0, 8)));
        }

        /** Puts the player in another level (a test of a duel that crosses dimensions). */
        public void putIn(net.minecraft.world.level.Level level) {
            setLevel(level);
        }

        /** How many times a message with this key came in chat only (see {@link #heardAnywhere}). */
        public int count(String key) {
            return (int) chatKeys.stream().filter(key::equals).count();
        }

        /** Whether a message with this key came in chat only (see {@link #heardAnywhere}). */
        public boolean received(String key) {
            return chatKeys.contains(key);
        }

        /** Only the keys with "duel" in them, cut to that suffix (for the duel tests): for a "never told" check use {@link #heardAnywhere}. */
        public String keys() {
            return chatKeys.stream().filter(k -> k.contains("duel")).map(k -> k.substring(k.indexOf("duel"))).toList().toString();
        }

        /** How many chat keys came; the action bar is not counted (see {@link #barKeys}). */
        public int received() {
            return chatKeys.size();
        }

        /** The chat keys only, in order (a copy). */
        public java.util.List<String> chatKeys() {
            return java.util.List.copyOf(chatKeys);
        }

        /** The action-bar keys only, in order (a copy). */
        public java.util.List<String> barKeys() {
            return java.util.List.copyOf(actionBarKeys);
        }

        /** Whether a message with this key came anywhere, in chat or on the action bar. */
        public boolean heardAnywhere(String key) {
            return chatKeys.contains(key) || actionBarKeys.contains(key);
        }

        /** Everything this player was sent, in chat and on the action bar, for a failure message (RecordingPlayer.heard() does the same). */
        public String heard() {
            return "chat=" + chatKeys + " actionBar=" + actionBarKeys;
        }

        private final java.util.List<net.minecraft.network.chat.Component> messages = new java.util.ArrayList<>();

        /** The first message that came with this key, whole (its arguments too), or null. */
        public net.minecraft.network.chat.Component message(String key) {
            return messages.stream().filter(m -> m.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t && t.getKey().equals(key)).findFirst().orElse(null);
        }

        /** A fake player ignores teleportTo; this one moves, so a test can see where a rescue put it. */
        @Override
        public void teleportTo(double x, double y, double z) {
            moveTo(x, y, z, getYRot(), getXRot());
        }

        private final java.util.List<String> actionBarKeys = new java.util.ArrayList<>();

        /** How many times a message with this key came on the action bar. */
        public int countOnActionBar(String key) {
            return (int) actionBarKeys.stream().filter(key::equals).count();
        }

        /** Whether a message with this key came on the action bar. */
        public boolean receivedOnActionBar(String key) {
            return actionBarKeys.contains(key);
        }

        @Override
        public void displayClientMessage(net.minecraft.network.chat.Component message, boolean actionBar) {
            if (actionBar && message.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t) {
                actionBarKeys.add(t.getKey());
            }
        }

        @Override
        public void sendSystemMessage(net.minecraft.network.chat.Component message) {
            messages.add(message);
            if (message.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t) {
                chatKeys.add(t.getKey());
            }
            for (net.minecraft.network.chat.Component sibling : message.getSiblings()) {
                if (sibling.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t) {
                    chatKeys.add(t.getKey());
                }
            }
        }

        @Override
        public boolean isInvulnerableTo(DamageSource source) {
            return false;
        }

        @Override
        public boolean canHarmPlayer(net.minecraft.world.entity.player.Player other) {
            return true;
        }

        @Override
        public void die(DamageSource source) {
            CommonHooks.onLivingDeath(this, source);
        }
    }

    /** Like {@link #createDuelist}, but it keeps what it was told. */
    public static TalkingDuelist createTalkingDuelist(GameTestHelper helper) {
        TalkingDuelist p = new TalkingDuelist(helper, UUID.randomUUID());
        noSpawnProtection(helper, p);
        return p;
    }

    public static ServerPlayer noSpawnProtection(GameTestHelper helper, ServerPlayer p) {
        place(helper, p);
        try {
            // the 60 tick respawn protection only counts down in tick(), which a FakePlayer never runs
            Field f = ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");
            f.setAccessible(true);
            f.setInt(p, 0);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        return p;
    }

    /** Runs {@code body} with PvP set to {@code enabled}, guaranteeing restoration via try/finally even if body throws. */
    public static void withPvp(ServerLevel level, boolean enabled, Runnable body) {
        var server = level.getServer();
        boolean was = server.isPvpAllowed();
        try {
            server.setPvpAllowed(enabled);
            body.run();
        } finally {
            server.setPvpAllowed(was);
        }
    }
}

package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * Development only: Tensura's black fire for {@link DevScene} (needs Tensura; the spread needs Burnt Additions, the vampire Vampirism).
 * {@code fire_spread}: a grass and plank field a black fire spread over by its own block tick; {@code fire_player}: the dev player standing in black fire
 * (kept alive), drawn from the front; {@code fire_vampire_before} / {@code fire_vampire_after}: a level 5 vampire's hearts before and after one hit of the
 * black fire block, the numbers in the subtitle and the log.
 */
final class FireScenes {
    private static double[] treeView;

    private FireScenes() {
    }

    static boolean is(String name) {
        return name.startsWith("fire_");
    }

    private static Block blackFire() {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse("tensura:black_fire"));
    }

    private static void command(MinecraftServer server, ServerPlayer p, String c) {
        server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), c);
    }

    static void run(String name, Minecraft mc, MinecraftServer server) {
        if (server == null) {
            return;
        }
        if (name.startsWith("fire_tree")) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = true;
            mc.options.fov().set(70);
            server.execute(() -> {
                ServerPlayer p = server.getPlayerList().getPlayers().get(0);
                if (name.equals("fire_tree")) {
                    tree(server, p);
                } else if (treeView != null) { // fire_tree_30 / fire_tree_90: the same tree later (DevShots waits them out), only the view is put back
                    p.teleportTo(p.serverLevel(), treeView[0], treeView[1], treeView[2], 0F, 28F);
                    int burnt = 0, fires = 0, wood = 0;
                    BlockPos base = BlockPos.containing(treeView[0], treeView[1] - 10, treeView[2] + 9.5);
                    for (BlockPos q : BlockPos.betweenClosed(base.offset(-5, 0, -5), base.offset(5, 10, 5))) {
                        var s = p.serverLevel().getBlockState(q);
                        String ns = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getNamespace();
                        burnt += ns.equals("burnt") || ns.equals("burnt_additions") ? 1 : 0;
                        fires += s.is(blackFire()) ? 1 : 0;
                        wood += s.is(net.minecraft.tags.BlockTags.LEAVES) || s.is(net.minecraft.tags.BlockTags.LOGS) ? 1 : 0;
                    }
                    SupernaturalBloodlines.LOGGER.warn("DEVSCENE {}: {} Burnt blocks, {} black fires, {} unburnt leaves/logs around the tree", name, burnt, fires, wood);
                }
            });
            return;
        }
        boolean spread = name.equals("fire_spread");
        mc.options.setCameraType(spread || name.startsWith("fire_vampire") ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_FRONT);
        mc.options.hideGui = !name.startsWith("fire_vampire");
        mc.options.fov().set(70);
        server.execute(() -> {
            ServerPlayer p = server.getPlayerList().getPlayers().get(0);
            ServerLevel level = p.serverLevel();
            BlockPos at = p.blockPosition();
            int floor = at.getY() - 1;
            level.getGameRules().getRule(GameRules.RULE_DOFIRETICK).set(false, server); // the fire stays as drawn
            level.getGameRules().getRule(GameRules.RULE_NATURAL_REGENERATION).set(false, server);
            p.clearFire();
            p.removeAllEffects();
            p.setHealth(p.getMaxHealth());
            // a clear 13x13 floor (grass in front, planks behind) with air above
            for (int dx = -6; dx <= 6; dx++) {
                for (int dz = -6; dz <= 12; dz++) {
                    level.setBlock(new BlockPos(at.getX() + dx, floor, at.getZ() + dz), (dz > 6 ? Blocks.OAK_PLANKS : Blocks.GRASS_BLOCK).defaultBlockState(), 3);
                    for (int dy = 0; dy <= 4; dy++) {
                        level.setBlock(new BlockPos(at.getX() + dx, floor + 1 + dy, at.getZ() + dz), Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
            if (spread) {
                spread(server, p, level, at, floor);
            } else if (name.equals("fire_player")) {
                p.teleportTo(at.getX() + 0.5, floor + 1, at.getZ() + 0.5);
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 600, 4, false, false));
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 600, 4, false, false));
                level.setBlock(new BlockPos(at.getX(), floor + 1, at.getZ()), blackFire().defaultBlockState(), 3);
            } else if (name.startsWith("fire_vampire") && ModList.get().isLoaded("vampirism")) {
                vampire(server, p, level, at, floor, name.endsWith("after"));
            }
        });
    }

    private static void spread(MinecraftServer server, ServerPlayer p, ServerLevel level, BlockPos at, int floor) {
        // the player stands on a pillar at the near edge, looking down the field
        p.teleportTo(level, at.getX() + 0.5, floor + 6, at.getZ() - 5.5, 0F, 40F);
        level.setBlock(new BlockPos(at.getX(), floor + 5, at.getZ() - 6), Blocks.STONE.defaultBlockState(), 3);
        if (!ModList.get().isLoaded("burnt_additions")) {
            return;
        }
        level.getGameRules().getRule(GameRules.RULE_DOFIRETICK).set(true, server);
        Object[] old = net.ofatech.supernaturalbloodlines.compat.burnt.BlackFireSpread.SoulConfig.snapshot();
        net.ofatech.supernaturalbloodlines.compat.burnt.BlackFireSpread.SoulConfig.set(true, true, 100.0);
        try {
            for (BlockPos seed : new BlockPos[] {new BlockPos(at.getX() - 2, floor + 1, at.getZ() + 2), new BlockPos(at.getX() + 2, floor + 1, at.getZ() + 9)}) {
                level.setBlock(seed, blackFire().defaultBlockState(), 3);
            }
            // a few rounds of each young black fire's own tick: the soul spread runs after it (BlackFireTickMixin)
            for (int round = 0; round < 3; round++) {
                for (BlockPos pos : BlockPos.betweenClosed(at.getX() - 6, floor + 1, at.getZ() - 6, at.getX() + 6, floor + 2, at.getZ() + 12)) {
                    var state = level.getBlockState(pos);
                    if (state.is(blackFire()) && state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.AGE_15) < 2) {
                        state.tick(level, pos.immutable(), level.random);
                    }
                }
            }
        } finally {
            net.ofatech.supernaturalbloodlines.compat.burnt.BlackFireSpread.SoulConfig.restore(old);
            level.getGameRules().getRule(GameRules.RULE_DOFIRETICK).set(false, server);
        }
        int fires = 0;
        for (BlockPos pos : BlockPos.betweenClosed(at.getX() - 6, floor + 1, at.getZ() - 6, at.getX() + 6, floor + 2, at.getZ() + 12)) {
            fires += level.getBlockState(pos).is(blackFire()) ? 1 : 0;
        }
        SupernaturalBloodlines.LOGGER.warn("DEVSCENE fire_spread: {} black fire blocks from 2 seeds", fires);
    }

    /**
     * The owner's acacia: a real acacia tree (the worldgen feature) on a grass field, black fire put on its crown the way Tensura's lightning bolt puts it
     * (BaseFireBlock.canBePlacedAt on the top block of each column, then setBlockAndUpdate), doFireTick on and the normal random tick speed; the player
     * stands back and looks at it.
     */
    private static void tree(MinecraftServer server, ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        BlockPos at = p.blockPosition();
        int floor = at.getY() - 1;
        level.getGameRules().getRule(GameRules.RULE_DOFIRETICK).set(true, server);
        level.getGameRules().getRule(GameRules.RULE_RANDOMTICKING).set(3, server);
        command(server, p, "weather clear 6000");
        command(server, p, "time set noon");
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -4; dz <= 16; dz++) {
                level.setBlock(new BlockPos(at.getX() + dx, floor, at.getZ() + dz), Blocks.GRASS_BLOCK.defaultBlockState(), 3);
                for (int dy = 1; dy <= 14; dy++) {
                    level.setBlock(new BlockPos(at.getX() + dx, floor + dy, at.getZ() + dz), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        BlockPos base = new BlockPos(at.getX(), floor + 1, at.getZ() + 8);
        var feature = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.CONFIGURED_FEATURE)
                .getHolderOrThrow(net.minecraft.data.worldgen.features.TreeFeatures.ACACIA).value();
        boolean grown = feature.place(level, level.getChunkSource().getGenerator(), level.random, base);
        int fires = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                BlockPos top = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, base.offset(dx, 0, dz));
                var under = level.getBlockState(top.below());
                boolean crown = under.is(net.minecraft.tags.BlockTags.LEAVES) || under.is(net.minecraft.tags.BlockTags.LOGS);
                if (crown && net.minecraft.world.level.block.BaseFireBlock.canBePlacedAt(level, top, net.minecraft.core.Direction.UP)) {
                    level.setBlockAndUpdate(top, blackFire().defaultBlockState());
                    fires++;
                }
            }
        }
        // from a stone post above and in front of the crown, looking down on it
        level.setBlock(new BlockPos(at.getX(), floor + 10, at.getZ() - 2), Blocks.STONE.defaultBlockState(), 3);
        treeView = new double[] {at.getX() + 0.5, floor + 11, at.getZ() - 1.5};
        p.teleportTo(level, treeView[0], treeView[1], treeView[2], 0F, 28F);
        p.clearFire();
        p.removeAllEffects();
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 600, 4, false, false));
        SupernaturalBloodlines.LOGGER.warn("DEVSCENE fire_tree: acacia grown={} at {}, {} black fires on the crown", grown, base, fires);
    }

    private static void vampire(MinecraftServer server, ServerPlayer p, ServerLevel level, BlockPos at, int floor, boolean after) {
        command(server, p, "time set midnight"); // no sun damage on the vampire
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); // the dev world's creative player takes no damage
        p.setInvulnerable(false);
        de.teamlapen.vampirism.api.VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(de.teamlapen.vampirism.api.VReference.VAMPIRE_FACTION, 5);
        p.teleportTo(level, at.getX() + 0.5, floor + 1, at.getZ() + 0.5, 0F, 10F);
        p.setHealth(p.getMaxHealth());
        float before = p.getHealth();
        float factor = de.teamlapen.vampirism.api.VampirismAPI.vampirePlayer(p).calculateFireDamage(1.0F);
        String text;
        if (after) {
            p.invulnerableTime = 0;
            BlockPos fire = new BlockPos(at.getX(), floor + 1, at.getZ());
            blackFire().defaultBlockState().entityInside(level, fire, p);
            float hit = before - p.getHealth();
            p.clearFire();
            p.removeAllEffects();
            text = String.format(java.util.Locale.ROOT, "Vampire level 5 after one black fire hit: %.1f -> %.1f HP (lost %.1f, fire x%.2f)", before, p.getHealth(), hit, factor);
        } else {
            text = String.format(java.util.Locale.ROOT, "Vampire level 5 before black fire: %.1f HP (Vampirism fire x%.2f)", before, factor);
        }
        SupernaturalBloodlines.LOGGER.warn("DEVSCENE {}", text);
        command(server, p, "title @a times 0 600 0");
        command(server, p, "title @a subtitle \"" + text + "\"");
        command(server, p, "title @a title \" \"");
    }
}

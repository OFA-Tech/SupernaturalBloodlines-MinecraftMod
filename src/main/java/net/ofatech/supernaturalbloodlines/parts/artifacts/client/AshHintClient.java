package net.ofatech.supernaturalbloodlines.parts.artifacts.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.level.Level;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.ReduceMotion;
import org.joml.Vector3f;

/** A few specks of dark ash rising where the barrier turned a player back. Nothing with reduced motion on. Client only. */
public final class AshHintClient {
    private static final DustParticleOptions ASH = new DustParticleOptions(new Vector3f(0.13f, 0.13f, 0.15f), 1.0f);

    private AshHintClient() {
    }

    public static void show(double x, double y, double z) {
        Level level = Minecraft.getInstance().level;
        if (level == null || ReduceMotion.on()) {
            return;
        }
        for (int i = 0; i < 8; i++) {
            level.addParticle(ASH, x + (level.random.nextDouble() - 0.5) * 0.8, y + level.random.nextDouble() * 1.6, z + (level.random.nextDouble() - 0.5) * 0.8,
                    0.0, 0.02 + level.random.nextDouble() * 0.02, 0.0);
        }
    }
}

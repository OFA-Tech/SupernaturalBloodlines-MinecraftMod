package net.ofatech.supernaturalbloodlines.parts.species.ripper;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.core.bloodline.RipperState;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.hunter.HunterInstinct;

/**
 * How the Ripper gene is discovered (R394, R474): it is one of the {@link Genes#ALL} genes, so the Rite of Revelation reveals and reports it like the others
 * (its own lines are {@link #YES} and {@link #NO}), the Rite of Lineage and the gene visibility setting treat it the same, and the first Ripper feed wakes it
 * and shows it ({@link RipperFeed}). Here is the one extra way: a Hunter of the Five's prey sense tells the Ripper it picks up, once, and tells the hunter
 * nothing (a hunter told about another player's gene would be a probe).
 */
public final class RipperReveal {
    public static final String YES = "supernaturalbloodlines.gene.revelation.ripper.yes";
    public static final String NO = "supernaturalbloodlines.gene.revelation.ripper.no";
    public static final String INSTINCT = "supernaturalbloodlines.ripper.instinct";

    private RipperReveal() {
    }

    public static void register() {
        HunterInstinct.onSense(RipperReveal::sensed);
    }

    /** The hunter's sense picked these entities up. Each Ripper among them who has not discovered it yet is told, alone, and now knows. */
    public static void sensed(ServerPlayer hunter, List<Integer> ids) {
        if (!SpeciesConfig.ripperEnabled()) {
            return;
        }
        for (int id : ids) {
            Entity e = hunter.level().getEntity(id);
            if (e instanceof ServerPlayer p && p != hunter) {
                RipperState r = BloodlineAccess.get(p).ripper();
                if (r.gene() && !BloodlineAccess.get(p).revealedGenes().contains(Genes.RIPPER)) {
                    BloodlineAccess.reveal(p, Genes.RIPPER);
                    p.sendSystemMessage(Component.translatable(INSTINCT));
                }
            }
        }
    }
}

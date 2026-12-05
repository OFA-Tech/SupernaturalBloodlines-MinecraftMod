package net.ofatech.supernaturalbloodlines.parts.species.ripper;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.RipperState;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.hunter.HunterInstinct;

/**
 * Who learns about the Ripper gene (R394), and only ever the one who has it: the Rite of Revelation tells its subject, and a Hunter of the Five's prey
 * sense tells the Ripper it picks up, once, and tells the hunter nothing (a hunter told about another player's gene would be a probe). Nothing here
 * sends anything to a client but a chat line to that one player; the gene itself is never in a payload.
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

    /** The Rite of Revelation worked on {@code subject}: a gene that was never rolled is neither revealed nor reported; a carrier now knows. */
    public static void revelation(ServerPlayer subject) {
        RipperState r = BloodlineAccess.get(subject).ripper();
        if (!SpeciesConfig.ripperEnabled() || !r.rolled()) {
            return;
        }
        if (r.gene() && !r.known()) {
            BloodlineAccess.set(subject, BloodlineAccess.get(subject).toBuilder().ripper(r.withKnown(true)).build());
        }
        subject.sendSystemMessage(Component.translatable(r.gene() ? YES : NO));
    }

    /** The hunter's sense picked these entities up. Each Ripper among them who does not know yet is told, alone. */
    public static void sensed(ServerPlayer hunter, List<Integer> ids) {
        if (!SpeciesConfig.ripperEnabled()) {
            return;
        }
        for (int id : ids) {
            Entity e = hunter.level().getEntity(id);
            if (e instanceof ServerPlayer p && p != hunter) {
                RipperState r = BloodlineAccess.get(p).ripper();
                if (r.gene() && !r.known()) {
                    BloodlineAccess.set(p, BloodlineAccess.get(p).toBuilder().ripper(r.withKnown(true)).build());
                    p.sendSystemMessage(Component.translatable(INSTINCT));
                }
            }
        }
    }
}

package net.ofatech.supernaturalbloodlines.core.automation;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** A machine's blow on a creature of {@link Machines#PROOF} is cancelled before anything else reads it (R724). */
public final class MachineGuard {
    private MachineGuard() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, false, LivingIncomingDamageEvent.class, e -> {
            boolean machine = Machines.isMachine(e.getSource().getEntity())
                    || e.getSource().typeHolder().unwrapKey().map(k -> Machines.machineDamage(k.location().getNamespace())).orElse(false);
            if (machine && e.getEntity().getType().is(Machines.PROOF)) {
                e.setCanceled(true);
            }
        });
    }
}

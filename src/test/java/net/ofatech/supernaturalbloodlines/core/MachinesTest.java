package net.ofatech.supernaturalbloodlines.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.core.automation.Machines;
import org.junit.jupiter.api.Test;

/** Compat wave 3, I20 (R724): a machine's fake player is told from a person, and from our own test players, which are fake players too. */
class MachinesTest {
    @Test
    void aFakePlayerOfAnotherModIsAMachine() {
        assertTrue(Machines.machine(true, "[Deployer]"));
        assertTrue(Machines.machine(true, "[Industrial Foregoing]"));
        assertTrue(Machines.machine(true, "Mob Crusher"));
    }

    @Test
    void ourOwnTestPlayersAreNotMachines() {
        assertFalse(Machines.machine(true, "test-1a2b3c4d"));
    }

    @Test
    void theDamageOfAMachineModIsAMachinesDamage() {
        assertTrue(Machines.machineDamage("create"), "saws, crushing wheels and fans have no player behind them");
        assertTrue(Machines.machineDamage("mob_grinding_utils"));
        assertFalse(Machines.machineDamage("minecraft"));
        assertFalse(Machines.machineDamage("supernaturalbloodlines"));
    }

    @Test
    void ourNamedTestPlayersAreNotMachines() {
        assertFalse(Machines.machine(true, "caster-1a2b"));
        assertFalse(Machines.machine(true, "grand-00ff"));
        assertTrue(Machines.machine(true, "Deployer"));
    }

    @Test
    void aRealPlayerIsNeverAMachine() {
        assertFalse(Machines.machine(false, "[Deployer]"), "a real player may carry any name");
        assertFalse(Machines.machine(false, "Steve"));
    }
}

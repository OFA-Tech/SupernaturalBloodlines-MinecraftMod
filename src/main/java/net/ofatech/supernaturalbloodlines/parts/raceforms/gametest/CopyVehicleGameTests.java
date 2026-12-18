package net.ofatech.supernaturalbloodlines.parts.raceforms.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.vehicle.Boat;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.PoseMirror;

/**
 * A creature copy borrows its player's boat for the draw by its vehicle field alone. Released after the draw, nothing it does later (discarded, told to stop
 * riding) reaches the real boat.
 */
@PrefixGameTestTemplate(false)
public final class CopyVehicleGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private CopyVehicleGameTests() {
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aReleasedCopyNeverTouchesTheRealBoat(GameTestHelper helper) {
        Boat boat = helper.spawn(EntityType.BOAT, 1, 2, 1);
        Zombie rider = helper.spawn(EntityType.ZOMBIE, 1, 2, 1);
        rider.startRiding(boat, true);
        Zombie copy = EntityType.ZOMBIE.create(helper.getLevel());
        helper.assertTrue(copy != null, "no copy");
        copy.vehicle = boat;
        helper.assertTrue(copy.isPassenger(), "setup: the copy does not ride the boat while drawn");
        PoseMirror.release(copy);
        helper.assertTrue(copy.getVehicle() == null, "the copy still holds the boat after the draw");
        copy.stopRiding();
        copy.discard();
        helper.assertTrue(boat.isAlive() && boat.getPassengers().size() == 1 && boat.getPassengers().get(0) == rider,
                "the real boat lost or changed its rider: " + boat.getPassengers());
        helper.assertTrue(rider.getVehicle() == boat, "the real rider was dismounted");
        helper.succeed();
    }
}

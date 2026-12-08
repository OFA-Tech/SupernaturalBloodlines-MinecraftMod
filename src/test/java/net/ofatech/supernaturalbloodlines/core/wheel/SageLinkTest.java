package net.ofatech.supernaturalbloodlines.core.wheel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.core.hud.LoadoutRules;
import org.junit.jupiter.api.Test;

class SageLinkTest {
    private static ResourceLocation id(String s) {
        return ResourceLocation.parse(s);
    }

    @Test
    void theFiveGreatSageActionsAreTheOnesASlotCanHold() {
        for (String p : List.of("magic_sense", "assess", "scan", "thought_acceleration", "menu")) {
            assertTrue(SageLink.isAction(id("greatsage:" + p)), p);
        }
        assertFalse(SageLink.isAction(id("greatsage:voice")), "voice and panic are Context entries, not slot powers");
        assertFalse(SageLink.isAction(id("greatsage:panic")));
        assertFalse(SageLink.isAction(id("tensura:magic_sense")), "only Great Sage's own namespace");
    }

    @Test
    void theKindsFollowGreatSagesOwnBehaviour() {
        assertEquals(PowerKind.TOGGLE, SageLink.kind(id("greatsage:magic_sense")));
        assertEquals(PowerKind.TOGGLE, SageLink.kind(id("greatsage:assess")));
        assertEquals(PowerKind.HELD, SageLink.kind(id("greatsage:scan")));
        assertEquals(PowerKind.INSTANT, SageLink.kind(id("greatsage:thought_acceleration")));
        assertEquals(PowerKind.INSTANT, SageLink.kind(id("greatsage:menu")));
    }

    @Test
    void aLoadoutSlotTakesGreatSageActionsAndNothingElseOfItsNamespace() {
        assertTrue(LoadoutRules.slottable(PowerSource.GREAT_SAGE, id("greatsage:scan")));
        assertTrue(LoadoutRules.slottable(PowerSource.GREAT_SAGE, id("greatsage:menu")));
        assertFalse(LoadoutRules.slottable(PowerSource.GREAT_SAGE, id("greatsage:voice")));
        assertEquals(WheelRules.SlotTarget.LOADOUT, WheelRules.slotTarget(new PowerRef(PowerSource.GREAT_SAGE, id("greatsage:assess")), false));
        assertEquals(WheelRules.SlotTarget.NONE, WheelRules.slotTarget(new PowerRef(PowerSource.GREAT_SAGE, id("greatsage:voice")), false));
        assertEquals(List.of(new PowerRef(PowerSource.GREAT_SAGE, id("greatsage:scan"))),
                WheelRules.loadoutPowers(List.of(new PowerRef(PowerSource.GREAT_SAGE, id("greatsage:scan")), new PowerRef(PowerSource.GREAT_SAGE, id("greatsage:voice")))));
    }

    @Test
    void theTensuraSkillsThatAreTheSamePowerAsAGreatSageAction() {
        // Great Sage's own code: MagicSense.SENSES and ThoughtAcceleration.TENSURA_THOUGHT
        assertEquals(Optional.of(id("greatsage:magic_sense")), SageLink.sageFor(id("tensura:magic_sense")));
        assertEquals(Optional.of(id("greatsage:magic_sense")), SageLink.sageFor(id("tensura:universal_perception")));
        assertEquals(Optional.of(id("greatsage:magic_sense")), SageLink.sageFor(id("tensura:all_seeing_eye")));
        assertEquals(Optional.of(id("greatsage:thought_acceleration")), SageLink.sageFor(id("tensura:thought_acceleration")));
    }

    @Test
    void skillsThatOnlyShareANameAreNotMapped() {
        // Great Sage's assess needs the Great Sage skill itself; Tensura's Analytical Appraisal is another gate, so it is not the same power
        assertEquals(Optional.empty(), SageLink.sageFor(id("tensura:analytical_appraisal")));
        assertEquals(Optional.empty(), SageLink.sageFor(id("tensura:great_sage")));
        assertEquals(Optional.empty(), SageLink.sageFor(id("tensura:sage")));
        assertEquals(Optional.empty(), SageLink.sageFor(id("tensura:coercion")));
        assertEquals(Optional.empty(), SageLink.sageFor(id("vampirism:magic_sense")));
    }

    @Test
    void aGreatSageEntryIsADuplicateOnlyWhileAMappedSkillIsListed() {
        Set<ResourceLocation> listed = Set.of(id("tensura:universal_perception"));
        assertTrue(SageLink.duplicate(id("greatsage:magic_sense"), listed::contains));
        assertFalse(SageLink.duplicate(id("greatsage:magic_sense"), r -> false), "no Tensura skill listed: Great Sage's entry stays");
        assertFalse(SageLink.duplicate(id("greatsage:thought_acceleration"), listed::contains));
        assertFalse(SageLink.duplicate(id("greatsage:scan"), r -> true), "scan has no Tensura skill: never a duplicate");
        assertFalse(SageLink.duplicate(id("greatsage:menu"), r -> true));
    }
}

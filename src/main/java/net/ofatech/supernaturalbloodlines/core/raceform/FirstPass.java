package net.ofatech.supernaturalbloodlines.core.raceform;

/**
 * Decisions about drawing a creature form in the first person. Vanilla never draws the camera's own player body in the first person; a first-person
 * animation mod (PlayerAnimator, which Better Combat's weapon swings run on) forces it by marking the camera detached while the camera stays first person,
 * and draws the player with only the arm and item shown. A whole creature drawn then has the camera inside it.
 */
public final class FirstPass {
    private FirstPass() {
    }

    /** The player render event is a first-person view being drawn as a body: the camera is this player's, first person, and marked detached. */
    public static boolean forcedIntoView(boolean cameraIsPlayer, boolean firstPersonCamera, boolean cameraDetached) {
        return cameraIsPlayer && firstPersonCamera && cameraDetached;
    }

    public enum Step { NONE, DISABLE, RESTORE }

    /**
     * Better Combat's "first person animations" setting makes PlayerAnimator draw the whole player model in the first-person view during its swings; a
     * creature form is turned off for it while the player is one and put back after, only when it was this that turned it off.
     */
    public static Step betterCombatStep(boolean inCreatureForm, boolean turnedOffByUs) {
        if (inCreatureForm && !turnedOffByUs) {
            return Step.DISABLE;
        }
        return !inCreatureForm && turnedOffByUs ? Step.RESTORE : Step.NONE;
    }

    public enum Attack { NONE, VANILLA_SWING, CLIP }

    /**
     * What a Better Combat weapon attack of the local player starts in a creature form. Better Combat cancels vanilla's own attack start for its weapons and
     * never calls the swing, so with its first-person animations off the held item only dips (the attack-cooldown equip) and never swings: the vanilla swing
     * is started here, which moves the item and the arm as a vanilla sword does. From outside the creature's attack clip plays; a human keeps Better Combat's.
     */
    public static Attack betterCombatAttack(boolean inCreatureForm, boolean firstPersonView) {
        if (!inCreatureForm) {
            return Attack.NONE;
        }
        return firstPersonView ? Attack.VANILLA_SWING : Attack.CLIP;
    }

    /** The vanilla swing already moves the first-person arm: the creature's own attack clip on top of it is not started for that arm. */
    public static boolean attackClipPlays(boolean firstPersonArm) {
        return !firstPersonArm;
    }
}

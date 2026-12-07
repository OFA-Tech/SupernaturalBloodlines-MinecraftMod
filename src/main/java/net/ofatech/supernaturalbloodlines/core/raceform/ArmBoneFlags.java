package net.ofatech.supernaturalbloodlines.core.raceform;

/**
 * The flags a GeckoLib bone gets while only the arm is drawn. GeckoLib's {@code setHidden(true)} also sets "children hidden", and its renderer skips the
 * children of such a bone: the body bones above the arm must be hidden but still let their children (the arm) draw.
 */
public final class ArmBoneFlags {
    public record Flags(boolean hidden, boolean childrenHidden) {
    }

    private ArmBoneFlags() {
    }

    public static Flags forArm(Flags now, boolean inChain) {
        return inChain ? new Flags(false, now.childrenHidden()) : new Flags(true, false);
    }
}

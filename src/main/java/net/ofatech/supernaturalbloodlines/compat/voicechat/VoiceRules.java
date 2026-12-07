package net.ofatech.supernaturalbloodlines.compat.voicechat;

/** Who Simple Voice Chat must not carry (R721). A creature or mimic form is allowed to speak (lead's pick); only a body that cannot speak is cut. */
public final class VoiceRules {
    private VoiceRules() {
    }

    /**
     * @param downed    Neck Snap, the dying turning or a downed Original ({@code Downed.isDowned})
     * @param desiccated the Desiccated effect of the Ash Dagger
     */
    public static boolean silent(boolean downed, boolean desiccated) {
        return downed || desiccated;
    }
}

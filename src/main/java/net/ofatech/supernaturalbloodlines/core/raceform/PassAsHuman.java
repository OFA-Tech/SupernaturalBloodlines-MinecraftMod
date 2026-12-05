package net.ofatech.supernaturalbloodlines.core.raceform;

/** What people see, as against what the body is: the race check stays for biology. */
public final class PassAsHuman {
    private PassAsHuman() {
    }

    public static boolean looksHuman(boolean raceHumanLike, Form form) {
        return raceHumanLike || form == Form.HUMAN;
    }
}

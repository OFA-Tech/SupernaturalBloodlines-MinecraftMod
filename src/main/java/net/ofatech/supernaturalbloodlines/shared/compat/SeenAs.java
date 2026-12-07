package net.ofatech.supernaturalbloodlines.shared.compat;

/**
 * How a bystander sees a player, the one answer the other mods' views (a minimap radar, a Jade tooltip, a Ping Wheel label) are asked: they may show who and
 * where only what the world itself shows. Fed from what the client already knows, never from the race or a hidden state. Vanilla types only, pure.
 */
public enum SeenAs {
    /** Drawn as themselves. */
    SHOWN,
    /** Drawn as a creature (a race form, a mimicked shape, a body of ours): the creature is what is seen, not the player. */
    CREATURE,
    /** Invisible to the viewer and no creature stands in. */
    INVISIBLE,
    /** Drawn as themselves while the Rite of Cloaking runs: hidden from the compass, the hunters' sense and a radar. */
    CLOAKED;

    /**
     * @param viewerIsTarget the viewer looks at themself
     * @param drawnAsCreature a creature copy or a body of ours is drawn in the player's place
     * @param invisibleToViewer the player's invisibility holds for this viewer
     * @param cloaked the Rite of Cloaking is running
     */
    public static SeenAs of(boolean viewerIsTarget, boolean drawnAsCreature, boolean invisibleToViewer, boolean cloaked) {
        if (viewerIsTarget) {
            return SHOWN;
        }
        if (drawnAsCreature) {
            return CREATURE;
        }
        if (invisibleToViewer) {
            return INVISIBLE;
        }
        return cloaked ? CLOAKED : SHOWN;
    }

    /** A radar can only draw or not draw a player (it takes no other icon), so it draws only what the world shows as themselves, and not a cloaked one. */
    public boolean onRadar() {
        return this == SHOWN;
    }

    /** Jade's tooltip names and measures a player: not for one drawn as a creature or invisible. A cloaked player is plainly in view. */
    public boolean jadeTooltip() {
        return this == SHOWN || this == CLOAKED;
    }

    /** A ping label carries its author's name and head: only a player seen as themselves has them shown. */
    public boolean pingAuthorNamed() {
        return this == SHOWN;
    }

    /** A ping that follows an entity shows where it moves: never an invisible one. */
    public boolean pingFollows() {
        return this != INVISIBLE;
    }
}

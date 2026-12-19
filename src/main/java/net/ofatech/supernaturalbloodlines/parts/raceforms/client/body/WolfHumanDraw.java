package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.ofatech.supernaturalbloodlines.core.appearance.FormChoices;
import net.ofatech.supernaturalbloodlines.core.mimicry.BodyChoice;
import net.ofatech.supernaturalbloodlines.core.raceform.WolfHumanPieces;
import net.ofatech.supernaturalbloodlines.parts.raceforms.aside.DisguiseAside;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.PieceRef;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;
import net.ofatech.supernaturalbloodlines.shared.appearance.VampireLook;
import net.ofatech.supernaturalbloodlines.shared.appearance.WolfLook;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicSaved;

/**
 * A player in Werewolves' human form is drawn by us: Werewolves' ear-and-claw layer steps aside for players ({@code WerewolfEarsMixin}) and {@link FormLooks} gives them
 * the {@link WolfHumanPieces} on their own bones, so the ears and claws follow every animation. Werewolves' mobs keep its layer. Without Werewolves, with the race forms
 * part off, in Mimicry or under Vampirism's Disguise nothing here applies.
 */
public final class WolfHumanDraw {
    private static volatile boolean on;
    private static final boolean DEV_WEREWOLVES_LAYER = Boolean.getBoolean("supernaturalbloodlines.devshots.werewolvesLayer");

    private WolfHumanDraw() {
    }

    /** The race forms client is running (it draws the pieces): only then may Werewolves' layer step aside. */
    public static void enable() {
        on = true;
    }

    /** Whether we draw this player's Werewolves human form (and Werewolves' own layer must not). */
    public static boolean active(Player p) {
        // development only: -Dsupernaturalbloodlines.devshots.werewolvesLayer=true leaves the form to Werewolves' own layer, for a side-by-side shot
        return on && !DEV_WEREWOLVES_LAYER && WolfLook.loaded() && WolfLook.current(p).filter("HUMAN"::equals).isPresent() && !DisguiseAside.active(p)
                && BodyChoice.decide(p.getData(MimicSaved.VIEW), p.getData(net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved.POSSESSED).active(), p.isInvisible(), false) == BodyChoice.Choice.RACE;
    }

    /**
     * The gallery's Werewolves preview of the human form with this ears skin and colour ({@code fur} below 0: none) drawn as the world draws it: our pieces on the preview's
     * model. False when we do not draw the form (the race forms part off): the preview then draws Werewolves' own ears.
     */
    public static boolean drawPreview(com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light,
                                      net.minecraft.client.player.AbstractClientPlayer p, net.minecraft.client.model.PlayerModel<?> model, int skin, int fur) {
        if (!on) {
            return false;
        }
        FormChoices human = p.getData(AppearanceSaved.LOOKS).of(net.ofatech.supernaturalbloodlines.core.raceform.Form.HUMAN);
        if (hoverSlot != null) {
            human = human.with(hoverSlot, hoverChoice);
        }
        List<PieceRef> refs = WolfHumanPieces.pieces(skin, fur < 0 ? net.ofatech.supernaturalbloodlines.core.appearance.WolfFur.UNSET : fur, human, VampireLook.wearsFace(p)).stream()
                .map(w -> new PieceRef(w.name(), w.tint())).toList();
        return net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces.PiecesLayer.drawOn(pose, buffers, light, p, model, refs, human, skin);
    }

    private static net.ofatech.supernaturalbloodlines.core.appearance.Slot hoverSlot;
    private static net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice hoverChoice;

    /** The Werewolves tab's pointed-at tile, shown on its big preview until the next frame clears it ({@code slot} null). */
    public static void hover(net.ofatech.supernaturalbloodlines.core.appearance.Slot slot, net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice choice) {
        hoverSlot = slot;
        hoverChoice = choice;
    }

    /** Werewolves' ears skin number of this player's human form (0 when unknown). */
    public static int skinOf(Player p) {
        return WolfLook.read(p, "HUMAN").map(w -> w.skin()).orElse(0);
    }

    private static final java.util.Map<Integer, java.util.Optional<net.minecraft.resources.ResourceLocation>> ORIGINALS = new java.util.concurrent.ConcurrentHashMap<>();

    /** Werewolves' own ears-and-claws texture of this preset, when Werewolves is there to give it (it is read at run time, never shipped). */
    public static java.util.Optional<net.minecraft.resources.ResourceLocation> originalTexture(int skin) {
        if (!WolfLook.loaded()) {
            return java.util.Optional.empty();
        }
        int index = WolfHumanPieces.skinIndex(skin);
        return ORIGINALS.computeIfAbsent(index, i -> {
            var rl = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("werewolves", "textures/entity/werewolf/human/werewolf_ear_claws_" + i + ".png");
            return net.minecraft.client.Minecraft.getInstance().getResourceManager().getResource(rl).map(r -> rl);
        });
    }

    static List<PieceRef> pieces(Player p, FormChoices human) {
        int skin = skinOf(p);
        int ears = p.getData(AppearanceSaved.FUR).of("HUMAN");
        return WolfHumanPieces.pieces(skin, ears, human, VampireLook.wearsFace(p)).stream().map(w -> new PieceRef(w.name(), w.tint())).toList();
    }
}

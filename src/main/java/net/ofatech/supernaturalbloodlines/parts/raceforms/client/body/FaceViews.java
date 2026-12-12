package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.ofatech.supernaturalbloodlines.core.appearance.FaceFit;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceMap;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceMask;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceView;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;
import net.ofatech.supernaturalbloodlines.core.raceform.VampireFace;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.PieceRef;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;
import net.ofatech.supernaturalbloodlines.shared.appearance.PreviewOverride;

/**
 * The picture of a player's head front for the Face fit section: the skin's face and hat layer with what is drawn on them now, made by the same code the game draws
 * with ({@link FaceMask} for our marks, {@link VampireFace} for Vampirism's eyes and fangs) at the player's own fit, so a change of a stepper shows in it at once.
 * Built again only when the skin, the fit, the marks worn, Vampirism's look or the hat setting change. Render thread only.
 */
public final class FaceViews {
    private record Key(ResourceLocation skin, FaceFit fit, List<String> marks, Optional<VampireHead.Look> vampire, boolean hat) {
    }

    private static Key lastKey;
    private static UUID lastPlayer;
    private static FaceView last;

    private FaceViews() {
    }

    public static void clear() {
        last = null;
        lastKey = null;
        lastPlayer = null;
    }

    public static Optional<FaceView> of(UUID id) {
        var level = Minecraft.getInstance().level;
        if (level == null || !(level.getPlayerByUUID(id) instanceof AbstractClientPlayer p)) {
            return Optional.empty();
        }
        ResourceLocation skin = p.getSkin().texture();
        FaceFit fit = p.getData(AppearanceSaved.FACE_FIT);
        List<String> marks = FormLooks.of(id).map(e -> e.pieces().stream().map(PieceRef::name).filter(PieceNames.FACE::contains).toList()).orElse(List.of());
        Optional<VampireHead.Look> vampire = VampireHead.takesOver(p)
                ? PreviewOverride.vampireFor(id).map(v -> new VampireHead.Look(v.eye(), v.fang(), v.glowing())).or(() -> VampireHead.look(p))
                : Optional.empty();
        boolean hat = p.isModelPartShown(PlayerModelPart.HAT);
        Key key = new Key(skin, fit, marks, vampire, hat);
        if (last == null || !key.equals(lastKey) || !id.equals(lastPlayer)) {
            last = build(skin, fit, marks, vampire, hat);
            lastKey = key;
            lastPlayer = id;
        }
        return Optional.of(last);
    }

    private static FaceView build(ResourceLocation skin, FaceFit fit, List<String> marks, Optional<VampireHead.Look> vampire, boolean hat) {
        FaceMaps.Read read = FaceMaps.read(skin);
        FaceMap map = read.map().fitted(fit);
        boolean eyesOnHat = hat && map.eyesOnOverlay();
        List<int[]> onFace = new ArrayList<>();
        List<int[]> onHat = new ArrayList<>();
        for (String mark : marks) {
            (eyesOnHat ? onHat : onFace).add(FaceMask.paint(mark, map, eyesOnHat));
        }
        vampire.ifPresent(look -> {
            VampireMasks.made(skin, true, look.eye(), fit, eyesOnHat).ifPresent(m -> (eyesOnHat ? onHat : onFace).add(m.argb()));
            boolean fangsOnHat = hat && VampireFace.mouthOnOverlay(map);
            VampireMasks.made(skin, false, look.fang(), fit, fangsOnHat).ifPresent(m -> (fangsOnHat ? onHat : onFace).add(m.argb()));
        });
        return new FaceView(FaceView.compose(read.face(), read.hat(), hat, onFace, onHat), map);
    }
}

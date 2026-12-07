package net.ofatech.supernaturalbloodlines.core.raceform;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/**
 * Draws the preview sheet of the face feature map at 8x (set FACE_SHEET_OUT to the PNG to write; without it the sheet is drawn and checked but not saved): one row
 * per synthetic skin, with the skin's face, what was found on it, and the kakugan, the wolf's eyes and the tusks put where the finder says. It uses the real
 * {@link FaceMap}, {@link FaceMask} and {@link FaceOffsets}, so the sheet is what the game will do on that face. The tusks are drawn as an approximation of the model.
 */
class FaceSheetTest {
    private static final int S = 8;
    private static final int CELL = 8 * S;
    private static final int PAD = 10;
    private static final int LABEL = 64;

    private record Skin(String name, int[] face, int[] hat, boolean slim) {
    }

    private static final int[] BROWS_AND_MOUTH = Faces.of("HHHHHHHH", "HHHHHHHH", "H......H", ".hh..hh.", ".wb..bw.", "........", "..mmmm..", "........");
    private static final int[] DARK_NO_WHITES = Faces.of("HHHHHHHH", "HHHHHHHH", "........", "........", "..d..d..", "........", "...mm...", "........");
    private static final int[] HAT_EYES_FACE = Faces.of("HHHHHHHH", "HHHHHHHH", "........", "........", "........", "........", "...mm...", "........");
    private static final int[] HAT_EYES_OVER = Faces.of("xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xkkxxkkx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx");
    private static final int[] HAT_HAIR = Faces.of("HHHHHHHH", "HHHHHHHH", "HHHHHHHH", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx");
    private static final int[] HAT_HAIR_FACE = Faces.of("........", "........", "........", "........", ".wb..bw.", "........", "...mm...", "........");

    private static final List<Skin> SKINS = List.of(
            new Skin("Steve", Faces.STEVE, Faces.NO_OVERLAY, false),
            new Skin("Alex (slim arms)", Faces.STEVE, Faces.NO_OVERLAY, true),
            new Skin("Owner: dark fringe, low eyes", Faces.FRINGE_LOW_EYES, Faces.NO_OVERLAY, false),
            new Skin("Brows and a wide mouth", BROWS_AND_MOUTH, Faces.NO_OVERLAY, false),
            new Skin("Eyes painted on the hat layer", HAT_EYES_FACE, HAT_EYES_OVER, false),
            new Skin("Hair only on the hat layer", HAT_HAIR_FACE, HAT_HAIR, true),
            new Skin("No whites, one pixel eyes", DARK_NO_WHITES, Faces.NO_OVERLAY, false));

    private static BufferedImage faceImage(int[] face, int[] hat) {
        BufferedImage img = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                int o = hat[y * 8 + x];
                img.setRGB(x, y, (o >>> 24) >= 128 ? o : face[y * 8 + x]);
            }
        }
        return img;
    }

    private static void drawFace(Graphics2D g, int ox, int oy, BufferedImage face) {
        g.drawImage(face, ox, oy, CELL, CELL, null);
    }

    private static void px(Graphics2D g, int ox, int oy, int x, int y, int argb) {
        g.setColor(new Color(argb, true));
        g.fillRect(ox + x * S, oy + y * S, S, S);
    }

    private static void paintMask(Graphics2D g, int ox, int oy, int[] mask, boolean overlay) {
        int dx = overlay ? 40 : 8;
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                int c = mask[(8 + y) * 64 + dx + x];
                if (c != 0) {
                    px(g, ox, oy, x, y, c);
                }
            }
        }
    }

    private static void glow(Graphics2D g, int ox, int oy, int[] mask, boolean overlay) {
        int dx = overlay ? 40 : 8;
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                int c = mask[(8 + y) * 64 + dx + x];
                if (c != 0 && (c & 0xFF) > 0x80) {
                    px(g, ox, oy, x, y, 0xB0FFD060);
                } else if (c != 0) {
                    px(g, ox, oy, x, y, 0x40FFD060);
                }
            }
        }
    }

    private static void arm(Graphics2D g, int ox, int oy, boolean slim) {
        // the right arm seen from the front: it spans -3..1 about its pivot when wide, -2..1 when slim; the piece is made for -3..1 and fitted by ArmFit
        int origin = ox + 3 * S;
        int armLeft = slim ? -2 : -3;
        g.setColor(new Color(0xC69679));
        g.fillRect(origin + armLeft * S, oy, (1 - armLeft) * S, 6 * S);
        ArmFit fit = ArmFit.of(slim, "right_arm");
        int pieceLeft = Math.round((-3 * fit.scaleX() + fit.shiftX()) * S);
        int pieceRight = Math.round((1 * fit.scaleX() + fit.shiftX()) * S);
        g.setColor(new Color(0xE08020));
        g.fillRect(origin + pieceLeft, oy + S, pieceRight - pieceLeft, 2 * S);
        g.setColor(Color.WHITE);
        g.drawString(ArmFit.armWidth(slim) + " px arm", ox, oy + 6 * S + 14);
    }

    @Test
    void drawTheSheet() throws IOException {
        int cols = 6;
        int w = LABEL * 3 + cols * (CELL + PAD) + PAD;
        int h = 28 + SKINS.size() * (CELL + PAD + 18) + PAD + 14;
        w = Math.max(w, 760);
        BufferedImage sheet = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = sheet.createGraphics();
        g.setColor(new Color(0x202024));
        g.fillRect(0, 0, w, h);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
        String[] heads = {"skin", "found", "kakugan", "wolf eyes", "tusks", "arm piece"};
        for (int c = 0; c < cols; c++) {
            g.setColor(Color.LIGHT_GRAY);
            g.drawString(heads[c], LABEL * 3 + PAD + c * (CELL + PAD), 16);
        }
        int y = 28;
        for (Skin s : SKINS) {
            FaceMap map = FaceMap.of(s.face(), s.hat());
            FaceOffsets off = FaceOffsets.of(map);
            BufferedImage face = faceImage(s.face(), s.hat());
            g.setColor(Color.WHITE);
            String[] name = s.name().split(": |, ", 2);
            g.drawString(name[0], 6, y + 14);
            if (name.length > 1) {
                g.drawString(name[1], 6, y + 28);
            }
            g.setColor(Color.GRAY);
            g.drawString(String.format("eyes row %d, mouth row %d", map.eyes().row(), map.mouth().row()), 6, y + 46);
            g.drawString(String.format("hair line %d%s", map.hairLine(), map.hatHair() ? " (hat)" : ""), 6, y + 60);
            g.drawString(map.eyes().found() ? (map.eyesOnOverlay() ? "eyes: on hat layer" : "eyes found") : "eyes: fallback", 6, y + 74);
            int x = LABEL * 3 + PAD;
            // 1 the skin
            drawFace(g, x, y, face);
            // 2 the map
            x += CELL + PAD;
            drawFace(g, x, y, face);
            for (int ex : new int[] {map.eyes().leftSclera(), map.eyes().leftIris(), map.eyes().rightIris(), map.eyes().rightSclera()}) {
                if (ex >= 0) {
                    g.setColor(new Color(0x50FF50));
                    g.drawRect(x + ex * S, y + map.eyes().row() * S, S - 1, S - 1);
                }
            }
            for (int mx = map.mouth().x0(); mx <= map.mouth().x1(); mx++) {
                g.setColor(map.mouth().found() ? new Color(0x50A0FF) : new Color(0x305078));
                g.drawRect(x + mx * S, y + map.mouth().row() * S, S - 1, S - 1);
            }
            if (map.hairLine() >= 0) {
                g.setColor(new Color(0xFF5050));
                g.drawLine(x, y + (map.hairLine() + 1) * S, x + CELL, y + (map.hairLine() + 1) * S);
            }
            if (map.brows().isPresent()) {
                FaceMap.Brows b = map.brows().get();
                g.setColor(new Color(0xFFD060));
                g.drawRect(x + b.leftX() * S, y + b.row() * S, b.width() * S - 1, S - 1);
                g.drawRect(x + (7 - b.leftX() - b.width() + 1) * S, y + b.row() * S, b.width() * S - 1, S - 1);
            }
            // 3 kakugan and veins
            x += CELL + PAD;
            drawFace(g, x, y, face);
            paintMask(g, x, y, FaceMask.paint("ghoul_veins", map, map.eyesOnOverlay()), map.eyesOnOverlay());
            int[] kak = FaceMask.paint("kakugan", map, map.eyesOnOverlay());
            paintMask(g, x, y, kak, map.eyesOnOverlay());
            glow(g, x, y, kak, map.eyesOnOverlay());
            // 4 wolf eyes
            x += CELL + PAD;
            drawFace(g, x, y, face);
            int[] wolf = FaceMask.paint("wolf_eyes", map, map.eyesOnOverlay());
            glow(g, x, y, wolf, map.eyesOnOverlay());
            // 5 tusks
            x += CELL + PAD;
            drawFace(g, x, y, face);
            float half = off.mouthHalfDx();
            float ty = 6.4f + off.mouthDy();
            for (float tx : new float[] {1.4f - half - 0.6f, 6.6f + half - 0.6f}) {
                g.setColor(new Color(0xF0E8D0));
                g.fillRect(x + Math.round(tx * S), y + Math.round(ty * S), Math.round(1.2f * S), Math.round(2f * S));
            }
            // 6 the arm
            x += CELL + PAD;
            arm(g, x + 2 * S, y, s.slim());
            y += CELL + PAD + 18;
        }
        g.setColor(Color.LIGHT_GRAY);
        g.drawString("found: eyes green, mouth blue (dim: not found), brows gold, hair line red. Tusks approximate the model. Arm piece orange.", PAD, h - 8);
        g.dispose();
        String out = System.getenv("FACE_SHEET_OUT");
        if (out != null && !out.isBlank()) {
            File file = new File(out);
            file.getParentFile().mkdirs();
            ImageIO.write(sheet, "png", file);
        }
        assertTrue(sheet.getWidth() > 0);
    }
}

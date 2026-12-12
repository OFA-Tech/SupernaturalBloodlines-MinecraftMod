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

/** Draws the marks sheet at 12x (set FACE_MARKS_OUT to the PNG to write): the show face marks on several faces, so the fit can be read by eye. */
class FaceMarksSheetTest {
    private static final int S = 12;
    private static final int CELL = 8 * S;
    private static final int PAD = 10;
    private static final int LABEL = 120;

    private record Skin(String name, int[] face) {
    }

    private static final List<Skin> SKINS = List.of(
            new Skin("Steve", Faces.STEVE),
            new Skin("Alex (same face)", Faces.STEVE),
            new Skin("Dark fringe, low eyes", Faces.FRINGE_LOW_EYES),
            new Skin("Brows, wide mouth", Faces.of("HHHHHHHH", "HHHHHHHH", "H......H", ".hh..hh.", ".wb..bw.", "........", "..mmmm..", "........")));
    private static final List<String> PIECES = List.of("storm_lines", "storm_short", "storm_wide", "milim_eyes_slit", "milim_eyes_blue", "tear_lines");

    private static void paint(Graphics2D g, int ox, int oy, int[] mask) {
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                int c = mask[(8 + y) * 64 + 8 + x];
                if (c != 0) {
                    g.setColor(new Color(c, true));
                    g.fillRect(ox + x * S, oy + y * S, S, S);
                }
            }
        }
    }

    @Test
    void drawTheSheet() throws IOException {
        int w = LABEL + (PIECES.size() + 1) * (CELL + PAD) + PAD;
        int h = 24 + SKINS.size() * (CELL + PAD) + PAD;
        BufferedImage sheet = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = sheet.createGraphics();
        g.setColor(new Color(0x202024));
        g.fillRect(0, 0, w, h);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
        g.setColor(Color.LIGHT_GRAY);
        g.drawString("skin", LABEL + PAD, 16);
        for (int i = 0; i < PIECES.size(); i++) {
            g.drawString(PIECES.get(i), LABEL + PAD + (i + 1) * (CELL + PAD), 16);
        }
        int y = 24;
        for (Skin s : SKINS) {
            FaceMap map = FaceMap.of(s.face(), Faces.NO_OVERLAY);
            g.setColor(Color.WHITE);
            g.drawString(s.name(), 6, y + 14);
            for (int c = 0; c <= PIECES.size(); c++) {
                int x = LABEL + PAD + c * (CELL + PAD);
                for (int py = 0; py < 8; py++) {
                    for (int px = 0; px < 8; px++) {
                        g.setColor(new Color(s.face()[py * 8 + px], true));
                        g.fillRect(x + px * S, y + py * S, S, S);
                    }
                }
                if (c > 0) {
                    paint(g, x, y, FaceMask.paint(PIECES.get(c - 1), map, false));
                }
            }
            y += CELL + PAD;
        }
        g.dispose();
        String out = System.getenv("FACE_MARKS_OUT");
        if (out != null && !out.isBlank()) {
            File file = new File(out);
            file.getParentFile().mkdirs();
            ImageIO.write(sheet, "png", file);
        }
        assertTrue(sheet.getWidth() > 0);
    }
}

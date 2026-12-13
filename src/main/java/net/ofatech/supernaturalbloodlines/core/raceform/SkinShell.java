package net.ofatech.supernaturalbloodlines.core.raceform;

import java.util.Map;
import java.util.Optional;

/**
 * Skin Layers 3D's voxel shell, as our paint and pieces meet it. Pure.
 * <p>
 * Skin Layers builds a one-pixel-thick voxel per opaque pixel of the skin's outer layer (hat, jacket, sleeves, trousers), in a box the size of the base part scaled out
 * ({@code OffsetProvider}: the head 1.18 about its middle; the jacket 1.05 wide, 1.035 tall, 1.15 deep; sleeves and trousers 1.15, 1.035, 1.15) and draws it inside that part's own
 * {@code ModelPart.render} with whatever texture the caller binds, at the outer layer's UVs. So a mask with paint in the outer-layer region, drawn through that part,
 * lands on the voxels; a flat piece just over the skin lets the voxels stand out of it; and a 3D piece rooted where the shell has voxels is moved out by the shell.
 */
public final class SkinShell {
    /** How far over the skin a skin piece (scales, fur...) is drawn while the shell is there: under the shell's outside on every face, so the voxels stand out of it. */
    public static final float THIN = 0.08f;
    /** How far past the shell a moved piece stands: 0.02 still flickered against the sleeves' voxels next to a wing's root at a few blocks. */
    public static final float CLEAR = 0.1f;
    /**
     * How far the hat's voxels stand over the top of the head at the default size (1.18), read off in-game shots (the mesh is built 0.6 low, lifted 0.64 and scaled
     * about the head's middle). A head piece on top is usually lifted onto the hat already ({@code FaceOffsets}), so it rarely moves by this.
     */
    static final float HEAD_TOP = 0.33f;

    /** The shell's scales (Skin Layers' config: headVoxelSize, bodyVoxelWidthSize, baseVoxelSize; the height is fixed at 1.035). */
    public record Sizes(float head, float bodyWidth, float base, float height) {
        public static final Sizes DEFAULT = new Sizes(1.18f, 1.05f, 1.15f, 1.035f);
    }

    /** A cube's texture net: its UV corner and size in pixels (the vanilla box layout). */
    public record Box(int u, int v, int w, int h, int d) {
    }

    /** A face of a part's box, in model space (y down): TOP is the smallest y, FRONT the smallest z (the face), RIGHT the smallest x (the player's right). */
    public enum Face {
        TOP, BOTTOM, FRONT, BACK, RIGHT, LEFT
    }

    /** A skin piece thinned about its cube's centre: scale by (sx, sy, sz) about (cx, cy, cz), in the part's pixels. */
    public record Thin(float cx, float cy, float cz, float sx, float sy, float sz) {
    }

    /** The base box of each part in its own space (min x, y, z, then size), classic arms; a slim arm is a pixel narrower on its outer side. */
    private static final Map<String, float[]> PARTS = Map.of(
            "head", new float[] {-4, -8, -4, 8, 8, 8},
            "body", new float[] {-4, 0, -2, 8, 12, 4},
            "right_arm", new float[] {-3, -2, -2, 4, 12, 4},
            "left_arm", new float[] {-1, -2, -2, 4, 12, 4},
            "right_leg", new float[] {-2, 0, -2, 4, 12, 4},
            "left_leg", new float[] {-2, 0, -2, 4, 12, 4});

    private SkinShell() {
    }

    /** The outer layer's net of a part (hat, jacket, sleeves, trousers), or null for a part with none. */
    public static Box outer(String attach, boolean slim) {
        int arm = slim ? 3 : 4;
        return switch (attach) {
            case "head" -> new Box(32, 0, 8, 8, 8);
            case "body" -> new Box(16, 32, 8, 12, 4);
            case "right_arm" -> new Box(40, 32, arm, 12, 4);
            case "left_arm" -> new Box(48, 48, arm, 12, 4);
            case "right_leg" -> new Box(0, 32, 4, 12, 4);
            case "left_leg" -> new Box(0, 48, 4, 12, 4);
            default -> null;
        };
    }

    /** {@link #withOuterCopy(int[], int[])} for any skin: the head's paint goes on every hat pixel. */
    public static int[] withOuterCopy(int[] mask) {
        return withOuterCopy(mask, null);
    }

    /**
     * A 64x64 mask with its head paint also on the hat (32 to the right) and the hat's on the head, where the other side is empty: a mark drawn through the head shows on
     * the hat's voxels in front of it, and one made for the hat still shows where the hat has no voxel. With the skin's pixels (ARGB, 64x64) the head's paint goes only
     * onto hat pixels the skin has (where Skin Layers puts a voxel): elsewhere the hat is empty, and paint there would float on its flat box in front of the face. The
     * base pixels are never changed.
     */
    public static int[] withOuterCopy(int[] mask, int[] skin) {
        int[] out = mask.clone();
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 32; x++) {
                int base = mask[y * 64 + x];
                int hat = mask[y * 64 + x + 32];
                if (base != 0 && hat == 0 && (skin == null || skin[y * 64 + x + 32] >>> 24 != 0)) {
                    out[y * 64 + x + 32] = base;
                } else if (hat != 0 && base == 0) {
                    out[y * 64 + x] = hat;
                }
            }
        }
        return out;
    }

    /** Clears every pixel of the outer layer's nets the skin leaves empty (no voxel there), in place; the base layer is left alone. */
    public static void onlyWhereVoxels(int[] texture, int[] skin, boolean slim) {
        for (String part : PARTS.keySet()) {
            int[][] faces = faces(outer(part, slim));
            for (int[] f : faces) {
                for (int y = f[1]; y < f[1] + f[3]; y++) {
                    for (int x = f[0]; x < f[0] + f[2]; x++) {
                        if (skin[y * 64 + x] >>> 24 == 0) {
                            texture[y * 64 + x] = 0;
                        }
                    }
                }
            }
        }
    }

    /** Copies the net {@code from} of a {@code srcW} x {@code srcH} texture onto the net {@code to} of a 64x64 one, face by face (a narrower face takes nearest columns). */
    public static void copyNet(int[] src, int srcW, int srcH, Box from, Box to, int[] into) {
        // the six faces as {u, v, width, height} offsets in a net: top, bottom, right, front, left, back
        int[][] f = faces(from);
        int[][] t = faces(to);
        for (int i = 0; i < 6; i++) {
            for (int y = 0; y < t[i][3]; y++) {
                for (int x = 0; x < t[i][2]; x++) {
                    int sx = f[i][0] + x * f[i][2] / t[i][2];
                    int sy = f[i][1] + y * f[i][3] / t[i][3];
                    int tx = t[i][0] + x;
                    int ty = t[i][1] + y;
                    if (sx < srcW && sy < srcH && tx < 64 && ty < 64) {
                        into[ty * 64 + tx] = src[sy * srcW + sx];
                    }
                }
            }
        }
    }

    private static int[][] faces(Box b) {
        int u = b.u();
        int v = b.v();
        return new int[][] {{u + b.d(), v, b.w(), b.d()}, {u + b.d() + b.w(), v, b.w(), b.d()}, {u, v + b.d(), b.d(), b.h()},
                {u + b.d(), v + b.d(), b.w(), b.h()}, {u + b.d() + b.w(), v + b.d(), b.d(), b.h()}, {u + 2 * b.d() + b.w(), v + b.d(), b.w(), b.h()}};
    }

    /** How far, in pixels, the shell's outside stands over the base part on that face. */
    public static float protrusion(String attach, Face face, Sizes s) {
        return protrusion(attach, face, s, false);
    }

    /** The same for a slim or classic arm. */
    public static float protrusion(String attach, Face face, Sizes s, boolean slim) {
        return switch (attach) {
            // Skin Layers' head mesh runs from 7.4 above the neck to 0.6 below it, drawn 0.64 higher and scaled about the head's middle (OffsetProvider.HEAD)
            case "head" -> switch (face) {
                case TOP -> HEAD_TOP * (s.head() - 1) / 0.18f;
                case BOTTOM -> 0f;
                default -> 4 * (s.head() - 1);
            };
            // scaled about the shoulders: the sides by the width scale, the front and back by the depth scale, the bottom by the height
            case "body" -> switch (face) {
                case TOP -> 0f;
                case BOTTOM -> 12 * (s.height() - 1);
                case RIGHT, LEFT -> 4 * (s.bodyWidth() - 1);
                default -> 2 * (s.base() - 1);
            };
            // sleeves: scaled about the shoulder joint, so the outer side (three pixels out, two on a slim arm) stands out more than the inner one
            case "right_arm", "left_arm" -> {
                boolean outerSide = attach.equals("right_arm") ? face == Face.RIGHT : face == Face.LEFT;
                boolean innerSide = attach.equals("right_arm") ? face == Face.LEFT : face == Face.RIGHT;
                yield face == Face.TOP ? 2 * (s.height() - 1) : face == Face.BOTTOM ? 10 * (s.height() - 1)
                        : outerSide ? (slim ? 2 : 3) * (s.base() - 1) : innerSide ? s.base() - 1 : 2 * (s.base() - 1);
            }
            case "right_leg", "left_leg" -> face == Face.TOP ? 0f : face == Face.BOTTOM ? 12 * (s.height() - 1) : 2 * (s.base() - 1);
            default -> 0f;
        };
    }

    /**
     * How far a 3D piece centred at (cx, cy, cz) in its part's pixels moves so it is not buried in the shell: out along the face of the part it stands on, by the shell's
     * thickness there, when the skin's outer layer has a voxel under it (within a pixel). Empty when it stands over bare skin or the part has no outer layer.
     */
    public static Optional<float[]> push(String attach, float cx, float cy, float cz, int[] skin, boolean slim, Sizes sizes) {
        return push(attach, cx, cy, cz, skin, slim, sizes, f -> 0f);
    }

    /**
     * The same for a piece already standing {@code outside.apply(face)} pixels off that face (its nearest cube): it moves only what the shell still buries, so it sits
     * on the voxels instead of floating over them.
     */
    public static Optional<float[]> push(String attach, float cx, float cy, float cz, int[] skin, boolean slim, Sizes sizes, java.util.function.Function<Face, Float> outside) {
        float[] b = PARTS.get(attach);
        Box net = outer(attach, slim);
        if (b == null || net == null || skin == null) {
            return Optional.empty();
        }
        float x0 = b[0];
        float w = b[3];
        if (slim && attach.endsWith("_arm")) {
            w = 3;
            if (attach.equals("left_arm")) {
                x0 = -1;
            } else {
                x0 = -2;
            }
        }
        float[] min = {x0, b[1], b[2]};
        float[] size = {w, b[4], b[5]};
        float[] c = {cx, cy, cz};
        int axis = 0;
        float best = -1f;
        for (int i = 0; i < 3; i++) {
            float n = Math.abs((c[i] - (min[i] + size[i] / 2)) / (size[i] / 2));
            if (n > best) {
                best = n;
                axis = i;
            }
        }
        boolean high = c[axis] > min[axis] + size[axis] / 2;
        Face face = switch (axis) {
            case 0 -> high ? Face.LEFT : Face.RIGHT;
            case 1 -> high ? Face.BOTTOM : Face.TOP;
            default -> high ? Face.BACK : Face.FRONT;
        };
        int s;
        int t;
        int fw;
        int fh;
        int fu;
        int fv;
        float x1 = min[0] + size[0];
        float z1 = min[2] + size[2];
        switch (face) {
            case TOP -> { fu = net.u() + net.d(); fv = net.v(); fw = net.w(); fh = net.d(); s = (int) Math.floor(cx - min[0]); t = (int) Math.floor(z1 - cz); }
            case BOTTOM -> { fu = net.u() + net.d() + net.w(); fv = net.v(); fw = net.w(); fh = net.d(); s = (int) Math.floor(cx - min[0]); t = (int) Math.floor(z1 - cz); }
            case RIGHT -> { fu = net.u(); fv = net.v() + net.d(); fw = net.d(); fh = net.h(); s = (int) Math.floor(z1 - cz); t = (int) Math.floor(cy - min[1]); }
            case FRONT -> { fu = net.u() + net.d(); fv = net.v() + net.d(); fw = net.w(); fh = net.h(); s = (int) Math.floor(cx - min[0]); t = (int) Math.floor(cy - min[1]); }
            case LEFT -> { fu = net.u() + net.d() + net.w(); fv = net.v() + net.d(); fw = net.d(); fh = net.h(); s = (int) Math.floor(cz - min[2]); t = (int) Math.floor(cy - min[1]); }
            default -> { fu = net.u() + 2 * net.d() + net.w(); fv = net.v() + net.d(); fw = net.w(); fh = net.h(); s = (int) Math.floor(x1 - cx); t = (int) Math.floor(cy - min[1]); }
        }
        s = Math.max(0, Math.min(fw - 1, s));
        t = Math.max(0, Math.min(fh - 1, t));
        boolean covered = false;
        for (int dy = -1; dy <= 1 && !covered; dy++) {
            for (int dx = -1; dx <= 1 && !covered; dx++) {
                int px = s + dx;
                int py = t + dy;
                if (px >= 0 && px < fw && py >= 0 && py < fh && (skin[(fv + py) * 64 + fu + px] >>> 24) != 0) {
                    covered = true;
                }
            }
        }
        if (!covered) {
            return Optional.empty();
        }
        float p = protrusion(attach, face, sizes, slim) - Math.max(0f, outside.apply(face));
        if (p <= 0f) {
            return Optional.empty();
        }
        p += CLEAR; // just past the voxels' outside, so a face of the piece is never in the same plane as theirs (it flickered)
        return Optional.of(switch (face) {
            case TOP -> new float[] {0f, -p, 0f};
            case BOTTOM -> new float[] {0f, p, 0f};
            case FRONT -> new float[] {0f, 0f, -p};
            case BACK -> new float[] {0f, 0f, p};
            case RIGHT -> new float[] {-p, 0f, 0f};
            case LEFT -> new float[] {p, 0f, 0f};
        });
    }

    /** How far a box (min x, y, z, max x, y, z, in the part's pixels) stands off that face of the part (negative: it sinks into the part). */
    public static float outside(String attach, Face face, float[] box) {
        float[] b = PARTS.get(attach);
        if (b == null) {
            return 0f;
        }
        return switch (face) {
            case TOP -> b[1] - box[4];
            case BOTTOM -> box[1] - (b[1] + b[4]);
            case FRONT -> b[2] - box[5];
            case BACK -> box[2] - (b[2] + b[5]);
            case RIGHT -> b[0] - box[3];
            case LEFT -> box[0] - (b[0] + b[3]);
        };
    }

    /** The scale about its centre that turns a cube inflated by {@code inflate} into one inflated by {@link #THIN}. */
    public static Thin thin(float ox, float oy, float oz, float w, float h, float d, float inflate) {
        return new Thin(ox + w / 2, oy + h / 2, oz + d / 2, (w / 2 + THIN) / (w / 2 + inflate), (h / 2 + THIN) / (h / 2 + inflate), (d / 2 + THIN) / (d / 2 + inflate));
    }
}

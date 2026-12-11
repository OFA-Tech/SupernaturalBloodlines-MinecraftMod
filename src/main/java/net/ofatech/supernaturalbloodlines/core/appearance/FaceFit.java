package net.ofatech.supernaturalbloodlines.core.appearance;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.codec.StreamCodec;

/**
 * What a player nudges in the Studio's Face fit section, on top of what was found on their skin: all zeros is automatic. Nine small ints (each -3 to 3, the
 * width and the height 0 to 2), so it travels as nine bytes. {@code gap} moves the eyes apart (positive) or together; {@code leftDx} and {@code rightDx} move one
 * eye; {@code eyeHeight} is how many rows tall the eyes are drawn (0 is what was found). Pure.
 */
public record FaceFit(int eyeRow, int gap, int eyeWidth, int leftDx, int rightDx, int mouthRow, int mouthX, int hairRow, int eyeHeight) {
    public static final int RANGE = 3;
    public static final int COUNT = 9;
    public static final int EYE_ROW = 0;
    public static final int GAP = 1;
    public static final int WIDTH = 2;
    public static final int LEFT_X = 3;
    public static final int RIGHT_X = 4;
    public static final int MOUTH_ROW = 5;
    public static final int MOUTH_X = 6;
    public static final int HAIR_ROW = 7;
    public static final int HEIGHT = 8;
    public static final FaceFit AUTO = new FaceFit(0, 0, 0, 0, 0, 0, 0, 0, 0);

    /** The eight numbers a fit had before the eye height: the height is automatic. */
    public FaceFit(int eyeRow, int gap, int eyeWidth, int leftDx, int rightDx, int mouthRow, int mouthX, int hairRow) {
        this(eyeRow, gap, eyeWidth, leftDx, rightDx, mouthRow, mouthX, hairRow, 0);
    }

    public static final StreamCodec<ByteBuf, FaceFit> STREAM = StreamCodec.of((buf, f) -> {
        for (int i = 0; i < COUNT; i++) {
            buf.writeByte(f.value(i));
        }
    }, buf -> {
        int[] v = new int[COUNT];
        for (int i = 0; i < COUNT; i++) {
            v[i] = buf.readByte();
        }
        return of(v);
    });

    /** A list of numbers: a short one (a fit saved before the eye height had eight) is mended with zeros, a long one cut. */
    public static final Codec<FaceFit> CODEC = Codec.INT.listOf().xmap(list -> {
        int[] v = new int[COUNT];
        for (int i = 0; i < COUNT && i < list.size(); i++) {
            v[i] = list.get(i);
        }
        return of(v);
    }, f -> {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < COUNT; i++) {
            out.add(f.value(i));
        }
        return out;
    });

    private static FaceFit of(int[] v) {
        return new FaceFit(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8]).sanitized();
    }

    private static int clamp(int v) {
        return Math.max(-RANGE, Math.min(RANGE, v));
    }

    public boolean isAuto() {
        return equals(AUTO);
    }

    /** The same fit with every number in range; a width or height below 0 is automatic. */
    public FaceFit sanitized() {
        return new FaceFit(clamp(eyeRow), clamp(gap), Math.max(0, Math.min(2, eyeWidth)), clamp(leftDx), clamp(rightDx), clamp(mouthRow), clamp(mouthX), clamp(hairRow),
                Math.max(0, Math.min(2, eyeHeight)));
    }

    public int value(int index) {
        return switch (index) {
            case EYE_ROW -> eyeRow;
            case GAP -> gap;
            case WIDTH -> eyeWidth;
            case LEFT_X -> leftDx;
            case RIGHT_X -> rightDx;
            case MOUTH_ROW -> mouthRow;
            case MOUTH_X -> mouthX;
            case HAIR_ROW -> hairRow;
            case HEIGHT -> eyeHeight;
            default -> throw new IllegalArgumentException("no number " + index);
        };
    }

    /** This fit with one number changed (and cleaned). */
    public FaceFit with(int index, int v) {
        int[] all = new int[COUNT];
        for (int i = 0; i < COUNT; i++) {
            all[i] = i == index ? v : value(i);
        }
        return of(all);
    }
}

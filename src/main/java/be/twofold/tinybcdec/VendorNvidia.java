package be.twofold.tinybcdec;

final class VendorNvidia {
    private VendorNvidia() {
    }

    static void bc1Palette(int c0, int c1, boolean fourColor, int[] palette, int color3) {
        int r0 = (c0 >>> 11) & 0x1F, g0 = BC1.expand6((c0 >>> 5) & 0x3F), b0 = c0 & 0x1F;
        int r1 = (c1 >>> 11) & 0x1F, g1 = BC1.expand6((c1 >>> 5) & 0x3F), b1 = c1 & 0x1F;

        palette[0] = BC1.bgr(BC1.expand5(r0), g0, BC1.expand5(b0));
        palette[1] = BC1.bgr(BC1.expand5(r1), g1, BC1.expand5(b1));

        if (fourColor) {
            palette[2] = BC1.bgr((((2 * r0) + r1) * 22) >> 3, bc1Green(g0, g1, 80), (((2 * b0) + b1) * 22) >> 3);
            palette[3] = BC1.bgr(((r0 + (2 * r1)) * 22) >> 3, bc1Green(g1, g0, 80), ((b0 + (2 * b1)) * 22) >> 3);
        } else {
            palette[2] = BC1.bgr(((r0 + r1) * 33) >> 3, bc1Green(g0, g1, 128), ((b0 + b1) * 33) >> 3);
            palette[3] = color3;
        }
    }

    private static int bc1Green(int a, int b, int k) {
        int d = b - a;
        return a + ((128 + (k * d) + (d >> 2)) >> 8);
    }

    static void bc3Palette(int a0, int a1, byte[] palette) {
        palette[0] = (byte) a0;
        palette[1] = (byte) a1;

        int diff = a1 - a0;
        if (a0 > a1) {
            palette[2] = (byte) (a0 + bc3ScaleAndRound(36, +diff));
            palette[3] = (byte) (a0 + bc3ScaleAndRound(36, +2 * diff));
            palette[4] = (byte) (a1 + bc3ScaleAndRound(36, -4 * diff));
            palette[5] = (byte) (a0 + bc3ScaleAndRound(36, +4 * diff));
            palette[6] = (byte) (a1 + bc3ScaleAndRound(36, -2 * diff));
            palette[7] = (byte) (a1 + bc3ScaleAndRound(36, -diff));
        } else {
            palette[2] = (byte) (a0 + bc3ScaleAndRound(48, +diff));
            palette[3] = (byte) (a0 + bc3ScaleAndRound(48, +2 * diff));
            palette[4] = (byte) (a1 + bc3ScaleAndRound(48, -2 * diff));
            palette[5] = (byte) (a1 + bc3ScaleAndRound(48, -diff));
            palette[6] = (byte) 0x00;
            palette[7] = (byte) 0xFF;
        }
    }

    private static int bc3ScaleAndRound(int k, int d) {
        return ((k * d) + (d >> 3) + 128) >> 8;
    }

    static void bc4Palette(int a0, int a1, boolean signed, int[] values, byte[] palette) {
        bc4Values(a0, a1, signed, values);
        for (int i = 0; i < 8; i++) {
            int v = values[i];
            palette[i] = (byte) (signed
                ? (v * 32641 + (1 << 30)) >>> 23
                : (v * 255 + 32895) >>> 16);
        }
    }

    static void bc4Palette(int a0, int a1, boolean signed, int[] values, float[] palette) {
        bc4Values(a0, a1, signed, values);
        for (int i = 0; i < 8; i++) {
            int v = values[i];
            palette[i] = signed
                ? (v + 32767) / 65534.0f
                : v / 65535.0f;
        }
    }

    private static void bc4Values(int a0, int a1, boolean signed, int[] palette) {
        int a0e = bc4Expand(a0, signed);
        int a1e = bc4Expand(a1, signed);
        int diff = a1 - a0;

        palette[0] = a0e;
        palette[1] = a1e;
        if (a0 > a1) {
            palette[2] = a0e + (36 * diff);
            palette[3] = a0e + (36 * (diff << 1));
            palette[4] = a1e - (36 * (diff << 2));
            palette[5] = a0e + (36 * (diff << 2));
            palette[6] = a1e - (36 * (diff << 1));
            palette[7] = a1e - (36 * diff);
        } else {
            palette[2] = a0e + (48 * diff);
            palette[3] = a0e + (48 * (diff << 1));
            palette[4] = a1e - (48 * (diff << 1));
            palette[5] = a1e - (48 * diff);
            palette[6] = signed ? -0x7FFF : 0x0000;
            palette[7] = signed ? +0x7FFF : 0xFFFF;
        }
    }

    private static int bc4Expand(int a, boolean signed) {
        if (!signed) {
            return a * 0x0101;
        }
        int m = (Math.abs(a) * 16513) >> 6;
        return (a < 0) ? -m : m;
    }

}

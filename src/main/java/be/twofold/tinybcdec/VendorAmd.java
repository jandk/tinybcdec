package be.twofold.tinybcdec;

final class VendorAmd {
    private VendorAmd() {
    }

    static void bc1Palette(int c0, int c1, boolean fourColor, int[] palette, int color3) {
        int r0 = BC1.expand5((c0 >>> 11) & 0x1F), g0 = BC1.expand6((c0 >>> 5) & 0x3F), b0 = BC1.expand5(c0 & 0x1F);
        int r1 = BC1.expand5((c1 >>> 11) & 0x1F), g1 = BC1.expand6((c1 >>> 5) & 0x3F), b1 = BC1.expand5(c1 & 0x1F);

        palette[0] = BC1.bgr(r0, g0, b0);
        palette[1] = BC1.bgr(r1, g1, b1);

        if (fourColor) {
            palette[2] = BC1.bgr(bc13Lerp(r0, r1, 21), bc13Lerp(g0, g1, 21), bc13Lerp(b0, b1, 21));
            palette[3] = BC1.bgr(bc13Lerp(r0, r1, 43), bc13Lerp(g0, g1, 43), bc13Lerp(b0, b1, 43));
        } else {
            // Simplified, bit exact to `32 * a + 32 * b + 32 >> 6`, divide out 32
            palette[2] = BC1.bgr((r0 + r1 + 1) >> 1, (g0 + g1 + 1) >> 1, (b0 + b1 + 1) >> 1);
            palette[3] = color3;
        }
    }

    static void bc3Palette(int a0, int a1, byte[] palette) {
        palette[0] = (byte) a0;
        palette[1] = (byte) a1;

        if (a0 > a1) {
            palette[2] = (byte) bc13Lerp(a0, a1, +9);
            palette[3] = (byte) bc13Lerp(a0, a1, 18);
            palette[4] = (byte) bc13Lerp(a0, a1, 27);
            palette[5] = (byte) bc13Lerp(a0, a1, 37);
            palette[6] = (byte) bc13Lerp(a0, a1, 46);
            palette[7] = (byte) bc13Lerp(a0, a1, 55);
        } else {
            palette[2] = (byte) bc13Lerp(a0, a1, 13);
            palette[3] = (byte) bc13Lerp(a0, a1, 26);
            palette[4] = (byte) bc13Lerp(a0, a1, 38);
            palette[5] = (byte) bc13Lerp(a0, a1, 51);
            palette[6] = (byte) 0x00;
            palette[7] = (byte) 0xFF;
        }
    }

    private static int bc13Lerp(int a, int b, int w) {
        return (((64 - w) * a) + (w * b) + 32) >> 6;
    }

    static void bc4Palette(int a0, int a1, boolean signed, int[] values, byte[] palette) {
        bc4Values(a0, a1, signed, values);
        for (int i = 0; i < 8; i++) {
            int v = values[i];
            palette[i] = (byte) (signed
                ? (v * 32897 + (1 << 28)) >>> 21
                : (v + 32) >>> 6);
        }
    }

    static void bc4Palette(int a0, int a1, boolean signed, int[] values, float[] palette) {
        bc4Values(a0, a1, signed, values);
        for (int i = 0; i < 8; i++) {
            int v = values[i];
            palette[i] = signed
                ? (v + 8128) / 16256.0f
                : v / 16320.0f;
        }
    }

    private static void bc4Values(int a0, int a1, boolean signed, int[] palette) {
        palette[0] = a0 * 64;
        palette[1] = a1 * 64;
        if (a0 > a1) {
            palette[2] = bc4Lerp(a0, a1, +9);
            palette[3] = bc4Lerp(a0, a1, 18);
            palette[4] = bc4Lerp(a0, a1, 27);
            palette[5] = bc4Lerp(a0, a1, 37);
            palette[6] = bc4Lerp(a0, a1, 46);
            palette[7] = bc4Lerp(a0, a1, 55);
        } else {
            palette[2] = bc4Lerp(a0, a1, 13);
            palette[3] = bc4Lerp(a0, a1, 26);
            palette[4] = bc4Lerp(a0, a1, 38);
            palette[5] = bc4Lerp(a0, a1, 51);
            palette[6] = signed ? -0x1FC0 : 0x0000;
            palette[7] = signed ? +0x1FC0 : 0x3FC0;
        }
    }

    private static int bc4Lerp(int a, int b, int w) {
        return ((64 - w) * a) + (w * b);
    }

}

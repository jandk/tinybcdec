package be.twofold.tinybcdec;

final class VendorIntel {
    private VendorIntel() {
    }

    static void bc1Palette(int c0, int c1, boolean fourColor, int[] palette, int color3) {
        int r0 = BC1.expand5((c0 >>> 11) & 0x1F), g0 = BC1.expand6((c0 >>> 5) & 0x3F), b0 = BC1.expand5(c0 & 0x1F);
        int r1 = BC1.expand5((c1 >>> 11) & 0x1F), g1 = BC1.expand6((c1 >>> 5) & 0x3F), b1 = BC1.expand5(c1 & 0x1F);

        palette[0] = BC1.bgr(r0, g0, b0);
        palette[1] = BC1.bgr(r1, g1, b1);

        if (fourColor) {
            palette[2] = BC1.bgr(bc13Lerp(r0, r1, +85), bc13Lerp(g0, g1, +85), bc13Lerp(b0, b1, +85));
            palette[3] = BC1.bgr(bc13Lerp(r0, r1, 171), bc13Lerp(g0, g1, 171), bc13Lerp(b0, b1, 171));
        } else {
            // Simplified, bit exact to `128 * a + 128 * b + 128 >> 8`, divide out 128
            palette[2] = BC1.bgr((r0 + r1 + 1) >> 1, (g0 + g1 + 1) >> 1, (b0 + b1 + 1) >> 1);
            palette[3] = color3;
        }
    }

    static void bc3Palette(int a0, int a1, byte[] palette) {
        palette[0] = (byte) a0;
        palette[1] = (byte) a1;

        if (a0 > a1) {
            palette[2] = (byte) bc13Lerp(a0, a1, +37);
            palette[3] = (byte) bc13Lerp(a0, a1, +73);
            palette[4] = (byte) bc13Lerp(a0, a1, 110);
            palette[5] = (byte) bc13Lerp(a0, a1, 146);
            palette[6] = (byte) bc13Lerp(a0, a1, 183);
            palette[7] = (byte) bc13Lerp(a0, a1, 219);
        } else {
            palette[2] = (byte) bc13Lerp(a0, a1, +51);
            palette[3] = (byte) bc13Lerp(a0, a1, 102);
            palette[4] = (byte) bc13Lerp(a0, a1, 154);
            palette[5] = (byte) bc13Lerp(a0, a1, 205);
            palette[6] = (byte) 0x00;
            palette[7] = (byte) 0xFF;
        }
    }

    private static int bc13Lerp(int a, int b, int w) {
        return (((256 - w) * a) + (w * b) + 128) >> 8;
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
        palette[0] = bc4Expand(a0 << 8, signed);
        palette[1] = bc4Expand(a1 << 8, signed);
        if (a0 > a1) {
            palette[2] = bc4Expand(bc4Lerp(a0, a1, +9362), signed);
            palette[3] = bc4Expand(bc4Lerp(a0, a1, 18725), signed);
            palette[4] = bc4Expand(bc4Lerp(a0, a1, 28087), signed);
            palette[5] = bc4Expand(bc4Lerp(a0, a1, 37449), signed);
            palette[6] = bc4Expand(bc4Lerp(a0, a1, 46811), signed);
            palette[7] = bc4Expand(bc4Lerp(a0, a1, 56174), signed);
        } else {
            palette[2] = bc4Expand(bc4Lerp(a0, a1, 13107), signed);
            palette[3] = bc4Expand(bc4Lerp(a0, a1, 26214), signed);
            palette[4] = bc4Expand(bc4Lerp(a0, a1, 39322), signed);
            palette[5] = bc4Expand(bc4Lerp(a0, a1, 52429), signed);
            palette[6] = signed ? -0x7FFF : 0x0000;
            palette[7] = signed ? +0x7FFF : 0xFFFF;
        }
    }

    private static int bc4Expand(int t, boolean signed) {
        if (!signed) {
            return t + (t >> 8);
        }
        int m = Math.abs(t);
        m += (m >> 7) + (m >> 14);
        return (t < 0) ? -m : m;
    }

    private static int bc4Lerp(int a, int b, int w) {
        return (((65536 - w) * a) + (w * b) + 128) >> 8;
    }
}

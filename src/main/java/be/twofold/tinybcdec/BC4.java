package be.twofold.tinybcdec;

final class BC4 extends BlockDecoder {
    private static final int BPP = 4;

    private final byte[] palette = new byte[8];
    private final float[] floatPalette = new float[8];
    private final int[] vendorPalette = new int[8];
    private final boolean signed;
    private final Vendor vendor;

    private final int intMul;
    private final int intAdd;
    private final int intShift;
    private final int floatBias;
    private final float floatScale;

    BC4(boolean signed, Vendor vendor) {
        super(BPP, 8);
        this.signed = signed;
        this.vendor = vendor;

        switch (vendor) {
            case INTEL:
            case NVIDIA:
                if (signed) {
                    this.intMul = 32641;
                    this.intAdd = 1 << 30;
                    this.intShift = 23;
                    this.floatBias = 32767;
                    this.floatScale = 65534f;
                } else {
                    this.intMul = 255;
                    this.intAdd = 32895;
                    this.intShift = 16;
                    this.floatBias = 0;
                    this.floatScale = 65535f;
                }
                break;
            case AMD:
                if (signed) {
                    this.intMul = 32897;
                    this.intAdd = 1 << 28;
                    this.intShift = 21;
                    this.floatBias = 8128;
                    this.floatScale = 16256f;
                } else {
                    this.intMul = 1;
                    this.intAdd = 32;
                    this.intShift = 6;
                    this.floatBias = 0;
                    this.floatScale = 16320f;
                }
                break;
            default:
                this.intMul = 0;
                this.intAdd = 0;
                this.intShift = 0;
                this.floatBias = 0;
                this.floatScale = 0f;
                break;
        }
    }

    @Override
    void decodeBlock(byte[] src, int srcPos, byte[] dst, int dstPos, int stride) {
        long block = ByteIO.getLong(src, srcPos);
        byte[] palette = this.palette;

        if (vendor == Vendor.REFERENCE) {
            if (signed) {
                buildPaletteSigned(block, palette);
            } else {
                buildPaletteUnsigned(block, palette);
            }
        } else {
            int[] vendorPalette = this.vendorPalette;
            buildPaletteVendor(block, signed, vendor, vendorPalette);
            for (int i = 0; i < 8; i++) {
                palette[i] = (byte) ((vendorPalette[i] * intMul + intAdd) >>> intShift);
            }
        }

        long indices = block >>> 16;
        for (int y = 0; y < BLOCK_HEIGHT; y++) {
            for (int x = 0; x < BLOCK_WIDTH; x++) {
                int alpha = Byte.toUnsignedInt(palette[(int) indices & (palette.length - 1)]);
                ByteIO.setInt(dst, dstPos + x * BPP, alpha * 0x01_0101 | 0xFF00_0000);
                indices >>>= 3;
            }
            dstPos += stride;
        }
    }

    static void buildPaletteSigned(long block, byte[] palette) {
        int a0 = Math.max(-127, (byte) (block/*  */));
        int a1 = Math.max(-127, (byte) (block >>> 8));

        palette[0] = (byte) scale127(a0);
        palette[1] = (byte) scale127(a1);

        if (a0 > a1) {
            palette[2] = (byte) scale889(6 * a0 + /**/a1);
            palette[3] = (byte) scale889(5 * a0 + 2 * a1);
            palette[4] = (byte) scale889(4 * a0 + 3 * a1);
            palette[5] = (byte) scale889(3 * a0 + 4 * a1);
            palette[6] = (byte) scale889(2 * a0 + 5 * a1);
            palette[7] = (byte) scale889(/**/a0 + 6 * a1);
        } else {
            palette[2] = (byte) scale635(4 * a0 + /**/a1);
            palette[3] = (byte) scale635(3 * a0 + 2 * a1);
            palette[4] = (byte) scale635(2 * a0 + 3 * a1);
            palette[5] = (byte) scale635(/**/a0 + 4 * a1);
            palette[6] = (byte) 0x00;
            palette[7] = (byte) 0xFF;
        }
    }

    private static int scale127(int i) {
        return (i * 129 + 16384) >>> 7;
    }

    private static int scale889(int i) {
        return (i * 75193 + 67108864) >>> 19;
    }

    private static int scale635(int i) {
        return (i * 13159 + 8388708) >>> 16;
    }

    static void buildPaletteUnsigned(long block, byte[] palette) {
        int a0 = (int) (block/*  */) & 0xFF;
        int a1 = (int) (block >>> 8) & 0xFF;

        palette[0] = (byte) a0;
        palette[1] = (byte) a1;

        if (a0 > a1) {
            palette[2] = (byte) scale1785(6 * a0 + /**/a1);
            palette[3] = (byte) scale1785(5 * a0 + 2 * a1);
            palette[4] = (byte) scale1785(4 * a0 + 3 * a1);
            palette[5] = (byte) scale1785(3 * a0 + 4 * a1);
            palette[6] = (byte) scale1785(2 * a0 + 5 * a1);
            palette[7] = (byte) scale1785(/**/a0 + 6 * a1);
        } else {
            palette[2] = (byte) scale1275(4 * a0 + /**/a1);
            palette[3] = (byte) scale1275(3 * a0 + 2 * a1);
            palette[4] = (byte) scale1275(2 * a0 + 3 * a1);
            palette[5] = (byte) scale1275(/**/a0 + 4 * a1);
            palette[6] = (byte) 0x00;
            palette[7] = (byte) 0xFF;
        }
    }

    private static int scale1785(int i) {
        return (i * 585 + 2010) >>> 12;
    }

    private static int scale1275(int i) {
        return (i * 819 + 1893) >>> 12;
    }

    private static void buildPaletteVendor(long block, boolean signed, Vendor vendor, int[] vendorPalette) {
        int a0 = signed ? Math.max(-127, (byte) (block/*  */)) : (int) (block/*  */) & 0xFF;
        int a1 = signed ? Math.max(-127, (byte) (block >>> 8)) : (int) (block >>> 8) & 0xFF;
        if (vendor == Vendor.INTEL) {
            buildPaletteIntel(a0, a1, signed, vendorPalette);
        } else if (vendor == Vendor.AMD) {
            buildPaletteAmd(a0, a1, signed, vendorPalette);
        } else {
            buildPaletteNvidia(a0, a1, signed, vendorPalette);
        }
    }

    private static void buildPaletteIntel(int a0, int a1, boolean signed, int[] palette) {
        palette[0] = intelExpand(a0 << 8, signed);
        palette[1] = intelExpand(a1 << 8, signed);
        if (a0 > a1) {
            palette[2] = intelExpand(intelLerp(a0, a1, +9362), signed);
            palette[3] = intelExpand(intelLerp(a0, a1, 18725), signed);
            palette[4] = intelExpand(intelLerp(a0, a1, 28087), signed);
            palette[5] = intelExpand(intelLerp(a0, a1, 37449), signed);
            palette[6] = intelExpand(intelLerp(a0, a1, 46811), signed);
            palette[7] = intelExpand(intelLerp(a0, a1, 56174), signed);
        } else {
            palette[2] = intelExpand(intelLerp(a0, a1, 13107), signed);
            palette[3] = intelExpand(intelLerp(a0, a1, 26214), signed);
            palette[4] = intelExpand(intelLerp(a0, a1, 39322), signed);
            palette[5] = intelExpand(intelLerp(a0, a1, 52429), signed);
            palette[6] = signed ? -0x7FFF : 0x0000;
            palette[7] = signed ? +0x7FFF : 0xFFFF;
        }
    }

    private static int intelLerp(int a, int b, int w) {
        return (65536 - w) * a + w * b + 128 >> 8;
    }

    private static int intelExpand(int t, boolean signed) {
        if (!signed) {
            return t + (t >> 8);
        }
        int m = Math.abs(t);
        m += (m >> 7) + (m >> 14);
        return t < 0 ? -m : m;
    }

    private static void buildPaletteAmd(int a0, int a1, boolean signed, int[] palette) {
        palette[0] = a0 * 64;
        palette[1] = a1 * 64;
        if (a0 > a1) {
            palette[2] = amdLerp(a0, a1, +9);
            palette[3] = amdLerp(a0, a1, 18);
            palette[4] = amdLerp(a0, a1, 27);
            palette[5] = amdLerp(a0, a1, 37);
            palette[6] = amdLerp(a0, a1, 46);
            palette[7] = amdLerp(a0, a1, 55);
        } else {
            palette[2] = amdLerp(a0, a1, 13);
            palette[3] = amdLerp(a0, a1, 26);
            palette[4] = amdLerp(a0, a1, 38);
            palette[5] = amdLerp(a0, a1, 51);
            palette[6] = signed ? -0x1FC0 : 0x0000;
            palette[7] = signed ? +0x1FC0 : 0x3FC0;
        }
    }

    private static int amdLerp(int a, int b, int w) {
        return (64 - w) * a + w * b;
    }

    private static void buildPaletteNvidia(int a0, int a1, boolean signed, int[] palette) {
        int a0e = nvidiaExpand(a0, signed);
        int a1e = nvidiaExpand(a1, signed);
        int diff = a1 - a0;

        palette[0] = a0e;
        palette[1] = a1e;
        if (a0 > a1) {
            palette[2] = a0e + 36 * (diff);
            palette[3] = a0e + 36 * (diff << 1);
            palette[4] = a1e - 36 * (diff << 2);
            palette[5] = a0e + 36 * (diff << 2);
            palette[6] = a1e - 36 * (diff << 1);
            palette[7] = a1e - 36 * (diff);
        } else {
            palette[2] = a0e + 48 * (diff);
            palette[3] = a0e + 48 * (diff << 1);
            palette[4] = a1e - 48 * (diff << 1);
            palette[5] = a1e - 48 * (diff);
            palette[6] = signed ? -0x7FFF : 0x0000;
            palette[7] = signed ? +0x7FFF : 0xFFFF;
        }
    }

    private static int nvidiaExpand(int a, boolean signed) {
        if (!signed) {
            return a * 0x0101;
        }
        int m = (Math.abs(a) * 16513) >> 6;
        return a < 0 ? -m : m;
    }

    @Override
    void decodeBlock(byte[] src, int srcPos, float[] dst, int dstPos, int stride) {
        long block = ByteIO.getLong(src, srcPos);

        float[] palette = this.floatPalette;
        if (vendor == Vendor.REFERENCE) {
            if (signed) {
                buildPaletteSigned(block, palette);
            } else {
                buildPaletteUnsigned(block, palette);
            }
        } else {
            int[] vendorPalette = this.vendorPalette;
            buildPaletteVendor(block, signed, vendor, vendorPalette);
            for (int i = 0; i < 8; i++) {
                palette[i] = (vendorPalette[i] + floatBias) / floatScale;
            }
        }

        long indices = block >>> 16;
        for (int y = 0; y < BLOCK_HEIGHT; y++) {
            for (int x = 0; x < BLOCK_WIDTH; x++) {
                int pos = dstPos + x * FLOATS_PER_PIXEL;
                float alpha = palette[(int) indices & (palette.length - 1)];
                dst[pos/**/] = alpha;
                dst[pos + 1] = alpha;
                dst[pos + 2] = alpha;
                dst[pos + 3] = +1.0f;
                indices >>>= 3;
            }
            dstPos += stride;
        }
    }

    static long buildPaletteSigned(long block, float[] palette) {
        float a0 = Math.max(-127, (byte) (block/*  */)) * (0.5f / 127.0f) + 0.5f;
        float a1 = Math.max(-127, (byte) (block >>> 8)) * (0.5f / 127.0f) + 0.5f;

        lerpPalette(palette, a0, a1);

        return block >>> 16;
    }

    static long buildPaletteUnsigned(long block, float[] palette) {
        float a0 = ((block/*  */) & 0xFF) * (1.0f / 255.0f);
        float a1 = ((block >>> 8) & 0xFF) * (1.0f / 255.0f);

        lerpPalette(palette, a0, a1);

        return block >>> 16;
    }

    static void lerpPalette(float[] palette, float a0, float a1) {
        palette[0] = a0;
        palette[1] = a1;
        if (a0 > a1) {
            palette[2] = lerp(a0, a1, 1.0f / 7.0f);
            palette[3] = lerp(a0, a1, 2.0f / 7.0f);
            palette[4] = lerp(a0, a1, 3.0f / 7.0f);
            palette[5] = lerp(a0, a1, 4.0f / 7.0f);
            palette[6] = lerp(a0, a1, 5.0f / 7.0f);
            palette[7] = lerp(a0, a1, 6.0f / 7.0f);
        } else {
            palette[2] = lerp(a0, a1, 1.0f / 5.0f);
            palette[3] = lerp(a0, a1, 2.0f / 5.0f);
            palette[4] = lerp(a0, a1, 3.0f / 5.0f);
            palette[5] = lerp(a0, a1, 4.0f / 5.0f);
            palette[6] = 0.0f;
            palette[7] = 1.0f;
        }
    }
}

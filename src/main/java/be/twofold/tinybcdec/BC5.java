package be.twofold.tinybcdec;

final class BC5 extends BlockDecoder {
    private static final int BPP = 4;

    private final byte[] rPalette = new byte[8];
    private final byte[] gPalette = new byte[8];
    private final float[] floatRPalette = new float[8];
    private final float[] floatGPalette = new float[8];
    private final boolean signed;

    BC5(boolean signed) {
        super(BPP, 16);
        this.signed = signed;
    }

    @Override
    void decodeBlock(byte[] src, int srcPos, byte[] dst, int dstPos, int stride) {
        long rBlock = ByteIO.getLong(src, srcPos/**/);
        long gBlock = ByteIO.getLong(src, srcPos + 8);

        byte[] rPalette = this.rPalette;
        byte[] gPalette = this.gPalette;
        if (signed) {
            BC4.buildPaletteSigned(rBlock, rPalette);
            BC4.buildPaletteSigned(gBlock, gPalette);
        } else {
            BC4.buildPaletteUnsigned(rBlock, rPalette);
            BC4.buildPaletteUnsigned(gBlock, gPalette);
        }

        long rIndices = rBlock >>> 16;
        long gIndices = gBlock >>> 16;
        for (int y = 0; y < BLOCK_HEIGHT; y++) {
            for (int x = 0; x < BLOCK_WIDTH; x++) {
                int rAlpha = Byte.toUnsignedInt(rPalette[(int) rIndices & (rPalette.length - 1)]);
                int gAlpha = Byte.toUnsignedInt(gPalette[(int) gIndices & (gPalette.length - 1)]);
                ByteIO.setInt(dst, dstPos + (x * BPP), (gAlpha << 8) | (rAlpha << 16) | 0xFF00_0000);
                rIndices >>>= 3;
                gIndices >>>= 3;
            }
            dstPos += stride;
        }
    }

    @Override
    void decodeBlock(byte[] src, int srcPos, float[] dst, int dstPos, int stride) {
        float[] rPalette = this.floatRPalette;
        float[] gPalette = this.floatGPalette;

        long rIndices, gIndices;
        if (signed) {
            rIndices = BC4.buildPaletteSigned(ByteIO.getLong(src, srcPos/**/), rPalette);
            gIndices = BC4.buildPaletteSigned(ByteIO.getLong(src, srcPos + 8), gPalette);
        } else {
            rIndices = BC4.buildPaletteUnsigned(ByteIO.getLong(src, srcPos/**/), rPalette);
            gIndices = BC4.buildPaletteUnsigned(ByteIO.getLong(src, srcPos + 8), gPalette);
        }

        for (int y = 0; y < BLOCK_HEIGHT; y++) {
            for (int x = 0; x < BLOCK_WIDTH; x++) {
                int pos = dstPos + (x * FLOATS_PER_PIXEL);
                dst[pos/**/] = rPalette[(int) rIndices & (rPalette.length - 1)];
                dst[pos + 1] = gPalette[(int) gIndices & (gPalette.length - 1)];
                dst[pos + 2] = 0.0f;
                dst[pos + 3] = 1.0f;
                rIndices >>>= 3;
                gIndices >>>= 3;
            }
            dstPos += stride;
        }
    }
}

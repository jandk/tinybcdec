package be.twofold.tinybcdec;

final class BC3 extends BlockDecoder {
    private static final int BPP = 4;

    private final BC1 colorDecoder = new BC1(BC1Mode.BC2OR3, Vendor.REFERENCE);
    private final byte[] palette = new byte[8];
    private final float[] floatPalette = new float[8];

    BC3() {
        super(BPP, 16);
    }

    @Override
    void decodeBlock(byte[] src, int srcPos, byte[] dst, int dstPos, int stride) {
        colorDecoder.decodeBlock(src, srcPos + 8, dst, dstPos/**/, stride);
        decodeAlpha(src, srcPos/**/, dst, dstPos + 3, stride);
    }

    @Override
    void decodeBlock(byte[] src, int srcPos, float[] dst, int dstPos, int stride) {
        colorDecoder.decodeBlock(src, srcPos + 8, dst, dstPos/**/, stride);
        decodeAlpha(src, srcPos/**/, dst, dstPos + 3, stride);
    }

    private void decodeAlpha(byte[] src, int srcPos, byte[] dst, int dstPos, int stride) {
        byte[] palette = this.palette;
        long indices = BC4.buildPaletteUnsigned(ByteIO.getLong(src, srcPos), palette);

        for (int y = 0; y < BLOCK_HEIGHT; y++) {
            for (int x = 0; x < BLOCK_WIDTH; x++) {
                byte alpha = palette[(int) indices & (palette.length - 1)];
                dst[dstPos + x * BPP] = alpha;
                indices >>>= 3;
            }
            dstPos += stride;
        }
    }

    private void decodeAlpha(byte[] src, int srcPos, float[] dst, int dstPos, int stride) {
        float[] palette = this.floatPalette;
        long indices = BC4.buildPaletteUnsigned(ByteIO.getLong(src, srcPos), palette);

        for (int y = 0; y < BLOCK_HEIGHT; y++) {
            for (int x = 0; x < BLOCK_WIDTH; x++) {
                float alpha = palette[(int) indices & (palette.length - 1)];
                dst[dstPos + x * FLOATS_PER_PIXEL] = alpha;
                indices >>>= 3;
            }
            dstPos += stride;
        }
    }
}

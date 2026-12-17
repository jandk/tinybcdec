package be.twofold.tinybcdec;

final class BC2 extends BlockDecoder {
    private static final int BPP = 4;

    private final BC1 colorDecoder;

    BC2(Vendor vendor) {
        super(BPP, 16);
        colorDecoder = new BC1(BC1Mode.BC2OR3, vendor);
    }

    @Override
    void decodeBlock(byte[] src, int srcPos, byte[] dst, int dstPos, int stride) {
        colorDecoder.decodeBlock(src, srcPos + 8, dst, dstPos, stride);
        decodeAlpha(src, srcPos, dst, dstPos + 3, stride);
    }

    @Override
    void decodeBlock(byte[] src, int srcPos, float[] dst, int dstPos, int stride) {
        colorDecoder.decodeBlock(src, srcPos + 8, dst, dstPos, stride);
        decodeAlpha(src, srcPos, dst, dstPos + 3, stride);
    }

    private static void decodeAlpha(byte[] src, int srcPos, byte[] dst, int dstPos, int stride) {
        long alphas = ByteIO.getLong(src, srcPos);

        for (int y = 0; y < BLOCK_HEIGHT; y++) {
            for (int x = 0; x < BLOCK_WIDTH; x++) {
                byte alpha = (byte) ((alphas & 0x0F) * 0x11);
                dst[dstPos + x * BPP] = alpha;
                alphas >>>= 4;
            }
            dstPos += stride;
        }
    }

    private static void decodeAlpha(byte[] src, int srcPos, float[] dst, int dstPos, int stride) {
        long alphas = ByteIO.getLong(src, srcPos);

        for (int y = 0; y < BLOCK_HEIGHT; y++) {
            for (int x = 0; x < BLOCK_WIDTH; x++) {
                float alpha = (alphas & 0x0F) / 15.0f;
                dst[dstPos + x * FLOATS_PER_PIXEL] = alpha;
                alphas >>>= 4;
            }
            dstPos += stride;
        }
    }
}

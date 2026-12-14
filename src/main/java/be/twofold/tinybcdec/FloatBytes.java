package be.twofold.tinybcdec;

// Backwards compatibility for float factories
final class FloatBytes extends BlockDecoder {
    private final BlockDecoder decoder;

    FloatBytes(BlockDecoder decoder) {
        super(FLOATS_PER_PIXEL * Float.BYTES, decoder.bytesPerBlock);
        this.decoder = decoder;
    }

    @Override
    void decodeBlock(byte[] src, int srcPos, byte[] dst, int dstPos, int stride) {
        throw new UnsupportedOperationException();
    }

    @Override
    void decodeBlock(byte[] src, int srcPos, float[] dst, int dstPos, int stride) {
        decoder.decodeBlock(src, srcPos, dst, dstPos, stride);
    }
}

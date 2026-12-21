package be.twofold.tinybcdec;

final class VendorRange {
    static final VendorRange UNORM16 = new VendorRange(255, 32895, 16, 0, 65535f);
    static final VendorRange SNORM16 = new VendorRange(32641, 1 << 30, 23, 32767, 65534f);
    static final VendorRange AMD_UNORM = new VendorRange(1, 32, 6, 0, 16320f);
    static final VendorRange AMD_SNORM = new VendorRange(32897, 1 << 28, 21, 8128, 16256f);

    private final int byteScale;
    private final int byteBias;
    private final int byteShift;
    private final int floatOffset;
    private final float floatDivisor;

    VendorRange(int byteScale, int byteBias, int byteShift, int floatOffset, float floatDivisor) {
        this.byteScale = byteScale;
        this.byteBias = byteBias;
        this.byteShift = byteShift;
        this.floatOffset = floatOffset;
        this.floatDivisor = floatDivisor;
    }

    void toBytes(int[] vendorPalette, byte[] palette) {
        for (int i = 0; i < 8; i++) {
            palette[i] = (byte) ((vendorPalette[i] * byteScale + byteBias) >>> byteShift);
        }
    }

    void toFloats(int[] vendorPalette, float[] palette) {
        for (int i = 0; i < 8; i++) {
            palette[i] = (vendorPalette[i] + floatOffset) / floatDivisor;
        }
    }
}

package be.twofold.tinybcdec;

/**
 * Whose decoding results to reproduce for BC1 to BC5.
 * <p>
 * These formats leave some rounding to the implementation, so GPUs differ slightly in their output.
 * The vendors are listed in decreasing order of accuracy.
 *
 * @since 2.1
 */
public enum Vendor {
    /**
     * The exact result, with every value correctly rounded. Matches the Direct3D reference decoder.
     */
    REFERENCE(null, null),

    /**
     * Matches Intel GPUs.
     */
    INTEL(VendorRange.UNORM16, VendorRange.SNORM16),

    /**
     * Matches AMD GPUs, which interpolate with 6-bit weights.
     */
    AMD(VendorRange.AMD_UNORM, VendorRange.AMD_SNORM),

    /**
     * Matches NVIDIA GPUs.
     */
    NVIDIA(VendorRange.UNORM16, VendorRange.SNORM16),
    ;

    private final VendorRange unsignedRange;
    private final VendorRange signedRange;

    Vendor(VendorRange unsignedRange, VendorRange signedRange) {
        this.unsignedRange = unsignedRange;
        this.signedRange = signedRange;
    }

    VendorRange range(boolean signed) {
        return signed ? signedRange : unsignedRange;
    }
}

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
    REFERENCE,

    /**
     * Matches Intel GPUs.
     */
    INTEL,

    /**
     * Matches AMD GPUs, which interpolate with 6-bit weights.
     */
    AMD,

    /**
     * Matches NVIDIA GPUs.
     */
    NVIDIA,
    ;
}

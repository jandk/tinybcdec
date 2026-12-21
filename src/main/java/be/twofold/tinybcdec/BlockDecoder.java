package be.twofold.tinybcdec;

import java.nio.*;

/**
 * This is the main class for decoding block compressed textures.
 * <p>
 * To create a new instance, use one of the static factory methods starting with {@code bc}.
 * <p>
 * To decode an entire image, use the {@link #decode(ByteBuffer, int, int)} or
 * {@link #decode(ByteBuffer, int, int, ByteBuffer, int, int)} method, depending on if you want to
 * allocate a new buffer or use an existing one. Both have longer forms that decode a region instead.
 * <p>
 * Both buffers are used starting at their current position, and when decoding returns, both positions
 * are back where they were. While decoding, the positions may move, so a mark set on either buffer is
 * discarded, and neither buffer may be used by another thread until decoding returns. The byte order of
 * the buffers does not matter and is left as is.
 * <p>
 * The decoders write BGRA at 4 bytes per pixel, except BC6H, which writes RGBA half-floats at 8 bytes
 * per pixel. Passing a {@link FloatBuffer} as the destination writes RGBA floats instead, 4 floats per
 * pixel; mind that those use a different channel order than the byte output. The deprecated {@code Float}
 * factories write the same floats into a {@link ByteBuffer}, at 16 bytes per pixel.
 * <p>
 * <b>Thread safety:</b> instances are not thread-safe, as they keep scratch buffers for decoding.
 * Each thread should use its own decoder instance.
 */
public abstract class BlockDecoder {
    static final int BLOCK_WIDTH = 4;
    static final int BLOCK_HEIGHT = 4;
    static final int FLOATS_PER_PIXEL = 4;
    private static final int CHUNK = 64;
    private static final int FLOAT_PIXEL_BYTES = FLOATS_PER_PIXEL * Float.BYTES;

    final int bytesPerPixel;
    final int bytesPerBlock;
    private final byte[] srcScratch;
    private final byte[] byteScratch;
    private final float[] floatScratch;

    BlockDecoder(int bytesPerPixel, int bytesPerBlock) {
        this.bytesPerPixel = bytesPerPixel;
        this.bytesPerBlock = bytesPerBlock;
        this.srcScratch = new byte[CHUNK * bytesPerBlock];
        this.byteScratch = new byte[CHUNK * BLOCK_WIDTH * BLOCK_HEIGHT * bytesPerPixel];
        this.floatScratch = new float[CHUNK * BLOCK_WIDTH * BLOCK_HEIGHT * FLOATS_PER_PIXEL];
    }

    /**
     * Returns a block decoder for BC1, decoding to BGRA.
     * <p>
     * Equivalent to {@link #bc1(boolean, Vendor)} with {@link Vendor#REFERENCE}.
     *
     * @param opaque Whether the transparent index of a three color block decodes to opaque black.
     * @return The block decoder.
     */
    public static BlockDecoder bc1(boolean opaque) {
        return bc1(opaque, Vendor.REFERENCE);
    }

    /**
     * Returns a block decoder for BC1, decoding to BGRA, reproducing the results of the given vendor.
     *
     * @param opaque Whether the transparent index of a three color block decodes to opaque black.
     * @param vendor Whose decoding results to reproduce.
     * @return The block decoder.
     * @since 2.1
     */
    public static BlockDecoder bc1(boolean opaque, Vendor vendor) {
        return new BC1(opaque ? BC1Mode.OPAQUE : BC1Mode.NORMAL, vendor);
    }

    /**
     * Returns a block decoder for BC1, decoding to RGBA floats.
     *
     * @param opaque Whether the transparent index of a three color block decodes to opaque black.
     * @return The block decoder.
     * @since 2.0
     * @deprecated Use {@link #bc1(boolean)} with a {@link FloatBuffer} destination instead, which gives the same floats.
     */
    @Deprecated(since = "2.1", forRemoval = true)
    public static BlockDecoder bc1Float(boolean opaque) {
        return new FloatBytes(bc1(opaque));
    }

    /**
     * Returns a block decoder for BC2, decoding to BGRA.
     * <p>
     * Equivalent to {@link #bc2(Vendor)} with {@link Vendor#REFERENCE}.
     *
     * @return The block decoder.
     */
    public static BlockDecoder bc2() {
        return bc2(Vendor.REFERENCE);
    }

    /**
     * Returns a block decoder for BC2, decoding to BGRA, reproducing the results of the given vendor.
     *
     * @param vendor Whose decoding results to reproduce.
     * @return The block decoder.
     * @since 2.1
     */
    public static BlockDecoder bc2(Vendor vendor) {
        return new BC2(vendor);
    }

    /**
     * Returns a block decoder for BC2, decoding to RGBA floats.
     *
     * @return The block decoder.
     * @since 2.0
     * @deprecated Use {@link #bc2()} with a {@link FloatBuffer} destination instead, which gives the same floats.
     */
    @Deprecated(since = "2.1", forRemoval = true)
    public static BlockDecoder bc2Float() {
        return new FloatBytes(bc2());
    }

    /**
     * Returns a block decoder for BC3, decoding to BGRA.
     * <p>
     * Equivalent to {@link #bc3(Vendor)} with {@link Vendor#REFERENCE}.
     *
     * @return The block decoder.
     */
    public static BlockDecoder bc3() {
        return bc3(Vendor.REFERENCE);
    }

    /**
     * Returns a block decoder for BC3, decoding to BGRA, reproducing the results of the given vendor.
     *
     * @param vendor Whose decoding results to reproduce.
     * @return The block decoder.
     * @since 2.1
     */
    public static BlockDecoder bc3(Vendor vendor) {
        return new BC3(vendor);
    }

    /**
     * Returns a block decoder for BC3, decoding to RGBA floats.
     *
     * @return The block decoder.
     * @since 2.0
     * @deprecated Use {@link #bc3()} with a {@link FloatBuffer} destination instead, which gives the same floats.
     */
    @Deprecated(since = "2.1", forRemoval = true)
    public static BlockDecoder bc3Float() {
        return new FloatBytes(bc3());
    }

    /**
     * Returns a block decoder for BC4, decoding its single channel to BGRA as gray.
     * <p>
     * Equivalent to {@link #bc4(boolean, Vendor)} with {@link Vendor#REFERENCE}.
     *
     * @param signed Whether to interpret the data as signed or unsigned.
     * @return The block decoder.
     */
    public static BlockDecoder bc4(boolean signed) {
        return bc4(signed, Vendor.REFERENCE);
    }

    /**
     * Returns a block decoder for BC4, decoding its single channel to BGRA as gray, reproducing the results of the
     * given vendor.
     *
     * @param signed Whether to interpret the data as signed or unsigned.
     * @param vendor Whose decoding results to reproduce.
     * @return The block decoder.
     * @since 2.1
     */
    public static BlockDecoder bc4(boolean signed, Vendor vendor) {
        return new BC4(signed, vendor);
    }

    /**
     * Returns a block decoder for BC4, decoding its single channel to RGBA floats as gray.
     *
     * @param signed Whether to interpret the data as signed or unsigned.
     * @return The block decoder.
     * @since 2.0
     * @deprecated Use {@link #bc4(boolean)} with a {@link FloatBuffer} destination instead, which gives the same floats.
     */
    @Deprecated(since = "2.1", forRemoval = true)
    public static BlockDecoder bc4Float(boolean signed) {
        return new FloatBytes(bc4(signed));
    }

    /**
     * Returns a block decoder for BC5, decoding its two channels to the red and green of BGRA.
     * <p>
     * Equivalent to {@link #bc5(boolean, Vendor)} with {@link Vendor#REFERENCE}.
     *
     * @param signed Whether to interpret the data as signed or unsigned.
     * @return The block decoder.
     */
    public static BlockDecoder bc5(boolean signed) {
        return bc5(signed, Vendor.REFERENCE);
    }

    /**
     * Returns a block decoder for BC5, decoding its two channels to the red and green of BGRA, reproducing the
     * results of the given vendor.
     *
     * @param signed Whether to interpret the data as signed or unsigned.
     * @param vendor Whose decoding results to reproduce.
     * @return The block decoder.
     * @since 2.1
     */
    public static BlockDecoder bc5(boolean signed, Vendor vendor) {
        return new BC5(signed, vendor);
    }

    /**
     * Returns a block decoder for BC5, decoding its two channels to the red and green of RGBA floats.
     *
     * @param signed Whether to interpret the data as signed or unsigned.
     * @return The block decoder.
     * @since 2.0
     * @deprecated Use {@link #bc5(boolean)} with a {@link FloatBuffer} destination instead, which gives the same floats.
     */
    @Deprecated(since = "2.1", forRemoval = true)
    public static BlockDecoder bc5Float(boolean signed) {
        return new FloatBytes(bc5(signed));
    }

    /**
     * Returns a block decoder for BC6H, decoding to RGBA half-floats with alpha set to 1.0.
     *
     * @param signed Whether to interpret the data as signed or unsigned.
     * @return The block decoder.
     */
    public static BlockDecoder bc6h(boolean signed) {
        return new BC6H(signed);
    }

    /**
     * Returns a block decoder for BC6H, decoding to RGBA floats.
     * <p>
     * Unlike {@link #bc6h(boolean)}, which leaves the half-floats as they come out of the block,
     * this widens each channel to a full float, so the result needs no conversion.
     *
     * @param signed Whether to interpret the data as signed or unsigned.
     * @return The block decoder.
     * @since 2.0
     * @deprecated Use {@link #bc6h(boolean)} with a {@link FloatBuffer} destination instead, which gives the same floats.
     */
    @Deprecated(since = "2.1", forRemoval = true)
    public static BlockDecoder bc6hFloat(boolean signed) {
        return new FloatBytes(new BC6H(signed));
    }

    /**
     * Returns a block decoder for BC7, decoding to BGRA.
     *
     * @return The block decoder.
     */
    public static BlockDecoder bc7() {
        return new BC7();
    }

    /**
     * Returns a block decoder for BC7, decoding to RGBA floats.
     *
     * @return The block decoder.
     * @since 2.0
     * @deprecated Use {@link #bc7()} with a {@link FloatBuffer} destination instead, which gives the same floats.
     */
    @Deprecated(since = "2.1", forRemoval = true)
    public static BlockDecoder bc7Float() {
        return new FloatBytes(new BC7());
    }

    abstract void decodeBlock(byte[] src, int srcPos, byte[] dst, int dstPos, int stride);

    abstract void decodeBlock(byte[] src, int srcPos, float[] dst, int dstPos, int stride);

    /**
     * Decodes an entire image, allocating a new buffer as the destination.
     * <p>
     * The destination is a heap buffer of {@link #decodedByteSize(int, int)} bytes, positioned at 0.
     *
     * @param src       The source data.
     * @param srcWidth  The width of the source image.
     * @param srcHeight The height of the source image.
     * @return The newly allocated decoded image, a heap buffer positioned at 0.
     * @throws IllegalArgumentException  If the width or height is less than or equal to 0,
     *                                   or if the decoded image would not fit in a single buffer.
     * @throws IndexOutOfBoundsException If the source data is too small.
     */
    public ByteBuffer decode(ByteBuffer src, int srcWidth, int srcHeight) {
        ByteBuffer dst = ByteBuffer
            .allocate(decodedByteSize(srcWidth, srcHeight))
            .order(ByteOrder.LITTLE_ENDIAN);
        decode(src, srcWidth, srcHeight, dst, srcWidth, srcHeight);
        return dst;
    }

    /**
     * Decodes an entire image into an existing buffer, cropping to the destination's dimensions.
     * <p>
     * Equivalent to {@link #decode(ByteBuffer, int, int, ByteBuffer, int, int, int, int, int, int)}
     * with both origins at 0, 0.
     *
     * @param src       The source data.
     * @param srcWidth  The width of the source image.
     * @param srcHeight The height of the source image.
     * @param dst       The destination data, which must have room for the entire destination image.
     * @param dstWidth  The width of the destination image.
     * @param dstHeight The height of the destination image.
     * @throws IllegalArgumentException  If any width or height is less than or equal to 0.
     * @throws IndexOutOfBoundsException If the destination is larger than the source, in which case
     *                                   there is nothing to fill the remainder with, or if the source
     *                                   or destination data is too small. A destination smaller than
     *                                   the source is fine, and crops to the top left.
     * @throws ReadOnlyBufferException   If the destination is read-only.
     */
    public void decode(ByteBuffer src, int srcWidth, int srcHeight, ByteBuffer dst, int dstWidth, int dstHeight) {
        decode(
            src, srcWidth, srcHeight,
            dst, dstWidth, dstHeight,
            0, 0, 0, 0
        );
    }

    /**
     * Decodes from a point in the source image to a point in the destination image, filling the rest
     * of the destination.
     * <p>
     * Equivalent to {@link #decode(ByteBuffer, int, int, ByteBuffer, int, int, int, int, int, int, int, int)}
     * with a region of {@code dstWidth - dstX} x {@code dstHeight - dstY}.
     * <p>
     * Because the region fills the destination, this is meant for a destination that is already the
     * size of the region you want, such as a single tile. A destination as large as the source
     * combined with a non-zero {@code srcX} or {@code srcY} does not work, as the source runs out
     * before the destination is full; use the general form to state a smaller region explicitly.
     *
     * @param src       The source data.
     * @param srcWidth  The width of the entire source image.
     * @param srcHeight The height of the entire source image.
     * @param dst       The destination data, which must have room for the entire destination image.
     * @param dstWidth  The width of the entire destination image.
     * @param dstHeight The height of the entire destination image.
     * @param srcX      The x-coordinate in the source image to decode from.
     * @param srcY      The y-coordinate in the source image to decode from.
     * @param dstX      The x-coordinate in the destination image to decode to.
     * @param dstY      The y-coordinate in the destination image to decode to.
     * @throws IllegalArgumentException  If any width or height is less than or equal to 0.
     * @throws IndexOutOfBoundsException If either region falls outside of its image, or if either
     *                                   buffer has less remaining than its entire image requires.
     * @throws ReadOnlyBufferException   If the destination is read-only.
     * @since 2.0
     */
    public void decode(
        ByteBuffer src, int srcWidth, int srcHeight,
        ByteBuffer dst, int dstWidth, int dstHeight,
        int srcX, int srcY, int dstX, int dstY
    ) {
        decode(
            src, srcWidth, srcHeight,
            dst, dstWidth, dstHeight,
            srcX, srcY, dstX, dstY,
            dstWidth - dstX, dstHeight - dstY
        );
    }

    /**
     * Decodes a region of one image into a region of another.
     * <p>
     * This is the general form, of which the shorter overloads are special cases. The two images are
     * described by their full dimensions, and the region to decode by its origin in each image plus a
     * shared {@code width} and {@code height}. Both buffers must hold their entire image, not just the
     * region, since the dimensions are what determine where a row starts.
     *
     * @param src       The source buffer containing the encoded image data.
     * @param srcWidth  The width of the entire source image.
     * @param srcHeight The height of the entire source image.
     * @param dst       The destination buffer where the decoded image data will be stored.
     * @param dstWidth  The width of the entire destination image.
     * @param dstHeight The height of the entire destination image.
     * @param srcX      The x-coordinate in the source image to decode from.
     * @param srcY      The y-coordinate in the source image to decode from.
     * @param dstX      The x-coordinate in the destination image to decode to.
     * @param dstY      The y-coordinate in the destination image to decode to.
     * @param width     The width of the region to decode.
     * @param height    The height of the region to decode.
     * @throws IllegalArgumentException  If any width or height is less than or equal to 0.
     * @throws IndexOutOfBoundsException If either region falls outside of its image, or if either
     *                                   buffer has less remaining than its entire image requires.
     * @throws ReadOnlyBufferException   If the destination is read-only.
     * @since 2.0
     */
    public void decode(
        ByteBuffer src, int srcWidth, int srcHeight,
        ByteBuffer dst, int dstWidth, int dstHeight,
        int srcX, int srcY, int dstX, int dstY,
        int width, int height
    ) {
        validate(
            src, srcWidth, srcHeight,
            dst, dstWidth, dstHeight, bytesPerPixel,
            srcX, srcY, dstX, dstY,
            width, height
        );

        if (bytesPerPixel == FLOAT_PIXEL_BYTES) {
            // Floats as bytes, for the *Float factories. Goes through the float path, and goes away with them
            FloatBuffer floats = dst.duplicate().order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer();
            decodeRegion(src, srcWidth, floats, dstWidth, true, srcX, srcY, dstX, dstY, width, height);
        } else {
            decodeRegion(src, srcWidth, dst, dstWidth, false, srcX, srcY, dstX, dstY, width, height);
        }
    }

    /**
     * Decodes an entire image into an existing float buffer, as RGBA floats, cropping to the destination's dimensions.
     * <p>
     * Equivalent to {@link #decode(ByteBuffer, int, int, FloatBuffer, int, int, int, int, int, int)}
     * with both origins at 0, 0.
     *
     * @param src       The source data.
     * @param srcWidth  The width of the source image.
     * @param srcHeight The height of the source image.
     * @param dst       The destination data, which must have room for the entire destination image, at 4 floats per pixel.
     * @param dstWidth  The width of the destination image.
     * @param dstHeight The height of the destination image.
     * @throws IllegalArgumentException  If any width or height is less than or equal to 0.
     * @throws IndexOutOfBoundsException If the destination is larger than the source, or if the source or destination data is too small.
     * @throws ReadOnlyBufferException   If the destination is read-only.
     * @since 2.1
     */
    public void decode(ByteBuffer src, int srcWidth, int srcHeight, FloatBuffer dst, int dstWidth, int dstHeight) {
        decode(
            src, srcWidth, srcHeight,
            dst, dstWidth, dstHeight,
            0, 0, 0, 0
        );
    }

    /**
     * Decodes from a point in the source image to a point in the destination float buffer, as RGBA floats,
     * filling the rest of the destination.
     * <p>
     * Equivalent to {@link #decode(ByteBuffer, int, int, FloatBuffer, int, int, int, int, int, int, int, int)}
     * with a region of {@code dstWidth - dstX} x {@code dstHeight - dstY}.
     *
     * @param src       The source data.
     * @param srcWidth  The width of the entire source image.
     * @param srcHeight The height of the entire source image.
     * @param dst       The destination data, which must have room for the entire destination image, at 4 floats per pixel.
     * @param dstWidth  The width of the entire destination image.
     * @param dstHeight The height of the entire destination image.
     * @param srcX      The x-coordinate in the source image to decode from.
     * @param srcY      The y-coordinate in the source image to decode from.
     * @param dstX      The x-coordinate in the destination image to decode to.
     * @param dstY      The y-coordinate in the destination image to decode to.
     * @throws IllegalArgumentException  If any width or height is less than or equal to 0.
     * @throws IndexOutOfBoundsException If either region falls outside of its image, or if either buffer has less remaining than its entire image requires.
     * @throws ReadOnlyBufferException   If the destination is read-only.
     * @since 2.1
     */
    public void decode(
        ByteBuffer src, int srcWidth, int srcHeight,
        FloatBuffer dst, int dstWidth, int dstHeight,
        int srcX, int srcY, int dstX, int dstY
    ) {
        decode(
            src, srcWidth, srcHeight,
            dst, dstWidth, dstHeight,
            srcX, srcY, dstX, dstY,
            dstWidth - dstX, dstHeight - dstY
        );
    }

    /**
     * Decodes a region of one image into a region of a float buffer, as RGBA floats.
     * <p>
     * This is the float counterpart of
     * {@link #decode(ByteBuffer, int, int, ByteBuffer, int, int, int, int, int, int, int, int)}, and works
     * the same way, except that the destination holds 4 floats per pixel. The channel order is RGBA, for
     * every format. Each channel is normalized to the range 0 to 1, except for BC6H, which is already
     * floating point and is widened from half-floats.
     *
     * @param src       The source buffer containing the encoded image data.
     * @param srcWidth  The width of the entire source image.
     * @param srcHeight The height of the entire source image.
     * @param dst       The destination buffer where the decoded image data will be stored, at 4 floats per pixel.
     * @param dstWidth  The width of the entire destination image.
     * @param dstHeight The height of the entire destination image.
     * @param srcX      The x-coordinate in the source image to decode from.
     * @param srcY      The y-coordinate in the source image to decode from.
     * @param dstX      The x-coordinate in the destination image to decode to.
     * @param dstY      The y-coordinate in the destination image to decode to.
     * @param width     The width of the region to decode.
     * @param height    The height of the region to decode.
     * @throws IllegalArgumentException  If any width or height is less than or equal to 0.
     * @throws IndexOutOfBoundsException If either region falls outside of its image, or if either buffer has less remaining than its entire image requires.
     * @throws ReadOnlyBufferException   If the destination is read-only.
     * @since 2.1
     */
    public void decode(
        ByteBuffer src, int srcWidth, int srcHeight,
        FloatBuffer dst, int dstWidth, int dstHeight,
        int srcX, int srcY, int dstX, int dstY,
        int width, int height
    ) {
        validate(
            src, srcWidth, srcHeight,
            dst, dstWidth, dstHeight, FLOATS_PER_PIXEL,
            srcX, srcY, dstX, dstY,
            width, height
        );
        decodeRegion(src, srcWidth, dst, dstWidth, true, srcX, srcY, dstX, dstY, width, height);
    }

    private void validate(
        ByteBuffer src, int srcWidth, int srcHeight,
        Buffer dst, int dstWidth, int dstHeight, int dstUnits,
        int srcX, int srcY, int dstX, int dstY,
        int width, int height
    ) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("width (" + width + ") or height (" + height + ") is not positive");
        }
        validateRegion("src", srcX, srcY, srcWidth, srcHeight, width, height);
        validateRegion("dst", dstX, dstY, dstWidth, dstHeight, width, height);

        if (src.remaining() < encodedByteSize(srcWidth, srcHeight)) {
            throw new IndexOutOfBoundsException("Not enough data in src buffer");
        }
        if (dst.remaining() < toIntSize((long) dstWidth * dstHeight * dstUnits, dstWidth, dstHeight)) {
            throw new IndexOutOfBoundsException("Not enough data in dst buffer");
        }
        if (dst.isReadOnly()) {
            throw new ReadOnlyBufferException();
        }
    }

    private void decodeRegion(
        ByteBuffer src, int srcWidth,
        Buffer dst, int dstWidth, boolean floats,
        int srcX, int srcY, int dstX, int dstY,
        int width, int height
    ) {
        int units = floats ? FLOATS_PER_PIXEL : bytesPerPixel;
        int srcBlocksW = (srcWidth + (BLOCK_WIDTH - 1)) / BLOCK_WIDTH;
        int dstStride = dstWidth * units;
        int srcOff = src.position();
        int dstOff = dst.position();
        try {
            for (int y = 0; y < height; ) {
                int blockY = (srcY + y) % BLOCK_HEIGHT;
                int rows = Math.min(BLOCK_HEIGHT - blockY, height - y);
                int srcRowPos = srcOff + (srcY + y) / BLOCK_HEIGHT * srcBlocksW * bytesPerBlock;

                for (int x = 0; x < width; ) {
                    int blockX = (srcX + x) % BLOCK_WIDTH;
                    int srcPos = srcRowPos + (srcX + x) / BLOCK_WIDTH * bytesPerBlock;
                    int dstPos = dstOff + ((dstY + y) * dstWidth + (dstX + x)) * units;

                    if (blockX == 0 && x + BLOCK_WIDTH <= width && rows == BLOCK_HEIGHT) {
                        int n = Math.min(CHUNK, (width - x) / BLOCK_WIDTH);
                        decodeRun(src, srcPos, n, dst, floats, units, dstPos, dstStride);
                        x += n * BLOCK_WIDTH;
                    } else {
                        int cols = Math.min(BLOCK_WIDTH - blockX, width - x);
                        decodePartial(src, srcPos, dst, floats, units, dstPos, dstStride, blockX, blockY, rows, cols);
                        x += cols;
                    }
                }
                y += rows;
            }
        } finally {
            src.position(srcOff);
            dst.position(dstOff);
        }
    }

    private void decodeRun(
        ByteBuffer src, int srcPos, int n,
        Buffer dst, boolean floats, int units, int dstPos, int dstStride
    ) {
        byte[] srcArray;
        int srcArrayPos;
        if (src.hasArray()) {
            srcArray = src.array();
            srcArrayPos = src.arrayOffset() + srcPos;
        } else {
            src.position(srcPos);
            src.get(srcScratch, 0, n * bytesPerBlock);
            srcArray = srcScratch;
            srcArrayPos = 0;
        }

        int blockUnits = BLOCK_WIDTH * units;
        if (dst.hasArray()) {
            decodeBlocks(srcArray, srcArrayPos, n, dst.array(), dst.arrayOffset() + dstPos, blockUnits, dstStride, floats);
        } else {
            Object scratch = floats ? floatScratch : byteScratch;
            int stride = n * blockUnits;
            decodeBlocks(srcArray, srcArrayPos, n, scratch, 0, blockUnits, stride, floats);
            putRows(dst, dstPos, dstStride, scratch, 0, stride, BLOCK_HEIGHT, stride, floats);
        }
    }

    private void decodePartial(
        ByteBuffer src, int srcPos,
        Buffer dst, boolean floats, int units, int dstPos, int dstStride,
        int blockX, int blockY, int rows, int cols
    ) {
        src.position(srcPos);
        src.get(srcScratch, 0, bytesPerBlock);

        Object scratch = floats ? floatScratch : byteScratch;
        int stride = BLOCK_WIDTH * units;
        decodeBlocks(srcScratch, 0, 1, scratch, 0, stride, stride, floats);

        int scratchPos = blockY * stride + blockX * units;
        putRows(dst, dstPos, dstStride, scratch, scratchPos, stride, rows, cols * units, floats);
    }

    private void decodeBlocks(
        byte[] src, int srcPos, int n,
        Object dst, int dstPos, int blockUnits, int stride, boolean floats
    ) {
        if (floats) {
            float[] d = (float[]) dst;
            for (int i = 0; i < n; i++) {
                decodeBlock(src, srcPos + i * bytesPerBlock, d, dstPos + i * blockUnits, stride);
            }
        } else {
            byte[] d = (byte[]) dst;
            for (int i = 0; i < n; i++) {
                decodeBlock(src, srcPos + i * bytesPerBlock, d, dstPos + i * blockUnits, stride);
            }
        }
    }

    private static void putRows(
        Buffer dst, int dstPos, int dstStride,
        Object src, int srcPos, int srcStride, int rows, int length, boolean floats
    ) {
        for (int row = 0; row < rows; row++) {
            dst.position(dstPos + row * dstStride);
            if (floats) {
                ((FloatBuffer) dst).put((float[]) src, srcPos + row * srcStride, length);
            } else {
                ((ByteBuffer) dst).put((byte[]) src, srcPos + row * srcStride, length);
            }
        }
    }

    /**
     * Returns the size in bytes that is required to store an encoded image with the given width and height.
     * <p>
     * This is the size of the block compressed source data, rounded up to whole 4x4 blocks. It is the
     * minimum a source buffer must have remaining to decode an image of this size.
     *
     * @param width  the width of the image
     * @param height the height of the image
     * @return the size in bytes of the encoded image
     * @throws IllegalArgumentException If the width or height is less than or equal to 0,
     *                                  or if the encoded image would not fit in a single buffer.
     * @see #decodedByteSize(int, int)
     * @since 2.0
     */
    public int encodedByteSize(int width, int height) {
        checkDimensions(width, height);
        long widthInBlocks = ((long) width + (BLOCK_WIDTH - 1)) / BLOCK_WIDTH;
        long heightInBlocks = ((long) height + (BLOCK_HEIGHT - 1)) / BLOCK_HEIGHT;
        return toIntSize(widthInBlocks * heightInBlocks * bytesPerBlock, width, height);
    }

    /**
     * Returns the size in bytes that is required to store a decoded image with the given width and height.
     * <p>
     * This is exactly {@code width * height} pixels, with no block rounding, since a partial block only
     * contributes the pixels that fall inside the image. It is the size {@link #decode(ByteBuffer, int, int)}
     * allocates, and the minimum a destination buffer must have remaining.
     *
     * @param width  the width of the image
     * @param height the height of the image
     * @return the size in bytes of the decoded image
     * @throws IllegalArgumentException If the width or height is less than or equal to 0,
     *                                  or if the decoded image would not fit in a single buffer.
     * @see #encodedByteSize(int, int)
     * @since 2.0
     */
    public int decodedByteSize(int width, int height) {
        checkDimensions(width, height);
        return toIntSize((long) width * height * bytesPerPixel, width, height);
    }

    private static void checkDimensions(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("width (" + width + ") or height (" + height + ") is not positive");
        }
    }

    private static int toIntSize(long size, int width, int height) {
        if (size > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("An image of " + width + " x " + height + " does not fit in a single buffer");
        }
        return (int) size;
    }

    private static void validateRegion(String label, int x, int y, int w, int h, int width, int height) {
        if (x < 0 || y < 0) {
            throw new IndexOutOfBoundsException(label + " x (" + x + ") or y (" + y + ") is negative");
        }
        if (w <= 0 || h <= 0) {
            throw new IllegalArgumentException(label + " width (" + w + ") or height (" + h + ") is not positive");
        }
        if (width > w - x || height > h - y) {
            throw new IndexOutOfBoundsException(label + " region (" + x + ", " + y + ", " + width + ", " + height + ") is outside of the region (" + w + ", " + h + ")");
        }
    }

    static float lerp(float a, float b, float t) {
        return t * (b - a) + a;
    }
}

package be.twofold.tinybcdec;

import org.junit.jupiter.api.*;

import java.io.*;
import java.nio.*;
import java.util.*;

import static org.assertj.core.api.Assertions.*;

class BlockDecoderTest {

    @Test
    void testPartialBlock() throws IOException {
        ByteBuffer src = BCTestUtils.readResource("/bc4u-part.dds");

        ByteBuffer actual = BlockDecoder.bc4(false)
            .decode(src.position(BCTestUtils.DDS_HEADER_SIZE), 157, 119);
        ByteBuffer expected = BCTestUtils.readPng("/bc4u-part.png", false);

        assertThat(actual).isEqualTo(expected);
    }

    @Test
    void testPartialBlockCrop() throws IOException {
        ByteBuffer src = BCTestUtils.readResource("/bc4u-part.dds");
        ByteBuffer expected = BCTestUtils.readPng("/bc4u-part.png", false);

        // Add a bit of chaos for everything
        int srcWidth = 157;
        int srcHeight = 119;
        int dstOffset = 31;

        ByteBuffer dst = ByteBuffer.allocate((8 * 8 + dstOffset) * 4);
        BlockDecoder decoder = BlockDecoder.bc4(false);
        for (int h = 1; h <= 8; h++) {
            for (int w = 1; w <= 8; w++) {
                decoder.decode(src.position(BCTestUtils.DDS_HEADER_SIZE), srcWidth, srcHeight, dst.position(dstOffset), w, h);

                for (int y = 0; y < h; y++) {
                    for (int x = 0; x < w; x++) {
                        int dstByte = dstOffset + (y * w + x) * 4;
                        int srcByte = (y * srcWidth + x) * 4;
                        for (int c = 0; c < 4; c++) {
                            assertThat(dst.get(dstByte + c)).isEqualTo(expected.get(srcByte + c));
                        }
                    }
                }
            }
        }
    }

    @Test
    void testPartialBlockCropExtra() throws IOException {
        ByteBuffer src = BCTestUtils.readResource("/bc4u-part.dds");
        ByteBuffer expected = BCTestUtils.readPng("/bc4u-part.png", false);

        int srcWidth = 157;
        int srcHeight = 119;
        int dstOffset = 31;

        ByteBuffer dst = ByteBuffer.allocate((8 * 8 + dstOffset) * 4);
        BlockDecoder decoder = BlockDecoder.bc4(false);

        // Test all offsets between 0 and 8
        for (int srcY = 1; srcY < 8; srcY++) {
            for (int srcX = 1; srcX < 8; srcX++) {
                int w = 8;
                int h = 8;
                decoder.decode(
                    src.position(BCTestUtils.DDS_HEADER_SIZE), srcWidth, srcHeight,
                    dst.position(dstOffset), w, h,
                    srcX, srcY, 0, 0
                );

                for (int y = 0; y < h; y++) {
                    for (int x = 0; x < w; x++) {
                        int dstByte = dstOffset + (y * w + x) * 4;
                        int srcByte = ((srcY + y) * srcWidth + (srcX + x)) * 4;
                        for (int c = 0; c < 4; c++) {
                            assertThat(dst.get(dstByte + c)).isEqualTo(expected.get(srcByte + c));
                        }
                    }
                }
            }
        }
    }

    @Test
    void testDecodeIgnoresBufferOrder() {
        Random random = new Random(0);
        int width = 13; // Deliberately not block aligned, to cover partial blocks too
        int height = 7;

        for (BlockDecoder decoder : decoders()) {
            byte[] encoded = new byte[decoder.encodedByteSize(width, height)];
            random.nextBytes(encoded);
            int decodedSize = width * height * decoder.bytesPerPixel;

            ByteBuffer heapDst = ByteBuffer.allocate(decodedSize).order(ByteOrder.LITTLE_ENDIAN);
            decoder.decode(ByteBuffer.wrap(encoded).order(ByteOrder.LITTLE_ENDIAN), width, height, heapDst, width, height);

            ByteBuffer directSrc = ByteBuffer.allocateDirect(encoded.length).put(encoded).clear();
            ByteBuffer directDst = ByteBuffer.allocateDirect(decodedSize);
            assertThat(directSrc.order()).isEqualTo(ByteOrder.BIG_ENDIAN);
            decoder.decode(directSrc, width, height, directDst, width, height);

            assertThat(directDst).isEqualTo(heapDst);
            assertThat(directSrc.order()).isEqualTo(ByteOrder.BIG_ENDIAN);
            assertThat(directDst.order()).isEqualTo(ByteOrder.BIG_ENDIAN);
        }
    }

    @Test
    void testFloatBufferMatchesFloatByteOutput() {
        Random random = new Random(0);
        int width = 13; // Deliberately not block aligned, to cover partial blocks too
        int height = 7;
        int floatCount = width * height * 4;

        List<BlockDecoder> floatDecoders = floatDecoders();
        List<BlockDecoder> decoders = decoders();
        for (int i = 0; i < decoders.size(); i++) {
            BlockDecoder floatDecoder = floatDecoders.get(i);
            BlockDecoder decoder = decoders.get(i);
            byte[] encoded = new byte[decoder.encodedByteSize(width, height)];
            random.nextBytes(encoded);
            FloatBuffer expected = floatDecoder.decode(ByteBuffer.wrap(encoded), width, height)
                .order(ByteOrder.LITTLE_ENDIAN)
                .asFloatBuffer();

            // Array backed, decoded straight in
            FloatBuffer heap = FloatBuffer.allocate(floatCount);
            decoder.decode(ByteBuffer.wrap(encoded), width, height, heap, width, height);
            assertThat(heap).isEqualTo(expected);

            // Array backed with an array offset
            FloatBuffer sliced = FloatBuffer.wrap(new float[floatCount + 5], 5, floatCount).slice();
            decoder.decode(ByteBuffer.wrap(encoded), width, height, sliced, width, height);
            assertThat(sliced).isEqualTo(expected);

            // No array on either side, decoded via scratch
            FloatBuffer direct = ByteBuffer.allocateDirect(floatCount * Float.BYTES).asFloatBuffer();
            decoder.decode(ByteBuffer.wrap(encoded).asReadOnlyBuffer(), width, height, direct, width, height);
            assertThat(direct).isEqualTo(expected);
        }
    }

    @SuppressWarnings("removal") // Only to test them against the FloatBuffer path, until they are removed
    private static List<BlockDecoder> floatDecoders() {
        return List.of(
            BlockDecoder.bc1Float(false), BlockDecoder.bc1Float(true),
            BlockDecoder.bc2Float(), BlockDecoder.bc3Float(),
            BlockDecoder.bc4Float(false), BlockDecoder.bc4Float(true),
            BlockDecoder.bc5Float(false), BlockDecoder.bc5Float(true),
            BlockDecoder.bc6hFloat(false), BlockDecoder.bc6hFloat(true),
            BlockDecoder.bc7Float()
        );
    }

    private static List<BlockDecoder> decoders() {
        return List.of(
            BlockDecoder.bc1(false), BlockDecoder.bc1(true),
            BlockDecoder.bc2(), BlockDecoder.bc3(),
            BlockDecoder.bc4(false), BlockDecoder.bc4(true),
            BlockDecoder.bc5(false), BlockDecoder.bc5(true),
            BlockDecoder.bc6h(false), BlockDecoder.bc6h(true),
            BlockDecoder.bc7()
        );
    }

    @Test
    void testValidation() {
        assertThatIllegalArgumentException()
            .isThrownBy(() -> BlockDecoder.bc1(false)
                .decode(null, 0, 256))
            .withMessage("width (0) or height (256) is not positive");

        assertThatIllegalArgumentException()
            .isThrownBy(() -> BlockDecoder.bc1(false)
                .decode(null, 256, 0))
            .withMessage("width (256) or height (0) is not positive");
    }

    @Test
    void testValidationOverflow() {
        BlockDecoder decoder = BlockDecoder.bc1(false);

        // A region whose x + width wraps must not pass as "inside" the source
        assertThatExceptionOfType(IndexOutOfBoundsException.class)
            .isThrownBy(() -> decoder.decode(
                ByteBuffer.allocate(8), 4, 4,
                ByteBuffer.allocate(4 * 4 * 4), 4, 4,
                Integer.MAX_VALUE - 3, 0, 0, 0,
                4, 4));

        // A destination whose size overflows an int must not pass as "big enough"
        assertThatIllegalArgumentException()
            .isThrownBy(() -> decoder.decode(
                ByteBuffer.allocate(8), 4, 4,
                ByteBuffer.allocate(16), 65536, 16384,
                0, 0, 0, 0,
                4, 4));

        // encodedByteSize must never report a negative or otherwise nonsensical size
        assertThatIllegalArgumentException().isThrownBy(() -> decoder.encodedByteSize(65536, 65536));
        assertThatIllegalArgumentException().isThrownBy(() -> decoder.encodedByteSize(-8, -8));
        assertThatIllegalArgumentException().isThrownBy(() -> decoder.encodedByteSize(0, 0));
    }

    @Test
    void testValidationRejectsReadOnlyDestination() {
        BlockDecoder decoder = BlockDecoder.bc1(false);
        ByteBuffer src = ByteBuffer.allocate(decoder.encodedByteSize(8, 8));
        ByteBuffer dst = ByteBuffer.allocate(8 * 8 * 4).asReadOnlyBuffer();

        assertThatExceptionOfType(ReadOnlyBufferException.class)
            .isThrownBy(() -> decoder.decode(src, 8, 8, dst, 8, 8));

        // Rejected up front, so the buffers are untouched
        assertThat(src.order()).isEqualTo(ByteOrder.BIG_ENDIAN);
        assertThat(dst.order()).isEqualTo(ByteOrder.BIG_ENDIAN);
    }

}

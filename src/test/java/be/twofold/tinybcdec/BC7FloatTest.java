package be.twofold.tinybcdec;

import org.junit.jupiter.api.*;

import java.io.*;
import java.nio.*;

import static org.assertj.core.api.Assertions.*;

class BC7FloatTest {

    private final BlockDecoder decoder = BlockDecoder.bc7();

    @Test
    void testBC7() throws IOException {
        ByteBuffer src = BCTestUtils.readResource("/bc7.dds");

        FloatBuffer actual = BCTestUtils.decodeFloats(decoder, src.position(BCTestUtils.DDS_HEADER_SIZE), 256, 256);
        ByteBuffer expected = BCTestUtils.readPng("/bc7.png", true);

        BCTestUtils.assertBufferEqualsFloats(actual, expected);
    }

    @Test
    void testBC7InvalidBlock() {
        ByteBuffer src = ByteBuffer.allocate(16);
        FloatBuffer actual = BCTestUtils.decodeFloats(decoder, src, 4, 4);

        assertThat(actual).isEqualTo(FloatBuffer.allocate(16 * 4));
    }

    @Test
    void testMatchesByteDecoderExactly() throws IOException {
        ByteBuffer src = BCTestUtils.readResource("/bc7.dds");

        ByteBuffer bgra = decoder.decode(src.position(BCTestUtils.DDS_HEADER_SIZE), 256, 256);
        FloatBuffer floats = BCTestUtils.decodeFloats(decoder, src.position(BCTestUtils.DDS_HEADER_SIZE), 256, 256);

        for (int i = 0; i < 256 * 256; i++) {
            int packed = bgra.getInt(i * 4);
            assertThat(floats.get(i * 4/**/)).isEqualTo(((packed >>> 16) & 0xFF) / 255.0f);
            assertThat(floats.get(i * 4 + 1)).isEqualTo(((packed >>> +8) & 0xFF) / 255.0f);
            assertThat(floats.get(i * 4 + 2)).isEqualTo(((packed /*  */) & 0xFF) / 255.0f);
            assertThat(floats.get(i * 4 + 3)).isEqualTo(((packed >>> 24) & 0xFF) / 255.0f);
        }
    }

}

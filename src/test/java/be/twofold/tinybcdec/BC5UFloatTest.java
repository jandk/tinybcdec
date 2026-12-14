package be.twofold.tinybcdec;

import org.junit.jupiter.api.*;

import java.io.*;
import java.nio.*;

class BC5UFloatTest {

    private final BlockDecoder decoder = BlockDecoder.bc5(false);

    @Test
    void testBC5U() throws IOException {
        ByteBuffer src = BCTestUtils.readResource("/bc5u.dds");

        FloatBuffer actual = BCTestUtils.decodeFloats(decoder, src.position(BCTestUtils.DDS_HEADER_SIZE), 256, 256);
        ByteBuffer expected = BCTestUtils.readPng("/bc5u.png", true);

        BCTestUtils.assertBufferEqualsFloats(actual, expected);
    }

}

package be.twofold.tinybcdec;

import org.junit.jupiter.api.*;

import java.io.*;
import java.nio.*;

class BC5SFloatTest {

    private final BlockDecoder decoder = BlockDecoder.bc5(true);

    @Test
    void testBC5S() throws IOException {
        ByteBuffer src = BCTestUtils.readResource("/bc5s.dds");

        FloatBuffer actual = BCTestUtils.decodeFloats(decoder, src.position(BCTestUtils.DDS_HEADER_SIZE), 256, 256);
        ByteBuffer expected = BCTestUtils.readPng("/bc5s.png", true);

        BCTestUtils.assertBufferEqualsFloats(actual, expected);
    }

}

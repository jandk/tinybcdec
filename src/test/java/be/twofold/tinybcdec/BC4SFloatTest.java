package be.twofold.tinybcdec;

import org.junit.jupiter.api.*;

import java.io.*;
import java.nio.*;

class BC4SFloatTest {

    private final BlockDecoder decoder = BlockDecoder.bc4(true);

    @Test
    void testBC4S() throws IOException {
        ByteBuffer src = BCTestUtils.readResource("/bc4s.dds");

        FloatBuffer actual = BCTestUtils.decodeFloats(decoder, src.position(BCTestUtils.DDS_HEADER_SIZE), 256, 256);
        ByteBuffer expected = BCTestUtils.readPng("/bc4s.png", true);

        BCTestUtils.assertBufferEqualsFloats(actual, expected);
    }

}

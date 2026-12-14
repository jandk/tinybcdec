package be.twofold.tinybcdec;

import org.junit.jupiter.api.*;

import java.io.*;
import java.nio.*;

class BC1FloatTest {

    private final BlockDecoder decoder = BlockDecoder.bc1(false);

    @Test
    void testBC1() throws IOException {
        ByteBuffer src = BCTestUtils.readResource("/bc1a.dds");

        FloatBuffer actual = BCTestUtils.decodeFloats(decoder, src.position(BCTestUtils.DDS_HEADER_SIZE), 256, 256);
        ByteBuffer expected = BCTestUtils.readPng("/bc1a.png", true);

        BCTestUtils.assertBufferEqualsFloats(actual, expected);
    }

    @Test
    void testBC1NoAlpha() throws IOException {
        ByteBuffer src = BCTestUtils.readResource("/bc1.dds");

        FloatBuffer actual = BCTestUtils.decodeFloats(decoder, src.position(BCTestUtils.DDS_HEADER_SIZE), 256, 256);
        ByteBuffer expected = BCTestUtils.readPng("/bc1.png", true);

        BCTestUtils.assertBufferEqualsFloats(actual, expected);
    }

}

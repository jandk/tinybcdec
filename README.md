# tinybcdec

[![GitHub Actions Workflow Status](https://img.shields.io/github/actions/workflow/status/jandk/tinybcdec/maven.yml?logo=github)](https://github.com/jandk/tinybcdec/actions/workflows/maven.yml)
[![Maven Central Version](https://img.shields.io/maven-central/v/be.twofold/tinybcdec?logo=apachemaven)](https://central.sonatype.com/artifact/be.twofold/tinybcdec)
[![License](https://img.shields.io/github/license/jandk/tinybcdec)](https://opensource.org/licenses/MIT)

## Description

TinyBCDec is a tiny library for decoding block compressed texture formats. It's written in pure Java (11+), without any
dependencies, with a focus on speed and accuracy.

Currently, the following formats are supported:

- BC1 (DXT1)
- BC2 (DXT3)
- BC3 (DXT5)
- BC4 (ATI1)
- BC5 (ATI2)
- BC6H
- BC7

## Output format

Every format except BC6H is decoded as BGRA, 4 bytes per pixel. Read as little endian integers, that is AWT's
`TYPE_INT_ARGB` layout, so the result can go straight into a `BufferedImage` without a channel swap.

- BC1, BC2, BC3 and BC7 fill all four channels.
- BC4 is a single channel, expanded to gray: blue, green and red all get the value, alpha is 255.
- BC5 is two channels: red and green carry the data, blue is 0 and alpha is 255.
- BC6H is the exception: it is decoded as RGBA in little endian half-float (8 bytes per pixel), in that channel order
  rather than BGRA, with alpha set to 1.0.

Every format can also be decoded to floats, by passing a `FloatBuffer` as the destination. This writes RGBA
single-precision floats, 4 floats per pixel. Mind the channel order: float output is RGBA, like BC6H, and not BGRA like
the byte output.

- BC1 through BC5 and BC7 carry the same channels as their byte output, normalized to the range 0 to 1.
- BC6H is already floating point, so each half-float channel is only widened to a full float.

The factory methods ending in `Float` are the older way to get the same floats, written into a `ByteBuffer` at 16
bytes per pixel. They are deprecated, and will be removed in a future version.

## Usage

Using the library is straightforward, all you need is the compressed data, and the format of the data.

The following features are present:

- Partial decodes: The width and height do not need to be a multiple of the block size (4 in this case). The output
  width and height can be smaller than the input, and the library will handle this.
- BC6H: BC6H is decoded to a little endian half-float RGBA buffer, 8 bytes per pixel.
- Float output: pass a `FloatBuffer` as the destination to decode straight to RGBA floats, 4 per pixel, so there is
  no conversion pass afterwards.
- Vendor matching: reproduce the exact output of Intel, AMD or NVIDIA GPUs for BC1 through BC5.

The library provides the `BlockDecoder` class, which can be used to decode. A new instance is created by one of the
static factory methods. You can let the library create a new buffer, or pass an existing one to save allocations.

After construction, decoders produce no heap allocations during decoding, apart from the result buffer when you let the
library create one. Internal working state is pre-allocated and reused across calls. Note that this also means instances
are **not thread-safe**: each thread must use its own decoder instance.

The source is a `ByteBuffer`, the destination a `ByteBuffer` for byte output or a `FloatBuffer` for float output. Both
are used starting at their current position, and when decoding returns, both positions are back where they were. In
between, the positions do move, so a mark set on either buffer is discarded, and neither buffer may be used by another
thread until the call returns. The byte order of the buffers does not matter, and is left as is.

Given `src` is the compressed data, positioned at the start of the blocks, the following snippet decodes a BC1 texture
into a newly allocated buffer.

```java
import be.twofold.tinybcdec.*;

BlockDecoder decoder = BlockDecoder.bc1(true);
ByteBuffer result = decoder.decode(src, 256, 256);
```

To decode into a buffer you already have, pass it along with its dimensions. There is no return value.

```java
decoder.decode(src, 256, 256, dst, 256, 256);
```

The destination may be smaller than the source, in which case the image is cropped to the top left. It may not be
larger, as there would be nothing to fill the remainder with.

```java
decoder.decode(src, 256, 256, dst, 64, 64); // the top left 64x64 pixels
```

To decode somewhere other than the top left, add the source and destination coordinates. The region decoded is whatever
is left of the destination, which makes this the form to use when the destination is already the size of the region you
want, such as a single tile.

```java
decoder.decode(src, 256, 256, tile, 64, 64, 128, 64, 0, 0); // the 64x64 tile at (128, 64)
```

The general form takes the region size explicitly, and is the only way to decode into part of a larger destination.

```java
decoder.decode(
    src, 256,256,     // source buffer and its dimensions
    dst, 256,256,     // destination buffer and its dimensions
    128, 64, 0, 0,    // decode from (128, 64) to (0, 0)
    64,64             // decoding a 64x64 region
);
```

Both buffers must hold their entire image, not just the region, since the dimensions are what determine where a row
starts. `encodedByteSize(width, height)` and `decodedByteSize(width, height)` return the sizes required, in bytes. A
float destination needs `width * height * 4` floats.

## Matching a GPU

BC1 through BC5 leave part of the rounding to the implementation, so GPUs from different vendors decode the same
block to slightly different values. By default the library returns the exact result, with every value correctly
rounded. If you need the output of a specific GPU instead, for example to compare against a capture or a rendered
frame, pass a `Vendor`:

```java
BlockDecoder decoder = BlockDecoder.bc1(true, Vendor.NVIDIA);
```

- `Vendor.REFERENCE` is the exact result, and the default.
- `Vendor.INTEL`, `Vendor.AMD` and `Vendor.NVIDIA` match that vendor's hardware bit for bit, for both byte and float
  output. I verified this against every endpoint combination, captured on an Intel Core i3-1315U, an AMD Radeon 780M
  and an NVIDIA RTX 5090.

The vendor formulas are the ones Fabian Giesen published in
[GPU BCn decoding](https://fgiesen.wordpress.com/2021/10/04/gpu-bcn-decoding/) in 2021, and current hardware still
decodes exactly that way.

Signed BC4 and BC5 are mapped from -1..1 to 0..1, like the regular output, so use `value * 2 - 1` to get back to the
range a GPU returns.

There is one known difference: for unsigned BC4 and BC5, AMD's float output is off by one in the last bit for about
0.08% of its internal values. The library returns the correctly rounded float there. The post describes the same
last-bit quirk for AMD.

BC6H and BC7 are specified exactly, so every GPU agrees, and their factories have no vendor parameter.

## Converting to an image

The BGRA output maps directly onto the common image types, so these snippets need no per-pixel work. They apply to the
byte output only, not to BC6H or float output, whose floating point output does not fit either.

For an AWT `BufferedImage`, the bytes are `TYPE_INT_ARGB` when read as little endian integers:

```java
ByteBuffer bgra = decoder.decode(src, width, height);
BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
int[] pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
bgra.order(ByteOrder.LITTLE_ENDIAN).asIntBuffer().get(pixels);
```

For a JavaFX `Image`, the bytes are straight-alpha BGRA, which is `PixelFormat.getByteBgraInstance()`:

```java
ByteBuffer bgra = decoder.decode(src, width, height);
WritableImage image = new WritableImage(width, height);
image.getPixelWriter().setPixels(
    0,0,width, height,
    PixelFormat.getByteBgraInstance(),bgra,width *4);
```

The float output takes a little more work, as there is no ready made image type for it. This is BC6H, but any decoder
works the same way when given a `FloatBuffer`, since they all produce four floats per pixel:

```java
float[] pixels = new float[width * height * 4];
BlockDecoder.bc6h(false).decode(src, width, height, FloatBuffer.wrap(pixels), width, height);

// AWT only deals in the 0 to 1 range, so anything outside it has to go before drawing.
for (int i = 0; i < pixels.length; i++) {
    pixels[i] = Math.max(0.0f, Math.min(1.0f, pixels[i])); // Or Math.clamp
}

ColorModel colorModel = new ComponentColorModel(
    ColorSpace.getInstance(ColorSpace.CS_LINEAR_RGB), // or CS_sRGB
    true, false, Transparency.TRANSLUCENT, DataBuffer.TYPE_FLOAT);
WritableRaster raster = Raster.createWritableRaster(
    new PixelInterleavedSampleModel(
        DataBuffer.TYPE_FLOAT, width, height, 4, width * 4, new int[]{0, 1, 2, 3}),
    new DataBufferFloat(pixels, pixels.length), null);
BufferedImage image = new BufferedImage(colorModel, raster, false, null);
```

That clamp is not optional. BC6H is a high dynamic range format, so channels regularly go above 1.0, and a linear
`ComponentColorModel` looks colors up in a table sized for the 0 to 1 range. Drawing an image with values outside it
throws an `ArrayIndexOutOfBoundsException`, rather than clamping. Clamping flattens everything brighter than white, so
tone map instead if the highlights matter.

## Upgrading from 2.0

Version 2.1 is a drop-in replacement for most code. The byte output is identical.

- The factory methods ending in `Float` are deprecated, and will be removed. Pass a `FloatBuffer` to the regular
  decoder instead.
- The float output of BC1 through BC5 can differ in the last bits, as it is now correctly rounded.
- Buffer positions move while decoding, and are restored afterwards. A mark is discarded, and a buffer can't be shared
  between threads during a decode.

## Upgrading from 1.0

Version 2.0 changed both the API and the output, so it is not a drop-in replacement.

- Buffers are a `ByteBuffer` instead of a `byte[]`, and the `srcPos` and `dstPos` parameters are gone. Reading and
  writing start at the buffer's own position, so `decode(data, offset, width, height)` becomes
  `decode(buffer.position(offset), width, height)`.
- The 8 bit output is BGRA, where it used to be RGBA. BC6H is unaffected, its half-float output was and stays RGBA.
  So if your red and blue channels seem swapped, this is why.
- `byteSize` is split into `encodedByteSize` and `decodedByteSize`, for the source and the destination respectively.
- `decodeBlock` is no longer public. Never really useful, and no validation.

Version 2.0 also added float output, and decoding is quite a bit faster: BC5 by about 30% and BC7 by about 20%.

## Performance

I've done some performance testing, and the library is quite fast.

Some quick benchmarks, decoding a 256x256 texture on a Ryzen 5950X with Oracle Java 25 (MP/s stands for megapixels per
second):

- BC1: ~1000MP/s
- BC2: ~650MP/s
- BC3: ~550MP/s
- BC4: ~1100MP/s
- BC5: ~550MP/s
- BC6: ~150MP/s
- BC7: ~200MP/s

These numbers are just an estimate, and can vary depending on the hardware and the JVM.

To give you an idea, this means about 17 ms to decode a 4096x4096 texture in BC1, and about 110 ms for BC6 or 85 ms for
BC7.

## Accuracy

A final note on accuracy, the library is tested against the output of DirectXTex. I generated images, encoded them,
decoded them again and compared the output. The output is identical, except for signed BC4 and BC5, which are
different by a small amount. This is due to the way they are handled in DirectXTex, which is different from the
unsigned code path. As far as I can test, the values are correct on my side. A bug has been filed.

This is done by using fixed point arithmetic for BC1 through 5. Check out
[GenerateRescale.java](https://github.com/jandk/tinybcdec/blob/main/src/test/java/be/twofold/tinybcdec/GenerateRescale.java)
for how these scale factors are calculated. My unsigned results all line up with what
[bcdec](https://github.com/iOrange/bcdec/) does.

The reference float output is exact as well: every value is a single, correctly rounded division of an integer by the
format's maximum, not a rounded byte divided by 255.

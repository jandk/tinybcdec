package be.twofold.tinybcdec;

final class BC {
    private BC() {
    }

    static int lerp6(int a, int b, int w) {
        return (((64 - w) * a) + (w * b) + 32) >> 6;
    }

    static int lerp8(int a, int b, int w) {
        return (((256 - w) * a) + (w * b) + 128) >> 8;
    }
}

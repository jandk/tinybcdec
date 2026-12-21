package be.twofold.tinybcdec;

final class BC {
    private BC() {
    }

    static int bgr(int r, int g, int b) {
        return b | g << 8 | r << 16 | 0xFF000000;
    }

    static int expand5(int i) {
        return i << 3 | i >> 2;
    }

    static int expand6(int i) {
        return i << 2 | i >> 4;
    }
}

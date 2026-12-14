package be.twofold.tinybcdec;

import java.lang.invoke.*;
import java.nio.*;

final class ByteIO {
    private static final VarHandle VH_INT_LE = MethodHandles.byteArrayViewVarHandle(int[].class, ByteOrder.LITTLE_ENDIAN);
    private static final VarHandle VH_LONG_LE = MethodHandles.byteArrayViewVarHandle(long[].class, ByteOrder.LITTLE_ENDIAN);

    private ByteIO() {
    }

    static int getInt(byte[] array, int offset) {
        return (int) VH_INT_LE.get(array, offset);
    }

    static long getLong(byte[] array, int offset) {
        return (long) VH_LONG_LE.get(array, offset);
    }

    static void setInt(byte[] array, int offset, int value) {
        VH_INT_LE.set(array, offset, value);
    }

    static void setLong(byte[] array, int offset, long value) {
        VH_LONG_LE.set(array, offset, value);
    }
}

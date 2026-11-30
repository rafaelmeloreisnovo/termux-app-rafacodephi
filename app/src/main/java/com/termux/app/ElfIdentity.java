package com.termux.app;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;

/** Bounded ELF header identity check, not a loader or execution proof. */
public final class ElfIdentity {
    private ElfIdentity() {}
    public static boolean matches(File file, String abi) {
        byte[] h = new byte[64];
        try (FileInputStream in = new FileInputStream(file)) {
            int n = 0;
            while (n < h.length) {
                int read = in.read(h, n, h.length - n);
                if (read <= 0) break;
                n += read;
            }
            return matches(h, n, abi);
        } catch (IOException | SecurityException e) { return false; }
    }
    private static int u16(byte[] h, int at) { return (h[at] & 255) | ((h[at+1] & 255) << 8); }
    static boolean matches(byte[] h, int n, String abi) {
        int cls, machine;
        if ("arm64-v8a".equals(abi)) { cls=2; machine=183; }
        else if ("armeabi-v7a".equals(abi)) { cls=1; machine=40; }
        else if ("x86_64".equals(abi)) { cls=2; machine=62; }
        else if ("x86".equals(abi)) { cls=1; machine=3; }
        else return false;
        int size = cls == 1 ? 52 : 64;
        if (n < size || h.length < size || h[0] != 0x7f || h[1] != 'E' || h[2] != 'L' || h[3] != 'F'
            || h[4] != cls || h[5] != 1 || h[6] != 1 || u16(h,18) != machine
            || h[20] != 1 || h[21] != 0 || h[22] != 0 || h[23] != 0
            || u16(h,cls == 1 ? 40 : 52) != size) return false;
        int type = u16(h,16);
        return type == 2 || type == 3;
    }
}

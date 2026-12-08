// SPDX-License-Identifier: GPL-3.0-only
// RAFCODEPHI — differential host harness, not core; COPYING.
import com.termux.app.rafmatrix.RAFMatrixEngine;
public final class RAFMatrixDump {
    public static void main(String[] args) {
        int[] a=new int[64];
        a[0]=0x10000;a[1]=0x20000;a[2]=0x30000;a[3]=0x40000;a[4]=0x10000;a[7]=0x10000;
        int[] p={1,0,0,8,2,2,0,0, 2,8,4,12,2,2,0,0, 3,8,4,16,2,2,0,0,
            4,8,4,20,2,2,0,0, 5,8,0,24,2,2,0,1, 6,8,0,28,2,2,0,0,
            7,8,4,32,2,2,2,0, 8,32,0,36,2,2,0,0};
        if(RAFMatrixEngine.RAFexecute(p,8,a)!=0)throw new AssertionError();
        for(int v:a)System.out.printf("%08x%n",v); // Cold host output only.
    }
}

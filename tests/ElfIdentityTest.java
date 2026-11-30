package com.termux.app;
public final class ElfIdentityTest {
    static void require(boolean ok) { if (!ok) throw new AssertionError(); }
    static byte[] elf(int cls, int machine) {
        byte[] h = new byte[64]; h[0]=127; h[1]='E'; h[2]='L'; h[3]='F'; h[4]=(byte)cls; h[5]=1; h[6]=1;
        h[16]=3; h[18]=(byte)machine; h[20]=1; h[cls==1?40:52]=(byte)(cls==1?52:64); return h;
    }
    public static void main(String[] args) {
        byte[] arm=elf(1,40), a64=elf(2,183);
        require(ElfIdentity.matches(arm,52,"armeabi-v7a"));
        require(ElfIdentity.matches(a64,64,"arm64-v8a"));
        require(ElfIdentity.matches(elf(1,3),52,"x86"));
        require(ElfIdentity.matches(elf(2,62),64,"x86_64"));
        require(!ElfIdentity.matches(arm,52,"arm64-v8a"));
        require(!ElfIdentity.matches(a64,4,"arm64-v8a"));
        require(!ElfIdentity.matches(a64,64,"unknown"));
        a64[5]=2; require(!ElfIdentity.matches(a64,64,"arm64-v8a"));
        a64[5]=1; a64[16]=1; require(!ElfIdentity.matches(a64,64,"arm64-v8a"));
        System.out.println("ELF_HEADER_IDENTITY=PASS_SCOPED 9 cases");
    }
}

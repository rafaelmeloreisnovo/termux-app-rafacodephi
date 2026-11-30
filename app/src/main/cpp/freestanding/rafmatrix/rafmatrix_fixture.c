/* SPDX-License-Identifier: GPL-3.0-only */
/* RAFCODEPHI / RAFAELIA — common synthetic wire fixture; COPYING. */
#include "rafmatrix.h" /* Authorial ABI. */
int RAFfixture(RAFu32 *a,RAFu32 cap){ /* Caller-owned test arena. */
    static const RAFu32 p[]={1,0,0,8,2,2,0,0, 2,8,4,12,2,2,0,0, 3,8,4,16,2,2,0,0,
        4,8,4,20,2,2,0,0, 5,8,0,24,2,2,0,1, 6,8,0,28,2,2,0,0,
        7,8,4,32,2,2,2,0, 8,32,0,36,2,2,0,0}; /* Same wire input, independent C implementation. */
    if(!a||cap<64)return RAF_ERR_ARGUMENT; /* Test envelope. */
    for(RAFu32 i=0;i<64;++i)a[i]=0; /* Initialization. */
    a[0]=0x10000;a[1]=0x20000;a[2]=0x30000;a[3]=0x40000; /* A. */
    a[4]=0x10000;a[7]=0x10000; /* Identity. */
    if(RAFexecute(p,64,a,cap))return -10; /* Pipeline. */
    for(RAFu32 i=0;i<4;++i){ /* Independent expected values. */
        if(a[8+i]!=a[i]||a[12+i]!=(a[i]^a[4+i])||a[16+i]!=a[i]+a[4+i]||a[24+i]!=(a[i]<<1)||a[32+i]!=a[i])return -11; /* Five leaves. */
    } /* End checks. */
    if(a[20]!=a[0]||a[21]||a[22]||a[23]!=a[3])return -12; /* Q16. */
    if(a[28]!=a[0]||a[29]!=a[2]||a[30]!=a[1]||a[31]!=a[3])return -13; /* Transpose. */
    if(a[36]!=RAFcrcWords(a,4))return -14; /* CRC consistency. */
    /* Tail and vector path: separate small arena, no overlap with pipeline output. */
    RAFu32 tail[32]; /* Caller-owned local test data, not hot path. */
    const RAFu32 ops[]={1,0,0,8,1,7,0,0, 2,8,0,16,1,7,0,0, 3,8,0,24,1,7,0,0}; /* Seven words exercise 4+3 lanes. */
    for(RAFu32 i=0;i<32;++i)tail[i]=0xdeadbeefu; /* Canary and input. */
    for(RAFu32 i=0;i<7;++i)tail[i]=0xffffffffu-i; /* Wrap-sensitive values. */
    if(RAFexecute(ops,24,tail,32))return -15; /* Execute. */
    for(RAFu32 i=0;i<7;++i)if(tail[8+i]!=tail[i]||tail[16+i]!=0||tail[24+i]!=tail[i]+tail[i])return -16; /* Exact results. */
    if(tail[7]!=0xdeadbeefu||tail[15]!=0xdeadbeefu||tail[23]!=0xdeadbeefu||tail[31]!=0xdeadbeefu)return -17; /* No tail overwrite. */
    return 0; /* Scope: synthetic fixture. */
} /* End fixture. */

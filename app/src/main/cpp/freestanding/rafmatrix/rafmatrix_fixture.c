/* SPDX-License-Identifier: GPL-3.0-only */
/* RAFCODEPHI / RAFAELIA — common synthetic wire fixture; COPYING. */
/* RAF ABI declaration snapshot: verified against rafmatrix.h in build gate. */
/* SPDX-License-Identifier: GPL-3.0-only */
/* RAFCODEPHI / RAFAELIA — RAFMatrix C ABI v1, new implementation; COPYING. */
#ifndef RAFMATRIX_L0_H
#define RAFMATRIX_L0_H
typedef __UINT32_TYPE__ RAFu32; /* Exact-width compiler type. */
typedef __UINT64_TYPE__ RAFu64; /* Unsigned modular intermediate. */
typedef __INT64_TYPE__ RAFi64; /* Signed fixed-point intermediate. */
_Static_assert(sizeof(RAFu32)==4 && sizeof(RAFu64)==8,"RAF ABI width"); /* Width gate. */
enum { RAF_COPY=0x01,RAF_XOR=0x02,RAF_ADD=0x03,RAF_QMUL=0x04,RAF_ROT=0x05,
       RAF_TRANSPOSE=0x06,RAF_MATMUL=0x07,RAF_CRC=0x08 }; /* Shared wire opcodes, not a shared implementation. */
enum { RAF_OK=0,RAF_ERR_ARGUMENT=-1,RAF_ERR_OPCODE=-2,RAF_ERR_RANGE=-3,
       RAF_ERR_ALIAS=-4,RAF_ERR_BUDGET=-5 }; /* Typed terminal status. */
RAFu32 RAFqmul(RAFu32 a,RAFu32 b); /* Q16 signed, floor then wrap. */
RAFu32 RAFrotate(RAFu32 a,RAFu32 n); /* Word rotation. */
RAFu32 RAFcrcWords(const RAFu32 *a,RAFu32 n); /* CRC32C little-endian words. */
int RAFexecute(const RAFu32 *program,RAFu32 words,RAFu32 *arena,RAFu32 capacity); /* Exclusive caller-owned spans; program disjoint. */
int RAFfixture(RAFu32 *arena,RAFu32 capacity); /* Synthetic fixture only. */
#endif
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

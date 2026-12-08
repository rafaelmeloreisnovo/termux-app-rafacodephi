/* SPDX-License-Identifier: GPL-3.0-only */
/* RAFCODEPHI / RAFAELIA — RAFMatrix C word leaf; COPYING. */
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
RAFu32 RAFqmul(RAFu32 a,RAFu32 b){ /* Sign extension explicit, no signed overflow. */
    RAFi64 x=(RAFi64)a-((RAFi64)(a>>31)<<32); /* Decode two's complement. */
    RAFi64 y=(RAFi64)b-((RAFi64)(b>>31)<<32); /* Decode two's complement. */
    return (RAFu32)(((RAFu64)(x*y))>>16); /* Low 32 bits of floor arithmetic shift. */
} /* End fixed-point. */
RAFu32 RAFrotate(RAFu32 a,RAFu32 n){ /* Shift counts always defined. */
    n&=31u; /* Normalize. */
    return (a<<n)|(a>>((0u-n)&31u)); /* Rotate. */
} /* End rotate. */
RAFu32 RAFcrcWords(const RAFu32 *a,RAFu32 n){ /* Caller validated span. */
    RAFu32 z=~0u; /* Initial CRC. */
    for(RAFu32 i=0;i<n;++i){ /* Words. */
        z^=a[i]; /* LE bit ordering. */
        for(RAFu32 j=0;j<32;++j) z=(z>>1)^(0x82F63B78u&(0u-(z&1u))); /* Castagnoli. */
    } /* End words. */
    return ~z; /* Finalization. */
} /* End checksum. */

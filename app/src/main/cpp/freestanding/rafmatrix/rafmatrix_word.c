/* SPDX-License-Identifier: GPL-3.0-only */
/* RAFCODEPHI / RAFAELIA — RAFMatrix C word leaf; COPYING. */
#include "rafmatrix.h" /* Only authorial header. */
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

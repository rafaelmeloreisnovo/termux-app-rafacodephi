/* SPDX-License-Identifier: GPL-3.0-only */
/* RAFCODEPHI — hosted C test boundary; COPYING. */
#include "rafmatrix.h"
#include <stdio.h> /* Only test host, not core. */
int main(void){ /* Host fixture. */
    RAFu32 a[64]; /* Caller-owned arena. */
    if(RAFfixture(a,64))return 1; /* Eight operations. */
    if(RAFqmul(0xffff0000u,0x8000u)!=0xffff8000u||RAFqmul(1,0xffffffffu)!=0xffffffffu)return 2; /* Signed floor. */
    RAFu32 k[]={0x34333231,0x38373635}; /* Known CRC32C vector. */
    if(RAFcrcWords(k,2)!=0x6087809au)return 3; /* Independent known answer. */
    RAFu32 bad[]={1,0,0,40,1,1,0,0,99,0,0,41,1,1,0,0}; /* Invalid second row. */
    if(RAFexecute(bad,16,a,64)!=RAF_ERR_OPCODE||a[40]!=0)return 4; /* No partial write. */
    RAFu32 alias[]={1,0,0,1,1,2,0,0}; /* Overlap. */
    if(RAFexecute(alias,8,a,64)!=RAF_ERR_ALIAS)return 5; /* Negative. */
    for(RAFu32 i=0;i<64;++i)printf("%08x\n",(unsigned)a[i]); /* Exact output bytes encoded as hex words. */
    return 0; /* Scope host C. */
}

/* SPDX-License-Identifier: GPL-3.0-only */
/* RAFCODEPHI / RAFAELIA — RAFMatrix C interpreter; COPYING. */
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
typedef struct { RAFu32 op,s,t,d,r,c,k,arg,an,bn,dn; } RAFrow; /* Decoded instruction, caller stack. */
static int RAFspan(RAFu32 cap,RAFu32 off,RAFu32 n){ /* Overflow-safe bounds. */
    return n && off<=cap && n<=cap-off; /* No out-of-range pointer arithmetic. */
} /* End bounds. */
static int RAFoverlap(RAFu32 s,RAFu32 n,RAFu32 d,RAFu32 m){ /* Validated spans. */
    return s<d+m && d<s+n; /* Half-open intervals. */
} /* End alias. */
static int RAFdecode(const RAFu32 *p,RAFrow *v,RAFu32 cap,RAFu64 *budget){ /* Preflight. */
    v->op=p[0];v->s=p[1];v->t=p[2];v->d=p[3]; /* Instruction fields. */
    v->r=p[4];v->c=p[5];v->k=p[6];v->arg=p[7]; /* Shape fields. */
    if(v->op<RAF_COPY||v->op>RAF_CRC)return RAF_ERR_OPCODE; /* Unknown operation. */
    if(!v->r||v->r>256||!v->c||v->c>256)return RAF_ERR_RANGE; /* Dimension bound. */
    v->dn=v->an=v->r*v->c;v->bn=0; /* Default elementwise shape. */
    switch(v->op){ /* Resolve operation-specific spans. */
      case RAF_MATMUL: /* Matrix product. */
        if(!v->k||v->k>256)return RAF_ERR_RANGE; /* Inner dimension. */
        v->an=v->r*v->k;v->bn=v->k*v->c;*budget+=(RAFu64)v->dn*v->k;break; /* MAC work. */
      case RAF_CRC: /* One result word. */
        *budget+=(RAFu64)v->an*32;v->dn=1;break; /* Bit iteration budget. */
      default: /* All other operations linear. */
        if(v->op==RAF_XOR||v->op==RAF_ADD||v->op==RAF_QMUL)v->bn=v->an; /* Binary. */
        *budget+=v->dn;break; /* Logical elements. */
    } /* End shape resolution. */
    if((v->op!=RAF_MATMUL&&v->k)||(v->op!=RAF_ROT&&v->arg)||(!v->bn&&v->t))return RAF_ERR_ARGUMENT; /* Reserved words. */
    if(*budget>0x1000000ull)return RAF_ERR_BUDGET; /* Aggregate ceiling. */
    if(!RAFspan(cap,v->s,v->an)||!RAFspan(cap,v->d,v->dn)||(v->bn&&!RAFspan(cap,v->t,v->bn)))return RAF_ERR_RANGE; /* Bounds. */
    if(RAFoverlap(v->s,v->an,v->d,v->dn)||(v->bn&&RAFoverlap(v->t,v->bn,v->d,v->dn)))return RAF_ERR_ALIAS; /* Disjoint output. */
    return RAF_OK; /* Validated instruction. */
} /* End decode. */
#if defined(RAF_MATRIX_NEON) && defined(__aarch64__)
extern void RAFneonCopy(RAFu32 *,const RAFu32 *,RAFu32); /* AAPCS64 leaf. */
extern void RAFneonXor(RAFu32 *,const RAFu32 *,const RAFu32 *,RAFu32); /* AAPCS64 leaf. */
extern void RAFneonAdd(RAFu32 *,const RAFu32 *,const RAFu32 *,RAFu32); /* AAPCS64 leaf. */
#endif
static void RAFdispatch(const RAFrow *v,RAFu32 *a){ /* No heap, external calls or syscalls. */
    RAFu32 *d=a+v->d;const RAFu32 *s=a+v->s,*t=a+v->t; /* Validated pointers. */
    if(v->op==RAF_MATMUL){ /* Independent traversal of output matrix. */
        for(RAFu32 row=0;row<v->r;++row)for(RAFu32 col=0;col<v->c;++col){ /* Coordinates without variable division. */
            RAFu32 sum=0;
            for(RAFu32 k=0;k<v->k;++k)sum+=RAFqmul(s[row*v->k+k],t[k*v->c+col]);
            d[row*v->c+col]=sum;
        } /* End product. */
        return; /* Specialization complete. */
    } /* End matmul. */
    if(v->op==RAF_CRC){d[0]=RAFcrcWords(s,v->an);return;} /* Integrity leaf. */
    switch(v->op){ /* Select specialized loop once, not per element. */
      case RAF_COPY: /* Copy leaf. */
#if defined(RAF_MATRIX_NEON) && defined(__aarch64__)
        RAFneonCopy(d,s,v->dn); /* Explicit NEON route. */
#else
        for(RAFu32 i=0;i<v->dn;++i)d[i]=s[i]; /* Scalar baseline. */
#endif
        break; /* End copy. */
      case RAF_XOR: /* XOR leaf. */
#if defined(RAF_MATRIX_NEON) && defined(__aarch64__)
        RAFneonXor(d,s,t,v->dn); /* Explicit NEON route. */
#else
        for(RAFu32 i=0;i<v->dn;++i)d[i]=s[i]^t[i]; /* Scalar baseline. */
#endif
        break; /* End XOR. */
      case RAF_ADD: /* Add leaf. */
#if defined(RAF_MATRIX_NEON) && defined(__aarch64__)
        RAFneonAdd(d,s,t,v->dn); /* Explicit NEON route. */
#else
        for(RAFu32 i=0;i<v->dn;++i)d[i]=s[i]+t[i]; /* Scalar baseline. */
#endif
        break; /* End add. */
      case RAF_QMUL:for(RAFu32 i=0;i<v->dn;++i)d[i]=RAFqmul(s[i],t[i]);break; /* Q16. */
      case RAF_ROT:for(RAFu32 i=0;i<v->dn;++i)d[i]=RAFrotate(s[i],v->arg);break; /* Rotation. */
      case RAF_TRANSPOSE:for(RAFu32 row=0;row<v->r;++row)for(RAFu32 col=0;col<v->c;++col)d[col*v->r+row]=s[row*v->c+col];break; /* Division-free transpose. */
      default:break; /* Unreachable after preflight. */
    } /* End operation. */
} /* End dispatch. */
int RAFexecute(const RAFu32 *p,RAFu32 words,RAFu32 *a,RAFu32 cap){ /* Bounded interpreter. */
    if(!p||!a||!words||words%8||words>0x150||cap>0x100000u)return RAF_ERR_ARGUMENT; /* Envelope. */
    __UINTPTR_TYPE__ pp=(__UINTPTR_TYPE__)p,aa=(__UINTPTR_TYPE__)a; /* Address identity, not physical address. */
    if(pp%4||aa%4)return RAF_ERR_ARGUMENT; /* Natural word alignment. */
    if(pp<=aa ? aa-pp<(__UINTPTR_TYPE__)words*4 : pp-aa<(__UINTPTR_TYPE__)cap*4)return RAF_ERR_ALIAS; /* Program/arena disjoint. */
    RAFrow rows[42];RAFu64 budget=0; /* Fixed bounded stack; no allocation. */
    for(RAFu32 i=0;i<words/8;++i){ /* Full preflight. */
        int rc=RAFdecode(p+i*8,&rows[i],cap,&budget);if(rc)return rc; /* Fail before writing. */
    } /* End preflight. */
    for(RAFu32 i=0;i<words/8;++i)RAFdispatch(&rows[i],a); /* Commit validated pipeline. */
    return RAF_OK; /* Terminal status. */
} /* End interpreter. */

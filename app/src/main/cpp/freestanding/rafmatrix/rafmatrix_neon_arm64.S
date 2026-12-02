/* SPDX-License-Identifier: GPL-3.0-only */
/* RAFCODEPHI / RAFAELIA — independent AAPCS64 NEON leaves; COPYING. */
.text
.p2align 4
.global RAFneonCopy
.type RAFneonCopy,%function
RAFneonCopy:
    cmp w2,#4          // Four 32-bit lanes per vector.
    b.lo 2f            // Tail before any vector access.
1:  ld1 {v0.4s},[x1],#16 // Load validated input.
    st1 {v0.4s},[x0],#16 // Commit four words.
    sub w2,w2,#4       // Remaining words.
    cmp w2,#4          // Full vector available?
    b.hs 1b            // Repeat full vectors.
2:  cbz w2,4f          // No tail.
3:  ldr w3,[x1],#4     // One word.
    str w3,[x0],#4     // Store one word.
    subs w2,w2,#1      // Bounded tail.
    b.ne 3b            // Continue.
4:  ret                // Leaf return.
.size RAFneonCopy,.-RAFneonCopy
.p2align 4
.global RAFneonXor
.type RAFneonXor,%function
RAFneonXor:
    cmp w3,#4          // Four lanes.
    b.lo 2f            // Tail.
1:  ld1 {v0.4s},[x1],#16 // First input.
    ld1 {v1.4s},[x2],#16 // Second input.
    eor v0.16b,v0.16b,v1.16b // Bitwise XOR.
    st1 {v0.4s},[x0],#16 // Output.
    sub w3,w3,#4       // Remaining words.
    cmp w3,#4          // Full vector.
    b.hs 1b            // Repeat.
2:  cbz w3,4f          // No tail.
3:  ldr w4,[x1],#4     // First word.
    ldr w5,[x2],#4     // Second word.
    eor w4,w4,w5       // Scalar XOR.
    str w4,[x0],#4     // Output.
    subs w3,w3,#1      // Bounded tail.
    b.ne 3b            // Continue.
4:  ret                // Leaf return.
.size RAFneonXor,.-RAFneonXor
.p2align 4
.global RAFneonAdd
.type RAFneonAdd,%function
RAFneonAdd:
    cmp w3,#4          // Four lanes.
    b.lo 2f            // Tail.
1:  ld1 {v0.4s},[x1],#16 // First input.
    ld1 {v1.4s},[x2],#16 // Second input.
    add v0.4s,v0.4s,v1.4s // Modular 32-bit sums.
    st1 {v0.4s},[x0],#16 // Output.
    sub w3,w3,#4       // Remaining words.
    cmp w3,#4          // Full vector.
    b.hs 1b            // Repeat.
2:  cbz w3,4f          // No tail.
3:  ldr w4,[x1],#4     // First word.
    ldr w5,[x2],#4     // Second word.
    add w4,w4,w5       // Modular scalar sum.
    str w4,[x0],#4     // Output.
    subs w3,w3,#1      // Bounded tail.
    b.ne 3b            // Continue.
4:  ret                // Leaf return.
.size RAFneonAdd,.-RAFneonAdd
.section .note.GNU-stack,"",%progbits

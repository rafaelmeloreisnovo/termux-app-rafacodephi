/* SPDX-License-Identifier: GPL-3.0-only */
/* RAFCODEPHI / RAFAELIA — independent ARM64 ELF entry; COPYING. */
.section .text._start,"ax",%progbits
.p2align 4
.global _start
.type _start,%function
_start:
    sub sp, sp, #0x100  // 64 words, 16-byte stack alignment.
    mov x0, sp          // Caller-owned arena.
    mov w1, #0x40       // Capacity in words.
    bl RAFfixture       // Execute synthetic pipeline.
    add sp, sp, #0x100  // Restore stack.
    cmp w0, #0          // Bound status to process exit.
    cset w0, ne         // 0 success, 1 failure.
    mov x8, #0x5e       // Linux AArch64 exit_group.
    svc #0              // Platform boundary, not part of core.
1:  b 1b                // Exit must not return.
.size _start, .-_start
.section .note.GNU-stack,"",%progbits

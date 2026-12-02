# ARM64 capability settings — candidate

Base: `78fb037f60a0d9e013d066eba3b60b92fe1423aa`. Producer: Termux. User-selected ARM64 primary; legacy ABI build routes preserved. Scope: local settings and direct JNI cold-path page observation. Public source only; no device identifiers or raw logs. No permission, signing, linker flag, constant, ASM, or hot-path changes. Mapa route: TOKEN_VAZIO; no federated promotion.

Three previously unlisted settings keys now reuse existing SettingsActivity handlers. Direct JNI uses the same runtime page observation as its memory-layer profile. Auxv unavailable/malformed/short read yields unknown (0 in C, empty existing JSON string). ELF 16 KiB link alignment is independent of runtime page size.

Acceptance: keys unique and resolve to existing non-exported activities; compare runtime page report against getconf PAGESIZE on 4/16 KiB targets; negative malformed auxv; no new dependencies or ABI changes. Test status: NOT_RUN at write time. Rollback: do not merge candidate or revert its commit. claim_allowed=false.

# Bootstrap controller Ninja backend (candidate)
Base: 78fb037f60a0d9e013d066eba3b60b92fe1423aa. Existing Makefile controller sources and flags are authoritative.
`make -f Makefile.freestanding bootstrap-ninja` builds ARM64 and ARMv7 using host Ninja, with separate object/output paths and compiler-generated header dependency tracking. Default parallelism 2; override NINJA_JOBS as appropriate. Existing make backend remains available and shares the stricter ELF verifier.
Host requirements: GNU Make, Ninja, Clang/LLD, readelf, nm and standard shell utilities. Neither host Ninja nor Make is a controller runtime dependency. No changes to package Ninja, signed APT, APK or bootstrap ZIP. No source imported from ninja_Rafcode.
Outputs: bin/freestanding-ninja/{aarch64,arm}/raf-bootstrap-ninja. Static verification checks exact class/machine, ABI-specific Android interpreter (or interpreter-free without dynamic relocations), dynamic dependencies, undefined symbols and tool exit status. No physical device evidence or performance claim.
Acceptance: compare both make and Ninja binaries and behavior; verify incremental rebuild after header edit; negative test wrong ABI and missing verifier; runtime tests on exact APK/bootstrap. Rollback: retain original master / revert candidate only. No release/merge authorized here. claim_allowed=false.

## Corrective successor
The first fixture build exposed PT_INTERP under the unchanged original Clang/LLD PIE flags. Preserve those flags: the controller uses a platform linker when emitted, and cannot be described as interpreter-free. Reject foreign interpreters and dynamic relocations with no interpreter. Existing _start does not implement self-relocation. No runtime behavior was inferred from this fixture.

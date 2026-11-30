# RAFMatrix Java L0 gate successor

Predecessor: 0dbf929d01d5ed963f513fbaf5fab8387b288f1e. Run 46331035611 job 141560644425 failed at javac due to obsolete Java 8 source/target option warnings under -Werror; no tests executed in that attempt. Restrict suppression to javac option diagnostics (-Xlint:all,-options); preserve --release 8 and -Werror for other warning categories. No kernel or runtime changes. New gate status NOT_RUN at write; claim_allowed=false. Rollback: revert successor, preserve original failure receipt.

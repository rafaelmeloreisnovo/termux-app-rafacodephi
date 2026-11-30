package com.termux.app.benchmark;

import android.content.Context;
import android.os.Build;
import android.os.SystemClock;

import org.json.JSONObject;

import java.io.File;
import java.nio.charset.StandardCharsets;

/** One physical PA ELF execution with bounded stdout and pre/post environment observations. */
public final class PaBenchmarkRunner {

    private static final int STDOUT_CAPTURE_LIMIT = 64 * 1024;
    private static final long PROCESS_TIMEOUT_MS = 60_000L;
    private static final RAFProcessGuard RAF_GUARD = new RAFProcessGuard();

    private PaBenchmarkRunner() {}

    public static Result runOnce(Context context) {
        return runOnce(context, "", -1, 0);
    }

    public static synchronized Result runOnce(Context context, String seriesId, int seriesIndex, int seriesTargetN) {
        File elf = null;
        String linker = null;
        String stdout = "";
        int exit = -1;
        Throwable executionError = null;
        boolean timedOut = false;
        boolean stdoutTruncated = false;
        long stdoutObservedBytes = 0L;
        long startMs = SystemClock.elapsedRealtime();
        JSONObject environmentBefore = BenchmarkEnvironmentSnapshot.capture(context);
        JSONObject environmentAfter = null;
        File receiptFile = null;
        JSONObject persisted = null;

        try {
            elf = new File(context.getApplicationInfo().nativeLibraryDir, "libraf_pa_core.so");
            if (!elf.isFile()) throw new IllegalStateException("ELF missing");
            linker = selectLinker();
            if (linker == null) throw new IllegalStateException("Android linker unavailable");
            RAFProcessGuard.RAFResult result = RAF_GUARD.RAFrun(
                new ProcessBuilder(linker, elf.getAbsolutePath()), STDOUT_CAPTURE_LIMIT,
                PROCESS_TIMEOUT_MS, Build.VERSION.SDK_INT >= 26);
            exit=result.exit; timedOut=result.timeout; executionError=result.error;
            stdoutTruncated=result.truncated; stdoutObservedBytes=result.observed;
            stdout=new String(result.bytes, 0, result.length, StandardCharsets.US_ASCII);
        } catch (Exception error) {
            executionError=error;
        } finally {
            environmentAfter = BenchmarkEnvironmentSnapshot.capture(context);
        }

        long wallTimeMs = Math.max(0L, SystemClock.elapsedRealtime() - startMs);
        Throwable receiptError = null;
        try {
            receiptFile = PaBenchmarkReceipt.recordExecution(
                context, elf, linker, exit, stdout, executionError, timedOut,
                stdoutTruncated, stdoutObservedBytes, wallTimeMs,
                environmentBefore, environmentAfter, seriesId, seriesIndex, seriesTargetN, true);
            persisted = PaBenchmarkReceipt.readHistoryFile(receiptFile);
            if (persisted == null) throw new IllegalStateException("RAF_EXACT_RECEIPT_READBACK_FAILED");
        } catch (Throwable error) {
            receiptError = error;
        }

        return new Result(elf, linker, exit, stdout, executionError, receiptError,
            timedOut, stdoutTruncated, stdoutObservedBytes, wallTimeMs,
            environmentBefore, environmentAfter, receiptFile, persisted,
            seriesId, seriesIndex, seriesTargetN);
    }

    private static String selectLinker() {
        boolean process64 = Build.VERSION.SDK_INT >= 23 && android.os.Process.is64Bit();
        String apex = process64
            ? "/apex/com.android.runtime/bin/linker64"
            : "/apex/com.android.runtime/bin/linker";
        if (new File(apex).isFile()) return apex;
        String system = process64 ? "/system/bin/linker64" : "/system/bin/linker";
        if (new File(system).isFile()) return system;
        return null;
    }

    public static final class Result {
        public final File elf;
        public final String linker;
        public final int exitCode;
        public final String stdout;
        public final Throwable executionError;
        public final Throwable receiptError;
        public final boolean timedOut;
        public final boolean stdoutTruncated;
        public final long stdoutObservedBytes;
        public final long wallTimeMs;
        public final JSONObject environmentBefore;
        public final JSONObject environmentAfter;
        public final File receiptFile;
        public final JSONObject receipt;
        public final String seriesId;
        public final int seriesIndex;
        public final int seriesTargetN;

        Result(File elf, String linker, int exitCode, String stdout,
               Throwable executionError, Throwable receiptError,
               boolean timedOut, boolean stdoutTruncated, long stdoutObservedBytes,
               long wallTimeMs, JSONObject environmentBefore, JSONObject environmentAfter,
               File receiptFile, JSONObject receipt, String seriesId,
               int seriesIndex, int seriesTargetN) {
            this.elf = elf;
            this.linker = linker;
            this.exitCode = exitCode;
            this.stdout = stdout;
            this.executionError = executionError;
            this.receiptError = receiptError;
            this.timedOut = timedOut;
            this.stdoutTruncated = stdoutTruncated;
            this.stdoutObservedBytes = stdoutObservedBytes;
            this.wallTimeMs = wallTimeMs;
            this.environmentBefore = environmentBefore;
            this.environmentAfter = environmentAfter;
            this.receiptFile = receiptFile;
            this.receipt = receipt;
            this.seriesId = seriesId == null ? "" : seriesId;
            this.seriesIndex = seriesIndex;
            this.seriesTargetN = seriesTargetN;
        }

        public boolean runtimePass() {
            return executionError == null && receiptError == null && !timedOut && !stdoutTruncated && exitCode == 0 && receipt != null && receipt.optBoolean("claim_allowed_runtime_execution", false);
        }

        public boolean timingPass() {
            return runtimePass() && receipt.optBoolean("claim_allowed_timing_measurement", false);
        }

        public String evidenceState() {
            return receipt == null ? "INVALIDATED" : receipt.optString("evidence_state", "INVALIDATED");
        }

        public String render() {
            StringBuilder out = new StringBuilder();
            out.append("scope=INTERNAL_TERMUX_RAFCODEPHI\n");
            out.append("external_vectras_required=false\n");
            out.append("linker=").append(linker == null ? "UNAVAILABLE" : linker).append("\n");
            out.append("elf=").append(elf == null ? "UNAVAILABLE" : elf.getAbsolutePath()).append("\n");
            out.append("exit=").append(exitCode).append("\n");
            out.append("timed_out=").append(timedOut).append("\n");
            out.append("stdout_observed_bytes=").append(stdoutObservedBytes).append("\n");
            out.append("stdout_truncated=").append(stdoutTruncated).append("\n");
            out.append("wall_time_ms=").append(wallTimeMs).append("\n");
            if (!seriesId.isEmpty()) {
                out.append("series_id=").append(seriesId).append("\n");
                out.append("series_index=").append(seriesIndex).append("/").append(seriesTargetN).append("\n");
            }
            if (executionError != null) {
                out.append("execution_error=").append(executionError.getClass().getSimpleName())
                    .append(": ").append(String.valueOf(executionError.getMessage())).append("\n");
            }
            if (receiptError != null) {
                out.append("RECEIPT_WRITE_FAIL_CLOSED=").append(receiptError.getClass().getSimpleName())
                    .append(": ").append(String.valueOf(receiptError.getMessage())).append("\n");
            }
            if (receipt != null) {
                out.append("evidence_state=").append(evidenceState()).append("\n");
                out.append("evidence_reason=").append(receipt.optString("evidence_reason", "UNKNOWN")).append("\n");
                out.append("pa_protocol=").append(receipt.optInt("pa_protocol_version", 0)).append("\n");
                out.append("claim_allowed_runtime_execution=").append(runtimePass()).append("\n");
                out.append("claim_allowed_timing_measurement=").append(timingPass()).append("\n");
                out.append("environment_state=").append(receipt.optString("environment_state", "NOT_MEASURED")).append("\n");
                out.append("thermal_interference_observed=")
                    .append(receipt.optBoolean("thermal_interference_observed", false)).append("\n");
                out.append("receipt=").append(receiptFile == null ? "UNAVAILABLE" : receiptFile.getAbsolutePath()).append("\n");
            }
            out.append("\n").append(stdout == null ? "" : stdout);
            return out.toString();
        }
    }
}

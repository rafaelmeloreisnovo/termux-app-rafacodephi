package com.termux.app.orchestration;

import android.content.Context;
import org.json.JSONObject;
import java.io.File;
import java.io.OutputStream;

/** Creates one portable evidence bundle without exporting unrelated Termux user files. */
public final class ControlCenterEvidenceBundle {
    private ControlCenterEvidenceBundle() {}

    public static int write(Context context, OutputStream destination, String bootstrapSnapshot,
                            String runtimeSnapshot, JSONObject latestReceipt) throws Exception {
        EvidenceZipWriter zip = new EvidenceZipWriter(destination);
        try {
            zip.text("00-control-center/README.txt",
                "RAFCODEPHI CONTROL CENTER EVIDENCE BUNDLE V2\n"
                    + "scope=bootstrap+package-runtime+vectra+beta-orchestrator\n"
                    + "unrelated_termux_home_files=NOT_EXPORTED\n"
                    + "claim_allowed_release=false\n"
                    + "SHA256SUMS.tsv hashes exact exported bytes, except itself.\n");
            zip.text("00-control-center/bootstrap-readiness.txt", bootstrapSnapshot);
            zip.text("00-control-center/runtime-vectra-snapshot.txt", runtimeSnapshot);
            zip.text("00-control-center/latest-orchestrator-receipt.json",
                latestReceipt == null ? null : latestReceipt.toString() + "\n");
            zip.tree(new File(context.getFilesDir(), "rafcodephi-beta-orchestrator"),
                "beta-orchestrator-private");
            zip.tree(context.getExternalFilesDir("beta-evidence"), "beta-evidence-app-specific");
            zip.text("00-control-center/MANIFEST.txt",
                "schema=rafcodephi.control-center-export/v2\n"
                    + "entries_before_manifest=" + zip.count() + "\n"
                    + "export_authority=copy_only\n"
                    + "claim_allowed_release=false\n");
            return zip.finish();
        } catch (Exception error) {
            try { zip.abort(); } catch (Exception cleanup) { error.addSuppressed(cleanup); }
            throw error;
        }
    }
}

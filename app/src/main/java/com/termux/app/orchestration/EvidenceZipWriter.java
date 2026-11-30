package com.termux.app.orchestration;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.*;

/** Hashes the exact exported bytes, including empty files. No Android dependency. */
final class EvidenceZipWriter {
    private static final int MAX_ENTRIES = 10000;
    private static final int MAX_DEPTH = 64;
    private static final String MANIFEST = "00-control-center/SHA256SUMS.tsv";
    private static final char[] HEX = "0123456789abcdef".toCharArray();
    private final ZipOutputStream zip;
    private final Set<String> names = new HashSet<>();
    private final StringBuilder hashes = new StringBuilder("sha256\tbytes\tpath\n");
    private final byte[] buffer = new byte[32768];
    private boolean finished;

    EvidenceZipWriter(OutputStream destination) {
        // Release the deflater without closing the caller's descriptor (SAF sync follows).
        zip = new ZipOutputStream(new FilterOutputStream(destination) {
            @Override public void close() throws IOException { flush(); }
        });
    }

    int count() { return names.size(); }

    void text(String name, String value) throws Exception {
        byte[] data = (value == null ? "TOKEN_VAZIO\n" : value).getBytes(StandardCharsets.UTF_8);
        add(name, new ByteArrayInputStream(data));
    }

    void tree(File root, String prefix) throws Exception {
        if (root == null || !root.exists()) {
            text("00-control-center/roots/" + prefix + ".txt", "UNAVAILABLE\n");
            return;
        }
        File canonical = root.getCanonicalFile();
        if (!canonical.isDirectory()) throw new IOException("evidence_root_not_directory");
        if (!canonical.equals(new File(root.getParentFile().getCanonicalFile(), root.getName())))
            throw new IOException("evidence_root_symlink_rejected");
        walk(canonical, prefix, 0);
    }

    private void walk(File file, String name, int depth) throws Exception {
        if (depth > MAX_DEPTH) throw new IOException("evidence_depth_limit");
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children == null) throw new IOException("evidence_directory_unreadable");
            Arrays.sort(children, (a, b) -> a.getName().compareTo(b.getName()));
            for (File child : children) {
                // Parent is canonical. Reject both internal and escaping symlinks.
                if (!child.getCanonicalFile().equals(child.getAbsoluteFile()))
                    throw new IOException("evidence_symlink_rejected");
                walk(child, name + "/" + child.getName(), depth + 1);
            }
        } else if (file.isFile()) {
            long size = file.length(), modified = file.lastModified();
            long copied;
            try (InputStream in = new FileInputStream(file)) { copied = add(name, in); }
            if (copied != size || file.length() != size || file.lastModified() != modified)
                throw new IOException("evidence_source_changed");
        } else throw new IOException("evidence_not_regular");
    }

    private static void validateName(String name) throws IOException {
        if (name.isEmpty() || name.indexOf('\\') >= 0 || name.indexOf('\t') >= 0 ||
            name.indexOf('\r') >= 0 || name.indexOf('\n') >= 0 || name.indexOf('\0') >= 0)
            throw new IOException("unsafe_zip_entry");
        for (String part : name.split("/", -1))
            if (part.isEmpty() || part.equals(".") || part.equals(".."))
                throw new IOException("unsafe_zip_entry");
    }

    private long add(String name, InputStream in) throws Exception {
        validateName(name);
        if (finished || MANIFEST.equals(name) || names.size() >= MAX_ENTRIES || !names.add(name))
            throw new IOException("duplicate_or_limit_zip_entry");
        MessageDigest sha = MessageDigest.getInstance("SHA-256");
        long bytes = 0;
        zip.putNextEntry(new ZipEntry(name));
        int n;
        while ((n = in.read(buffer)) != -1) {
            if (n == 0) throw new IOException("nonprogressing_evidence_read");
            zip.write(buffer, 0, n);
            sha.update(buffer, 0, n);
            bytes += n;
        }
        zip.closeEntry();
        for (byte b : sha.digest()) hashes.append(HEX[(b >>> 4) & 15]).append(HEX[b & 15]);
        hashes.append('\t').append(bytes).append('\t').append(name).append('\n');
        return bytes;
    }

    int finish() throws IOException {
        if (finished) throw new IOException("already_finished");
        try {
            zip.putNextEntry(new ZipEntry(MANIFEST));
            zip.write(hashes.toString().getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
            zip.finish();
        } finally {
            finished = true;
            zip.close();
        }
        return names.size() + 1;
    }

    void abort() throws IOException { if (!finished) { finished = true; zip.close(); } }
}

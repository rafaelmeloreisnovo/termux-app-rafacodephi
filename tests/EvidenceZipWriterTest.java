package com.termux.app.orchestration;
import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.*;

public final class EvidenceZipWriterTest {
    static void check(boolean b) { if (!b) throw new AssertionError(); }
    static String hex(byte[] bytes) throws Exception {
        StringBuilder b = new StringBuilder();
        for (byte x : MessageDigest.getInstance("SHA-256").digest(bytes)) b.append(String.format("%02x", x & 255));
        return b.toString();
    }
    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory("raf-evidence-test");
        try {
            Files.write(root.resolve("empty.log"), new byte[0]);
            Files.write(root.resolve("run.log"), "sample\n".getBytes(StandardCharsets.UTF_8));
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            EvidenceZipWriter w = new EvidenceZipWriter(out);
            w.text("meta.txt", null);
            w.tree(root.toFile(), "logs");
            w.tree(null, "optional");
            check(w.finish() == 5);
            Map<String,byte[]> contents = new HashMap<>();
            try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(out.toByteArray()))) {
                ZipEntry entry;
                while ((entry = in.getNextEntry()) != null) {
                    ByteArrayOutputStream b = new ByteArrayOutputStream();
                    byte[] buf = new byte[1024]; int n;
                    while ((n = in.read(buf)) != -1) b.write(buf,0,n);
                    contents.put(entry.getName(), b.toByteArray());
                }
            }
            String manifest = new String(contents.remove("00-control-center/SHA256SUMS.tsv"), StandardCharsets.UTF_8);
            check(contents.size() == 4);
            for (Map.Entry<String,byte[]> e : contents.entrySet()) check(manifest.contains(hex(e.getValue()) + "\t" + e.getValue().length + "\t" + e.getKey() + "\n"));
            check(contents.get("logs/empty.log").length == 0);
            check(new String(contents.get("meta.txt"), StandardCharsets.UTF_8).equals("TOKEN_VAZIO\n"));
            w = new EvidenceZipWriter(new ByteArrayOutputStream());
            try { w.text("../escape", "x"); throw new AssertionError(); } catch (IOException expected) {} finally { w.abort(); }
            w = new EvidenceZipWriter(new ByteArrayOutputStream());
            try { w.text("a", "x"); w.text("a", "y"); throw new AssertionError(); } catch (IOException expected) {} finally { w.abort(); }
            Files.createSymbolicLink(root.resolve("alias"), root.resolve("run.log"));
            w = new EvidenceZipWriter(new ByteArrayOutputStream());
            try { w.tree(root.toFile(), "logs"); throw new AssertionError(); } catch (IOException expected) {} finally { w.abort(); }
            System.out.println("ZIP_MANIFEST_FIXTURE=PASS_SCOPED cases=hashes,empty,absent,unsafe,duplicate,symlink");
        } finally {
            try (java.util.stream.Stream<Path> paths = Files.walk(root)) {
                for (Path p : (Iterable<Path>) paths.sorted(Comparator.reverseOrder())::iterator) Files.delete(p);
            }
        }
    }
}

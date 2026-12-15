package org.watchtower.alert;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.Signature;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Offline package preflight primitives. Verification does not activate a model.
 * The future catalog must obtain asset metadata only from an authenticated manifest
 * and a pinned release key. No network access or model execution takes place here.
 */
final class StrixPackage {
    enum Model {
        LITE("qwen35-2b", "STRIX Lite", 1950000000L),
        CORE("gemma4-e2b", "STRIX Core", 2590000000L),
        ADVANCED("gemma4-e4b", "STRIX Advanced", 3650000000L);

        final String id, title;
        final long estimatedBytes;
        Model(String id, String title, long estimatedBytes) {
            this.id = id;
            this.title = title;
            this.estimatedBytes = estimatedBytes;
        }
    }

    static final class Asset {
        final String name, sha256;
        final long bytes;
        Asset(String name, long bytes, String sha256) {
            if (name == null || !name.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,127}")
                || bytes <= 0 || sha256 == null || !sha256.matches("[0-9a-f]{64}")) {
                throw new IllegalArgumentException("Invalid asset metadata");
            }
            this.name = name;
            this.bytes = bytes;
            this.sha256 = sha256;
        }
    }

    // Detached signature over the exact manifest bytes, with a trusted key
    // supplied by the host, never a key supplied by the downloaded manifest.
    static boolean verifyManifest(byte[] manifest, byte[] signature, PublicKey trustedKey)
            throws GeneralSecurityException {
        if (manifest == null || manifest.length == 0 || manifest.length > 262144
                || signature == null || signature.length == 0 || signature.length > 1024
                || trustedKey == null) return false;
        Signature verifier = Signature.getInstance("SHA256withRSA");
        verifier.initVerify(trustedKey);
        verifier.update(manifest);
        return verifier.verify(signature);
    }

    static long requiredBytes(List<Asset> assets, long reserveBytes) {
        if (assets == null || assets.isEmpty() || reserveBytes < 0) {
            throw new IllegalArgumentException("Missing assets or invalid reserve");
        }
        long bytes = reserveBytes;
        Set<String> names = new HashSet<>();
        for (Asset asset : assets) {
            if (asset == null || !names.add(asset.name)) {
                throw new IllegalArgumentException("Duplicate or missing asset");
            }
            bytes = Math.addExact(bytes, asset.bytes);
        }
        return bytes;
    }

    /** Check each staged file against its authenticated expected size and digest.
     * Caller must keep the staging directory private and prevent concurrent writes.
     * This is intentionally separate from runtime compatibility and activation.
     */
    static void verifyAssets(Path root, List<Asset> assets)
            throws IOException, GeneralSecurityException {
        requiredBytes(assets, 0);
        if (!Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Missing staging directory");
        }
        for (Asset asset : assets) {
            Path file = root.resolve(asset.name);
            if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)
                    || Files.size(file) != asset.bytes) {
                throw new IOException("Missing or wrong-size asset: " + asset.name);
            }
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[65536];
            long count = 0;
            try (InputStream in = Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS)) {
                for (int read; (read = in.read(buffer)) != -1;) {
                    count = Math.addExact(count, read);
                    if (count > asset.bytes) throw new IOException("Asset grew during verification");
                    digest.update(buffer, 0, read);
                }
            }
            if (count != asset.bytes || !hex(digest.digest()).equals(asset.sha256)) {
                throw new IOException("Asset integrity mismatch: " + asset.name);
            }
        }
    }

    static String hex(byte[] bytes) {
        final char[] alphabet = "0123456789abcdef".toCharArray();
        char[] out = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int b = bytes[i] & 255;
            out[2*i] = alphabet[b >>> 4];
            out[2*i+1] = alphabet[b & 15];
        }
        return new String(out);
    }

    private StrixPackage() {}
}

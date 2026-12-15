package org.watchtower.alert;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.Signature;
import java.util.List;
import java.io.IOException;

public final class StrixPackageTest {
    interface Attempt { void run() throws Exception; }
    static void reject(Class<? extends Throwable> type, Attempt attempt) throws Exception {
        try { attempt.run(); }
        catch (Throwable e) { if (type.isInstance(e)) return; throw new AssertionError(e); }
        throw new AssertionError("Expected " + type.getSimpleName());
    }
    static void check(boolean ok) { if (!ok) throw new AssertionError(); }

    public static void main(String[] args) throws Exception {
        byte[] manifest = "synthetic model manifest".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        var keys = KeyPairGenerator.getInstance("RSA");
        keys.initialize(2048);
        var pair = keys.generateKeyPair();
        var signer = Signature.getInstance("SHA256withRSA");
        signer.initSign(pair.getPrivate());
        signer.update(manifest);
        byte[] signature = signer.sign();
        check(StrixPackage.verifyManifest(manifest, signature, pair.getPublic()));
        check(!StrixPackage.verifyManifest(new byte[]{1}, signature, pair.getPublic()));
        check(!StrixPackage.verifyManifest(manifest, signature, keys.generateKeyPair().getPublic()));
        check(!StrixPackage.verifyManifest(manifest, signature, null));
        check(!StrixPackage.verifyManifest(new byte[262145], signature, pair.getPublic()));
        check(StrixPackage.Model.values().length == 3);

        byte[] data = {1, 2, 3};
        String digest = StrixPackage.hex(MessageDigest.getInstance("SHA-256").digest(data));
        var a = new StrixPackage.Asset("model.gguf", data.length, digest);
        var b = new StrixPackage.Asset("vision.gguf", data.length, digest);
        var assets = List.of(a, b);
        check(StrixPackage.requiredBytes(assets, 10) == 16);
        reject(IllegalArgumentException.class, () -> StrixPackage.requiredBytes(List.of(a, a), 0));
        reject(IllegalArgumentException.class, () -> StrixPackage.requiredBytes(List.of(), 0));
        reject(IllegalArgumentException.class, () -> StrixPackage.requiredBytes(assets, -1));
        reject(ArithmeticException.class, () -> StrixPackage.requiredBytes(assets, Long.MAX_VALUE));
        reject(IllegalArgumentException.class, () -> new StrixPackage.Asset("../escape", 3, digest));
        reject(IllegalArgumentException.class, () -> new StrixPackage.Asset("sub/file", 3, digest));
        reject(IllegalArgumentException.class, () -> new StrixPackage.Asset("empty", 0, digest));
        reject(IllegalArgumentException.class, () -> new StrixPackage.Asset("bad", 3, "invalid"));
        Path root = Files.createTempDirectory("strix-preflight");
        Path model = root.resolve(a.name), vision = root.resolve(b.name);
        try {
            Files.write(model, data);
            reject(IOException.class, () -> StrixPackage.verifyAssets(root, assets));
            Files.write(vision, new byte[]{1, 2});
            reject(IOException.class, () -> StrixPackage.verifyAssets(root, assets));
            Files.write(vision, new byte[]{3, 2, 1});
            reject(IOException.class, () -> StrixPackage.verifyAssets(root, assets));
            Files.delete(vision);
            Files.createSymbolicLink(vision, model);
            reject(IOException.class, () -> StrixPackage.verifyAssets(root, assets));
            Files.delete(vision);
            Files.write(vision, data);
            StrixPackage.verifyAssets(root, assets);
        } finally {
            Files.deleteIfExists(vision);
            Files.deleteIfExists(model);
            Files.deleteIfExists(root);
        }
        System.out.println("STRIX model package verification tests passed (synthetic assets; no inference)");
    }
}

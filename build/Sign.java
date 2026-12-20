import com.android.apksig.ApkSigner;
import com.android.apksig.ApkVerifier;

import java.io.File;
import java.io.FileInputStream;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Signs an APK with a keystore using Google's apksig, then verifies the result. */
public final class Sign {
    public static void main(String[] args) throws Exception {
        if (args.length < 5) {
            System.err.println("usage: Sign <in.apk> <out.apk> <keystore> <storepass> <alias>");
            System.exit(2);
        }
        File in = new File(args[0]);
        File out = new File(args[1]);
        KeyStore ks = KeyStore.getInstance("PKCS12");
        try (FileInputStream fis = new FileInputStream(args[2])) {
            ks.load(fis, args[3].toCharArray());
        }
        PrivateKey key = (PrivateKey) ks.getKey(args[4], args[3].toCharArray());
        List<X509Certificate> certs = new ArrayList<>();
        for (java.security.cert.Certificate c : ks.getCertificateChain(args[4])) {
            certs.add((X509Certificate) c);
        }
        ApkSigner.SignerConfig config = new ApkSigner.SignerConfig.Builder("CERT", key, certs).build();
        new ApkSigner.Builder(Collections.singletonList(config))
                .setInputApk(in)
                .setOutputApk(out)
                .setV1SigningEnabled(true)
                .setV2SigningEnabled(true)
                .setV3SigningEnabled(true)
                .setMinSdkVersion(23)
                .setCreatedBy("sumi-build")
                .build()
                .sign();
        System.out.println("signed -> " + out.getAbsolutePath() + " (" + out.length() + " bytes)");

        ApkVerifier.Result result = new ApkVerifier.Builder(out).build().verify();
        System.out.println("verified=" + result.isVerified()
                + " v1=" + result.isVerifiedUsingV1Scheme()
                + " v2=" + result.isVerifiedUsingV2Scheme()
                + " v3=" + result.isVerifiedUsingV3Scheme()
                + " errors=" + result.getErrors()
                + " warnings=" + result.getWarnings());
        if (!result.isVerified()) {
            System.exit(1);
        }
    }
}

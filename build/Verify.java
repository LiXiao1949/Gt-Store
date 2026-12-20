import com.android.apksig.ApkVerifier;

import java.io.File;

/** Verifies an APK with Google's apksig and prints the scheme results. */
public final class Verify {
    public static void main(String[] args) throws Exception {
        for (String path : args) {
            File f = new File(path);
            System.out.println("== " + path + " (" + f.length() + " bytes)");
            try {
                ApkVerifier.Result r = new ApkVerifier.Builder(f).build().verify();
                System.out.println("   verified=" + r.isVerified()
                        + " v1=" + r.isVerifiedUsingV1Scheme()
                        + " v2=" + r.isVerifiedUsingV2Scheme()
                        + " v3=" + r.isVerifiedUsingV3Scheme());
                System.out.println("   errors=" + r.getErrors());
                System.out.println("   warnings=" + r.getWarnings());
            } catch (Throwable t) {
                System.out.println("   EXCEPTION " + t);
            }
        }
    }
}

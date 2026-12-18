package th.ac.ipm.auth.lawrepo.ocs;

import java.io.InputStream;
import java.security.KeyStore;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.Arrays;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** TLS trust for the OCS calls only. www.ocs.go.th sends its own certificate without the intermediate
 *  "GlobalSign GCC R46 OV TLS CA 2025" (checked 2026-12-06: openssl says "unable to verify the first certificate";
 *  browsers fetch the missing certificate themselves, Java does not). So the JDK's own trusted roots are used plus that
 *  public intermediate (resources/lawrepo/…pem, valid until 2029-06-23), which is added only when its signature
 *  verifies against a root the JDK already trusts. Certificate checking stays on; nothing else is trusted. */
final class OcsTrust {
    private static final Logger LOG = LoggerFactory.getLogger(OcsTrust.class);
    static final String INTERMEDIATE = "/lawrepo/globalsign-gcc-r46-ov-tls-ca-2025.pem";

    private OcsTrust() { }

    static SSLContext sslContext() {
        try {
            TrustManagerFactory jdk = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            jdk.init((KeyStore) null);
            X509Certificate[] roots = Arrays.stream(jdk.getTrustManagers()).filter(X509TrustManager.class::isInstance)
                    .map(X509TrustManager.class::cast).findFirst().orElseThrow().getAcceptedIssuers();

            KeyStore store = KeyStore.getInstance(KeyStore.getDefaultType());
            store.load(null, null);
            for (int i = 0; i < roots.length; i++) store.setCertificateEntry("jdk-" + i, roots[i]);
            X509Certificate extra = intermediate();
            if (extra != null && issuedByTrustedRoot(extra, roots)) store.setCertificateEntry("ocs-intermediate", extra);
            else LOG.warn("OCS intermediate certificate not added: calls to www.ocs.go.th may fail TLS checks");

            TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            tmf.init(store);
            SSLContext ctx = SSLContext.getInstance("TLS");
            ctx.init(null, tmf.getTrustManagers(), null);
            return ctx;
        } catch (Exception e) {
            LOG.warn("OCS TLS setup failed, using the JDK defaults: {}", e.toString());
            try { return SSLContext.getDefault(); } catch (Exception e2) { throw new IllegalStateException(e2); }
        }
    }

    private static X509Certificate intermediate() {
        try (InputStream in = OcsTrust.class.getResourceAsStream(INTERMEDIATE)) {
            if (in == null) return null;
            X509Certificate c = (X509Certificate) CertificateFactory.getInstance("X.509").generateCertificate(in);
            c.checkValidity();
            return c;
        } catch (Exception e) {
            LOG.warn("OCS intermediate certificate unusable: {}", e.toString());
            return null;
        }
    }

    static boolean issuedByTrustedRoot(X509Certificate cert, X509Certificate[] roots) {
        for (X509Certificate root : roots) {
            if (!root.getSubjectX500Principal().equals(cert.getIssuerX500Principal())) continue;
            try { cert.verify(root.getPublicKey()); return true; } catch (Exception ignored) { /* try the next root */ }
        }
        return false;
    }
}

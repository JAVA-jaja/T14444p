package th.ac.ipm.auth.lawrepo.ocs;

import static org.junit.jupiter.api.Assertions.*;

import java.io.InputStream;
import java.security.KeyStore;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.Arrays;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;
import org.junit.jupiter.api.Test;

/** The bundled intermediate for www.ocs.go.th is only trusted because a JDK root signed it. */
class OcsTrustTest {
    @Test void bundledIntermediateIsSignedByAJdkRoot() throws Exception {
        TrustManagerFactory jdk = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        jdk.init((KeyStore) null);
        X509Certificate[] roots = Arrays.stream(jdk.getTrustManagers()).filter(X509TrustManager.class::isInstance)
                .map(X509TrustManager.class::cast).findFirst().orElseThrow().getAcceptedIssuers();
        X509Certificate c;
        try (InputStream in = OcsTrust.class.getResourceAsStream(OcsTrust.INTERMEDIATE)) {
            assertNotNull(in, "certificate file is packaged");
            c = (X509Certificate) CertificateFactory.getInstance("X.509").generateCertificate(in);
        }
        assertTrue(c.getSubjectX500Principal().getName().contains("GlobalSign GCC R46 OV TLS CA 2025"));
        assertTrue(OcsTrust.issuedByTrustedRoot(c, roots), "GlobalSign Root R46 is in the JDK trust store and signed it");
        assertFalse(OcsTrust.issuedByTrustedRoot(c, new X509Certificate[0]));
        assertNotNull(OcsTrust.sslContext());
    }
}

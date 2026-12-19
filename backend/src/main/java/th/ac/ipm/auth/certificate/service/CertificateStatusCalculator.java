package th.ac.ipm.auth.certificate.service;

import org.springframework.stereotype.Component;
import th.ac.ipm.auth.certificate.model.Certificate;
import th.ac.ipm.auth.certificate.model.CertificateStatus;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

@Component
public class CertificateStatusCalculator {

    public static final ZoneId BANGKOK_ZONE = ZoneId.of("Asia/Bangkok");
    public static final long EXPIRING_SOON_DAYS = 30L;

    private final Clock clock;

    public CertificateStatusCalculator() {
        this(Clock.system(BANGKOK_ZONE));
    }

    public CertificateStatusCalculator(Clock clock) {
        this.clock = clock;
    }

    public LocalDate today() {
        return LocalDate.now(clock.withZone(BANGKOK_ZONE));
    }

    /**
     * คำนวณสถานะแสดงผล ณ เวลาปัจจุบัน ตามลำดับในหัวข้อ 4.3 ของสเปก
     */
    public CertificateStatus compute(Certificate cert) {
        return computeAt(cert, today());
    }

    public CertificateStatus computeAt(Certificate cert, LocalDate referenceDate) {
        if (cert == null) {
            return CertificateStatus.ACTIVE;
        }
        CertificateStatus stored = cert.getStatus();
        if (stored == CertificateStatus.REVOKED) {
            return CertificateStatus.REVOKED;
        }
        if (stored == CertificateStatus.REVOCATION_PENDING) {
            return CertificateStatus.REVOCATION_PENDING;
        }
        if (stored == CertificateStatus.SUSPENDED) {
            return CertificateStatus.SUSPENDED;
        }

        LocalDate expiry = cert.getExpiryDate();
        if (expiry != null && referenceDate.isAfter(expiry)) {
            return CertificateStatus.EXPIRED;
        }

        LocalDate validFrom = cert.getValidFrom();
        if (validFrom != null && referenceDate.isBefore(validFrom)) {
            return CertificateStatus.NOT_YET_VALID;
        }

        if (expiry != null) {
            long daysRemaining = ChronoUnit.DAYS.between(referenceDate, expiry);
            if (daysRemaining <= EXPIRING_SOON_DAYS) {
                return CertificateStatus.EXPIRING_SOON;
            }
        }

        return CertificateStatus.ACTIVE;
    }
}

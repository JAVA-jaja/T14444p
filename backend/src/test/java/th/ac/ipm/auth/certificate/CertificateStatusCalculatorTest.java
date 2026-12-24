package th.ac.ipm.auth.certificate;

import org.junit.jupiter.api.Test;
import th.ac.ipm.auth.certificate.model.Certificate;
import th.ac.ipm.auth.certificate.model.CertificateStatus;
import th.ac.ipm.auth.certificate.service.CertificateStatusCalculator;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CertificateStatusCalculatorTest {

    private final LocalDate fixedToday = LocalDate.of(2026, 12, 8);
    private final CertificateStatusCalculator calculator = new CertificateStatusCalculator(
            Clock.fixed(fixedToday.atStartOfDay(CertificateStatusCalculator.BANGKOK_ZONE).toInstant(),
                    CertificateStatusCalculator.BANGKOK_ZONE)
    );

    @Test
    void exactExpiryDate_isExpiringSoon_notExpired() {
        Certificate cert = baseCert(fixedToday.minusDays(100), fixedToday);
        assertEquals(CertificateStatus.EXPIRING_SOON, calculator.compute(cert));
    }

    @Test
    void thirtyDaysRemaining_isExpiringSoon() {
        Certificate cert = baseCert(fixedToday.minusDays(10), fixedToday.plusDays(30));
        assertEquals(CertificateStatus.EXPIRING_SOON, calculator.compute(cert));
    }

    @Test
    void thirtyOneDaysRemaining_isActive() {
        Certificate cert = baseCert(fixedToday.minusDays(10), fixedToday.plusDays(31));
        assertEquals(CertificateStatus.ACTIVE, calculator.compute(cert));
    }

    @Test
    void oneDayPastExpiry_isExpired() {
        Certificate cert = baseCert(fixedToday.minusDays(100), fixedToday.minusDays(1));
        assertEquals(CertificateStatus.EXPIRED, calculator.compute(cert));
    }

    @Test
    void beforeValidFrom_isNotYetValid() {
        Certificate cert = baseCert(fixedToday.plusDays(5), fixedToday.plusDays(365));
        assertEquals(CertificateStatus.NOT_YET_VALID, calculator.compute(cert));
    }

    @Test
    void storedRevokedOrSuspended_takesPrecedenceOverDates() {
        Certificate suspended = baseCert(fixedToday.minusDays(10), fixedToday.plusDays(100));
        suspended.setStatus(CertificateStatus.SUSPENDED);
        assertEquals(CertificateStatus.SUSPENDED, calculator.compute(suspended));

        Certificate pendingRevoke = baseCert(fixedToday.minusDays(10), fixedToday.minusDays(5));
        pendingRevoke.setStatus(CertificateStatus.REVOCATION_PENDING);
        assertEquals(CertificateStatus.REVOCATION_PENDING, calculator.compute(pendingRevoke));

        Certificate revoked = baseCert(fixedToday.minusDays(10), fixedToday.plusDays(100));
        revoked.setStatus(CertificateStatus.REVOKED);
        assertEquals(CertificateStatus.REVOKED, calculator.compute(revoked));
    }

    private Certificate baseCert(LocalDate validFrom, LocalDate expiryDate) {
        Certificate c = new Certificate();
        c.setStatus(CertificateStatus.ACTIVE);
        c.setIssueDate(validFrom);
        c.setValidFrom(validFrom);
        c.setExpiryDate(expiryDate);
        return c;
    }
}

package th.ac.ipm.auth.certificate.model;

public enum CertificateStatus {
    ACTIVE("ใช้งานได้ปกติ"),
    EXPIRING_SOON("ใกล้หมดอายุ"),
    EXPIRED("หมดอายุ"),
    NOT_YET_VALID("ยังไม่ถึงวันเริ่มรับรอง"),
    SUSPENDED("ถูกระงับชั่วคราว"),
    REVOCATION_PENDING("รอพิจารณาเพิกถอน"),
    REVOKED("ถูกเพิกถอน");

    private final String thaiLabel;

    CertificateStatus(String thaiLabel) {
        this.thaiLabel = thaiLabel;
    }

    public String getThaiLabel() {
        return thaiLabel;
    }
}

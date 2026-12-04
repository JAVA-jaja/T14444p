package th.ac.ipm.auth.plant.model;

public enum PlantStatus {
    NATIVE("พันธุ์พื้นเมือง"),
    NEW_REGISTERED("พันธุ์ใหม่ที่จดทะเบียน"),
    CONTROLLED("พันธุ์ควบคุม");

    private final String thaiLabel;

    PlantStatus(String thaiLabel) {
        this.thaiLabel = thaiLabel;
    }

    public String getThaiLabel() {
        return thaiLabel;
    }
}

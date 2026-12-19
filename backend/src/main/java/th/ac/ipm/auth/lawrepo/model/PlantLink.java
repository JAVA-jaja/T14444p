package th.ac.ipm.auth.lawrepo.model;


/** Link between a law and a plant of ระบบทะเบียนพันธุ์พืช (only the plantId is stored). */
public class PlantLink {
    public String plantId;
    public String relation;
    /** Filled from the plant registry when the law is read; not stored. */
    public String plantName;

    public PlantLink() { }
    public PlantLink(String plantId, String relation) { this.plantId = plantId; this.relation = relation; }
}

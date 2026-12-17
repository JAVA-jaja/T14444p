package th.ac.ipm.auth.plantcheck.model;

import java.util.List;

/** U9: which plant (plantId from ระบบทะเบียนพันธุ์พืช), varieties (null = every variety), activities and
 *  destination countries (only for requirements of the destination country) a version applies to. */
public class Applicability {
    public String plantId;
    public List<String> varietyIds;
    public List<String> activities;
    public List<String> countries;
}

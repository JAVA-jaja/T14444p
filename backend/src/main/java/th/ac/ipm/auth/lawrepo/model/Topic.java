package th.ac.ipm.auth.lawrepo.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

/** A topic (3.8) used to group laws. Stored in table Topic. */
public class Topic {
    public String id; // T1, … (display code)
    public String name;
    @JsonIgnore public String uuid; // Topic_Id

    public Topic() { }
    public Topic(String id, String name) { this.id = id; this.name = name; }
}

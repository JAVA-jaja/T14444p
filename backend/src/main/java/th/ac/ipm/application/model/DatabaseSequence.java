package th.ac.ipm.application.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** Atomic counter document used to generate sequential integer IDs in MongoDB. */
@Document(collection = "counters")
public class DatabaseSequence {
    @Id
    private String id;
    private int seq;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public int getSeq() { return seq; }
    public void setSeq(int seq) { this.seq = seq; }
}

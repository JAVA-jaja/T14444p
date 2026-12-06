package th.ac.ipm.auth.lawrepo.db;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** Table "Topic". Diagram: Topic_Id (PK), topicName, Description. Added: topicNo (display code T1). */
@Document("topics")
public class TopicRecord {
    @Id public String id;                 // Topic_Id (UUID)
    @Indexed(unique = true) public String topicName;
    public String description;
    @Indexed(unique = true) public int topicNo; // added
}

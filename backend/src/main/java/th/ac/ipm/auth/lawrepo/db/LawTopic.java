package th.ac.ipm.auth.lawrepo.db;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

/** Table "LawTopic" (Law ↔ Topic). Diagram: law_Id (PK, FK), Topic_Id (PK, FK) — the pair is unique (compound index);
 *  MongoDB still needs its own _id. */
@Document("law_topics")
@CompoundIndex(name = "law_topic", def = "{'lawId': 1, 'topicId': 1}", unique = true)
public class LawTopic {
    @Id public String id;
    public String lawId;
    public String topicId;
}

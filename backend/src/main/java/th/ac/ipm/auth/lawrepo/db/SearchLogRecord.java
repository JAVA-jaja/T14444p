package th.ac.ipm.auth.lawrepo.db;

import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** Table "SearchLog" of the combined diagram (SearchHistory in the law-repository diagram). Diagram: log_id (PK), keyword,
 *  search_type, result_count, searched_at. Added: userName (who searched — the "my search history" page) and conditions
 *  (every condition used, as shown to the user). */
@Document("search_logs")
public class SearchLogRecord {
    @Id public String id;                 // log_id (UUID)
    public String keyword;
    public String searchType;             // FullText, LawName, Plant, Topic, Type, Status (joined with " + ")
    public int resultCount;
    public String searchedAt;
    @Indexed public String userName;      // added
    public List<String> conditions;       // added
}

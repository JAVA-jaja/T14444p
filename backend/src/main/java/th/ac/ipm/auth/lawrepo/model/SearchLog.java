package th.ac.ipm.auth.lawrepo.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.List;

/** Search log (3.4): conditions used and number of results, per user. Stored in table SearchLog. */
public class SearchLog {
    @JsonIgnore public String userId; // account id
    @JsonIgnore public String keyword;
    @JsonIgnore public String searchType;
    public String at;
    public List<String> conditions;
    public int resultCount;
}

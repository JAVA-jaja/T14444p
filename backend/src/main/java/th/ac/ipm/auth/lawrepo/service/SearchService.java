package th.ac.ipm.auth.lawrepo.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import th.ac.ipm.auth.lawrepo.model.Law;
import th.ac.ipm.auth.lawrepo.model.LawSummary;
import th.ac.ipm.auth.lawrepo.model.SearchLog;
import th.ac.ipm.auth.lawrepo.store.LawTable;
import th.ac.ipm.auth.lawrepo.store.SearchLogTable;
import th.ac.ipm.auth.lawrepo.store.SummaryTable;
import th.ac.ipm.auth.lawrepo.store.TopicTable;
import th.ac.ipm.auth.platform.PlantDirectory;
import th.ac.ipm.auth.platform.Sequences;

/** Search (3.4) by law name, plant name, topic, full text and summary text; one or many conditions together.
 *  Every search is logged (conditions + number of results) for the user who searched. */
@Service
public class SearchService {
    public record Scope(Boolean name, Boolean content, Boolean summary) { }
    public record Criteria(String keyword, Scope scope, String lawName, String plant, String topicId, String type, String status,
                           List<String> conditionLabels) { }

    private final LawTable laws;
    private final TopicTable topics;
    private final SummaryTable summaries;
    private final SearchLogTable logs;
    private final PlantDirectory plants;

    public SearchService(LawTable laws, TopicTable topics, SummaryTable summaries, SearchLogTable logs, PlantDirectory plants) {
        this.laws = laws; this.topics = topics; this.summaries = summaries; this.logs = logs; this.plants = plants;
    }

    private static String lower(String s) { return s == null ? "" : s.trim().toLowerCase(); }

    /** Ids of the laws that match every condition given. */
    public List<String> search(Criteria q, String userId) {
        Criteria c = q == null ? new Criteria(null, null, null, null, null, null, null, List.of()) : q;
        // U8 alternative flow 2: at least one condition (the web page checks this too)
        if (java.util.stream.Stream.of(c.keyword(), c.lawName(), c.plant(), c.topicId(), c.type(), c.status()).allMatch(LawRules::blank)) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,
                    "กรุณาระบุเงื่อนไขการค้นหาอย่างน้อย 1 ข้อ เช่น คำสำคัญ ชื่อกฎหมาย ชื่อพืช หรือหัวข้อ");
        }
        String kw = lower(c.keyword());
        boolean inName = c.scope() == null || c.scope().name() == null || c.scope().name();
        boolean inContent = c.scope() == null || c.scope().content() == null || c.scope().content();
        boolean inSummary = c.scope() == null || c.scope().summary() == null || c.scope().summary();
        Map<String, String> topicNames = topics.findAll().stream().collect(Collectors.toMap(t -> t.id, t -> t.name));
        Map<String, List<LawSummary>> summariesByLaw = summaries.findAll().stream().collect(Collectors.groupingBy(s -> s.lawId));

        List<Law> all = laws.findAll();
        all.sort(Comparator.comparingInt(l -> Sequences.number(l.id)));
        List<String> ids = new ArrayList<>();
        for (Law l : all) {
            if (!kw.isEmpty()) {
                StringBuilder hay = new StringBuilder();
                if (inName) hay.append(l.name).append(' ');
                if (inContent) l.versions.forEach(v -> hay.append(v.content).append(' '));
                if (inSummary) summariesByLaw.getOrDefault(l.id, List.of()).forEach(s -> s.sections.forEach(x -> hay.append(x.title()).append(' ').append(x.body()).append(' ')));
                boolean inText = hay.toString().toLowerCase().contains(kw);
                boolean inTopic = inName && l.topicIds.stream().anyMatch(t -> lower(topicNames.getOrDefault(t, t)).contains(kw));
                boolean inPlant = inName && l.plants.stream().anyMatch(p -> plants.plantName(p.plantId).contains(kw));
                if (!inText && !inTopic && !inPlant) continue;
            }
            if (!lower(c.lawName()).isEmpty() && !l.name.toLowerCase().contains(lower(c.lawName()))) continue;
            if (c.plant() != null && !c.plant().isBlank()) {
                String p = c.plant().trim();
                if (l.plants.stream().noneMatch(x -> plants.plantName(x.plantId).contains(p) || x.plantId.equalsIgnoreCase(p))) continue;
            }
            if (c.topicId() != null && !c.topicId().isBlank() && !l.topicIds.contains(c.topicId())) continue;
            if (c.type() != null && !c.type().isBlank() && !c.type().equals(l.type)) continue;
            if (c.status() != null && !c.status().isBlank() && !c.status().equals(l.status)) continue;
            ids.add(l.id);
        }

        SearchLog log = new SearchLog();
        log.userId = userId; log.at = LawRules.now(); log.resultCount = ids.size();
        log.keyword = kw.isEmpty() ? null : c.keyword().trim(); log.searchType = searchType(c);
        log.conditions = c.conditionLabels() == null ? List.of() : c.conditionLabels();
        logs.save(log);
        return ids;
    }

    /** Kinds of condition used, e.g. "keyword + plant" (SearchLog.search_type). */
    static String searchType(Criteria c) {
        List<String> kinds = new ArrayList<>();
        if (!lower(c.keyword()).isEmpty()) kinds.add("keyword");
        if (!lower(c.lawName()).isEmpty()) kinds.add("lawName");
        if (!lower(c.plant()).isEmpty()) kinds.add("plant");
        if (!lower(c.topicId()).isEmpty()) kinds.add("topic");
        if (!lower(c.type()).isEmpty()) kinds.add("type");
        if (!lower(c.status()).isEmpty()) kinds.add("status");
        return kinds.isEmpty() ? "all" : String.join(" + ", kinds);
    }

    /** The user's own search log (by account id: two people may have the same name), newest first. */
    public List<SearchLog> mine(String userId) { return logs.findTop20ByUserIdOrderByAtDesc(userId); }

}

package th.ac.ipm.auth.lawrepo.ocs;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** {@link OcsGateway} over HTTPS. The two addresses are the ones the OCS web pages themselves call
 *  (www.ocs.go.th/searchlaw-law and searchlaw.ocs.go.th/council-of-state). They are not a published API and may change:
 *  the addresses can be overridden with lawrepo.ocs.search-url / lawrepo.ocs.document-url.
 *  Called only when an Admin searches or imports (no crawling, no stored copies of other pages). */
@Component
public class OcsHttpGateway implements OcsGateway {
    private static final String AGENT = "SeedRights-LawRepository/1.0 (law import on Admin request)";
    private static final DateTimeFormatter DTM = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NORMAL)
            .sslContext(OcsTrust.sslContext()).build();
    private final ObjectMapper json = new ObjectMapper();
    private final String searchUrl;
    private final String documentUrl;

    public OcsHttpGateway(@Value("${lawrepo.ocs.search-url:https://www.ocs.go.th/searchlaw/indexs/list_table_search}") String searchUrl,
                          @Value("${lawrepo.ocs.document-url:https://searchlaw.ocs.go.th/ocs-api/public/doc/getLawDoc}") String documentUrl) {
        this.searchUrl = searchUrl;
        this.documentUrl = documentUrl;
    }

    @Override
    public String search(String words, int page, int perPage) {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("query[tab_type]", "law");
        form.put("query[type_view]", "law");
        form.put("query[q]", words);
        form.put("query[sort]", "default");
        form.put("query[topic]", "1");          // search in the law name
        form.put("query[content]", "0");
        form.put("query[sublaw]", "0");
        form.put("query[synonyms]", "0");
        form.put("query[lawCategoryName]", "1B,1C"); // พระราชบัญญัติ, พระราชกำหนด
        form.put("query[stateName]", "01,02");      // current, not yet in force
        form.put("query[onlyMatchChild]", "0");
        form.put("pagination[page]", String.valueOf(page));
        form.put("pagination[perpage]", String.valueOf(perPage));
        String body = form.entrySet().stream()
                .map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8) + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));
        return send(HttpRequest.newBuilder(URI.create(searchUrl))
                .header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(body)));
    }

    @Override
    public String document(String timelineId) {
        Map<String, Object> header = new LinkedHashMap<>();
        header.put("reqId", String.valueOf(System.currentTimeMillis()));
        header.put("reqChannel", "WEB");
        header.put("reqDtm", LocalDateTime.now().format(DTM));
        header.put("reqBy", "unknow"); // the value the OCS page sends for visitors who are not signed in
        header.put("serviceName", "getPublicLawDoc");
        header.put("uuid", UUID.randomUUID().toString());
        Map<String, Object> body = Map.of("reqHeader", header, "reqBody", Map.of("isTransEng", false, "timelineId", timelineId));
        try {
            return send(HttpRequest.newBuilder(URI.create(documentUrl))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body))));
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private String send(HttpRequest.Builder request) {
        try {
            HttpResponse<String> r = http.send(request.timeout(Duration.ofSeconds(25)).header("User-Agent", AGENT)
                    .header("Accept", "application/json, text/plain, */*").build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (r.statusCode() != 200) throw new OcsUnavailableException("OCS answered HTTP " + r.statusCode(), null);
            return r.body();
        } catch (IOException e) {
            throw new OcsUnavailableException("OCS cannot be reached: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new OcsUnavailableException("interrupted", e);
        }
    }
}

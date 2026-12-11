package th.ac.ipm.auth.users;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.auth.platform.CurrentUser;
import th.ac.ipm.auth.platform.master.SupportRequest;

@RestController
@RequestMapping("/api/support-requests")
public class SupportRequestController {
    private static final Set<String> CATEGORIES = Set.of("login", "access", "plant-data", "system", "other");
    private final MongoTemplate mongo;

    public SupportRequestController(MongoTemplate mongo) { this.mongo = mongo; }

    /** Public so users can contact support before signing in. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SupportRequest create(@Valid @RequestBody CreateRequest input) {
        if (!CATEGORIES.contains(input.category())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "กรุณาเลือกประเภทปัญหาที่ถูกต้อง");
        }
        SupportRequest request = new SupportRequest();
        request.name = input.name().trim();
        request.email = input.email().trim().toLowerCase(java.util.Locale.ROOT);
        request.category = input.category();
        request.details = input.details().trim();
        return mongo.insert(request, "support_requests");
    }

    @GetMapping
    public List<SupportRequest> list(HttpServletRequest servletRequest) {
        requireAdmin(servletRequest);
        return mongo.find(new Query().with(Sort.by(Sort.Direction.DESC, "createdAt")), SupportRequest.class, "support_requests");
    }

    @PatchMapping("/{id}")
    public SupportRequest review(@PathVariable String id, @Valid @RequestBody ReviewRequest input, HttpServletRequest servletRequest) {
        CurrentUser admin = requireAdmin(servletRequest);
        if (!"pending".equals(input.status()) && !"reviewed".equals(input.status())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "สถานะรายการไม่ถูกต้อง");
        }
        SupportRequest request = mongo.findById(id, SupportRequest.class, "support_requests");
        if (request == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "ไม่พบรายการแจ้งปัญหา");
        request.status = input.status();
        request.adminNote = input.adminNote() == null ? "" : input.adminNote().trim();
        request.reviewedAt = "reviewed".equals(input.status()) ? Instant.now() : null;
        request.reviewedBy = "reviewed".equals(input.status()) ? admin.name() : null;
        return mongo.save(request, "support_requests");
    }

    private static CurrentUser requireAdmin(HttpServletRequest request) {
        return CurrentUser.from(request).require(CurrentUser.ADMIN);
    }

    public record CreateRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 40) String category,
            @NotBlank @Size(min = 10, max = 3000) String details) { }

    public record ReviewRequest(
            @NotBlank @Size(max = 20) String status,
            @Size(max = 1500) String adminNote) { }
}

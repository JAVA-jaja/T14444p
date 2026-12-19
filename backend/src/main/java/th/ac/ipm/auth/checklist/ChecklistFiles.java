package th.ac.ipm.auth.checklist;

import com.mongodb.client.gridfs.model.GridFSFile;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.core.io.Resource;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.gridfs.GridFsTemplate;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.data.mongodb.core.query.Criteria.where;

/** Stores the actual document in MongoDB GridFS and returns its reference. */
@Component
public class ChecklistFiles {
    private final GridFsTemplate files;

    public ChecklistFiles(GridFsTemplate files) { this.files = files; }

    public String store(MultipartFile file, List<String> acceptedTypes, int maxFileSizeMb) {
        String name = file.getOriginalFilename();
        String extension = name == null || !name.contains(".") ? "" : name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        if (file.isEmpty() || !acceptedTypes.contains(extension) || file.getSize() > maxFileSizeMb * 1024L * 1024L) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ชนิดหรือขนาดไฟล์ไม่ตรงกับรายการเอกสาร");
        }
        try (var stream = file.getInputStream()) {
            return files.store(stream, name, file.getContentType() == null ? "application/octet-stream" : file.getContentType(),
                    new Document("module", "checklist")).toHexString();
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "ไม่สามารถบันทึกไฟล์ได้", e);
        }
    }

    public ResponseEntity<Resource> download(String id) {
        GridFSFile file = find(id);
        if (file == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "ไม่พบไฟล์");
        var resource = files.getResource(file);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(file.getFilename(), StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(resource);
    }

    public void delete(String id) {
        if (id != null && ObjectId.isValid(id)) files.delete(Query.query(where("_id").is(new ObjectId(id))));
    }

    private GridFSFile find(String id) {
        if (id == null || !ObjectId.isValid(id)) return null;
        return files.findOne(Query.query(where("_id").is(new ObjectId(id))));
    }
}

package th.ac.ipm.application.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

public record UploadedFileResponse(
        @JsonProperty("FileName") String fileName,
        @JsonProperty("FileUrl") String fileUrl,
        @JsonProperty("FileType") String fileType,
        @JsonProperty("UploadedAt") Instant uploadedAt
) {
    @JsonProperty("fileName")
    public String lowerFileName() { return fileName; }

    @JsonProperty("fileUrl")
    public String lowerFileUrl() { return fileUrl; }

    @JsonProperty("fileType")
    public String lowerFileType() { return fileType; }

    @JsonProperty("uploadedAt")
    public Instant lowerUploadedAt() { return uploadedAt; }
}

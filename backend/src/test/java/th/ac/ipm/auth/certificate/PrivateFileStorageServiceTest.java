package th.ac.ipm.auth.certificate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import th.ac.ipm.auth.certificate.exception.CertException;
import th.ac.ipm.auth.certificate.model.StoredFile;
import th.ac.ipm.auth.certificate.repository.StoredFileRepository;
import th.ac.ipm.auth.certificate.security.CertUserPrincipal;
import th.ac.ipm.auth.certificate.service.PrivateFileStorageService;

import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class PrivateFileStorageServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void storeSingle_validPdf_savesOutsidePublicPath() {
        StoredFileRepository repo = Mockito.mock(StoredFileRepository.class);
        when(repo.save(any(StoredFile.class))).thenAnswer(inv -> {
            StoredFile sf = inv.getArgument(0);
            sf.setId("file-1");
            return sf;
        });

        PrivateFileStorageService service = new PrivateFileStorageService(tempDir.toString(), repo);
        MockMultipartFile pdf = new MockMultipartFile("evidence", "proof.pdf", "application/pdf", "%PDF-1.4\n...".getBytes());

        StoredFile saved = service.storeSingle(pdf, "VERIFIER-001", "REVOKE_EVIDENCE");
        assertEquals("file-1", saved.getId());
        assertTrue(saved.getStoredName().endsWith(".pdf"));
        assertEquals("application/pdf", saved.getContentType());
    }

    @Test
    void storeSingle_spoofedPdfContent_throws400() {
        StoredFileRepository repo = Mockito.mock(StoredFileRepository.class);
        PrivateFileStorageService service = new PrivateFileStorageService(tempDir.toString(), repo);
        MockMultipartFile fakePdf = new MockMultipartFile("attachments", "evil.pdf", "application/pdf", "<html>not pdf</html>".getBytes());

        CertException ex = assertThrows(CertException.class, () -> service.storeSingle(fakePdf, "FARMER-001", "RENEWAL_ATTACHMENT"));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertEquals(PrivateFileStorageService.INVALID_ATTACHMENT_MSG, ex.getMessage());
    }

    @Test
    void storeSingle_oversizedFile_throws400() {
        StoredFileRepository repo = Mockito.mock(StoredFileRepository.class);
        PrivateFileStorageService service = new PrivateFileStorageService(tempDir.toString(), repo);
        byte[] big = new byte[(int) PrivateFileStorageService.MAX_FILE_BYTES + 1];
        big[0] = '%'; big[1] = 'P'; big[2] = 'D'; big[3] = 'F'; big[4] = '-';
        MockMultipartFile bigPdf = new MockMultipartFile("attachments", "big.pdf", "application/pdf", big);

        CertException ex = assertThrows(CertException.class, () -> service.storeSingle(bigPdf, "FARMER-001", "RENEWAL_ATTACHMENT"));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void authorizeAndGetMeta_farmerB_cannotAccessFarmerAFile() {
        StoredFileRepository repo = Mockito.mock(StoredFileRepository.class);
        StoredFile meta = new StoredFile();
        meta.setId("file-a");
        meta.setOwnerId("FARMER-001");
        when(repo.findById("file-a")).thenReturn(Optional.of(meta));

        PrivateFileStorageService service = new PrivateFileStorageService(tempDir.toString(), repo);
        CertUserPrincipal farmerB = new CertUserPrincipal("FARMER-002", "นางมาลี รักษ์ดิน", "Farmer");

        CertException ex = assertThrows(CertException.class, () -> service.authorizeAndGetMeta("file-a", farmerB));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }
}

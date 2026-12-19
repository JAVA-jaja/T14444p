package th.ac.ipm.auth.plant.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;
import th.ac.ipm.auth.plant.dto.PlantVarietyPageResponse;
import th.ac.ipm.auth.plant.dto.PlantVarietyRequest;
import th.ac.ipm.auth.plant.exception.PlantException;
import th.ac.ipm.auth.plant.model.PlantStatus;
import th.ac.ipm.auth.plant.model.PlantVariety;
import th.ac.ipm.auth.plant.model.PlantVarietyHistory;
import th.ac.ipm.auth.plant.security.PlantAuthResolver;
import th.ac.ipm.auth.plant.security.PlantOfficerPrincipal;
import th.ac.ipm.auth.plant.service.PlantVarietyService;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/plant-varieties")
public class PlantVarietyController {

    private final PlantVarietyService plantService;
    private final PlantAuthResolver authResolver;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    public PlantVarietyController(
            PlantVarietyService plantService,
            PlantAuthResolver authResolver,
            ObjectMapper objectMapper,
            Validator validator
    ) {
        this.plantService = plantService;
        this.authResolver = authResolver;
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    @GetMapping
    public ResponseEntity<PlantVarietyPageResponse> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) PlantStatus status,
            @RequestParam(required = false) String plantType,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(plantService.search(search, status, plantType, page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PlantVariety> getById(@PathVariable String id) {
        return ResponseEntity.ok(plantService.findById(id));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PlantVariety> create(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            MultipartHttpServletRequest servletRequest,
            @RequestPart(value = "photos", required = false) MultipartFile[] photos
    ) {
        PlantOfficerPrincipal officer = authResolver.requireVerifier(authorization);
        PlantVarietyRequest request = parseAndValidate(extractDataJson(servletRequest));
        PlantVariety created = plantService.create(request, photos, officer);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PlantVariety> update(
            @PathVariable String id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            MultipartHttpServletRequest servletRequest,
            @RequestPart(value = "photos", required = false) MultipartFile[] photos
    ) {
        PlantOfficerPrincipal officer = authResolver.requireVerifier(authorization);
        PlantVarietyRequest request = parseAndValidate(extractDataJson(servletRequest));
        return ResponseEntity.ok(plantService.update(id, request, photos, officer));
    }

    @GetMapping("/{id}/histories")
    public ResponseEntity<List<PlantVarietyHistory>> getHistories(
            @PathVariable String id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization
    ) {
        authResolver.requireVerifier(authorization);
        return ResponseEntity.ok(plantService.getHistories(id));
    }

    private String extractDataJson(MultipartHttpServletRequest servletRequest) {
        String param = servletRequest.getParameter("data");
        if (StringUtils.hasText(param)) {
            return param;
        }
        MultipartFile part = servletRequest.getFile("data");
        if (part != null && !part.isEmpty()) {
            try {
                return new String(part.getBytes(), StandardCharsets.UTF_8);
            } catch (IOException ex) {
                throw new PlantException(HttpStatus.BAD_REQUEST, "กรุณากรอกข้อมูลสำคัญให้ครบถ้วน");
            }
        }
        return null;
    }

    private PlantVarietyRequest parseAndValidate(String dataJson) {
        if (!StringUtils.hasText(dataJson)) {
            throw new PlantException(HttpStatus.BAD_REQUEST, "กรุณากรอกข้อมูลสำคัญให้ครบถ้วน");
        }
        PlantVarietyRequest request;
        try {
            request = objectMapper.readValue(dataJson, PlantVarietyRequest.class);
        } catch (Exception ex) {
            throw new PlantException(HttpStatus.BAD_REQUEST, "กรุณากรอกข้อมูลสำคัญให้ครบถ้วน");
        }
        Set<ConstraintViolation<PlantVarietyRequest>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            Map<String, String> errors = new LinkedHashMap<>();
            for (ConstraintViolation<PlantVarietyRequest> v : violations) {
                errors.put(v.getPropertyPath().toString(), v.getMessage());
            }
            throw new PlantException(HttpStatus.BAD_REQUEST, "กรุณากรอกข้อมูลสำคัญให้ครบถ้วน", errors);
        }
        return request;
    }
}

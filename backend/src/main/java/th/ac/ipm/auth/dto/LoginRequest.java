package th.ac.ipm.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "กรุณากรอกชื่อผู้ใช้หรืออีเมล") String username,
        @NotBlank(message = "กรุณากรอกรหัสผ่าน") String password,
        boolean remember) { }

package cn.edu.hebeu.smbp.dto.m2;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NoticeForm(@NotBlank @Size(max = 120) String title, @NotBlank @Size(max = 16000) String content,
                         @jakarta.validation.constraints.Pattern(regexp="ADMIN|FINANCE|DOCTOR|PHARMACIST|PATIENT|CASHIER") String targetRole,
                         @jakarta.validation.constraints.Positive Long targetDept) {
    public NoticeForm(String title, String content) { this(title, content, null, null); }
}

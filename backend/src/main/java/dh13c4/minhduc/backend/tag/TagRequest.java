package dh13c4.minhduc.backend.tag;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Du lieu tao/sua Tag. Khop voi core.tag: name toi da 50 ky tu (unique),
 * color la #RRGGBB (varchar(7)) hoac de trong.
 */
public record TagRequest(
        @NotBlank @Size(max = 50) String name,
        @Pattern(regexp = "^#[0-9A-Fa-f]{6}$") String color) {
}

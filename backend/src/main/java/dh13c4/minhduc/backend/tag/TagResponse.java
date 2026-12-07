package dh13c4.minhduc.backend.tag;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Du lieu tra ve cua Tag. id va name luon co (danh dau bat buoc de type phia
 * frontend khong bi "?"); color de trong thi khong xuat hien trong JSON.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TagResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
        String color) {

    static TagResponse from(Tag tag) {
        return new TagResponse(tag.getId(), tag.getName(), tag.getColor());
    }
}

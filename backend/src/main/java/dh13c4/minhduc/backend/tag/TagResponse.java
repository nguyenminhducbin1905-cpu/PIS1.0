package dh13c4.minhduc.backend.tag;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotNull;

/**
 * Du lieu tra ve cua Tag. id va name luon co (@NotNull de type phia frontend khong bi "?");
 * color de trong thi khong xuat hien trong JSON.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TagResponse(@NotNull Long id, @NotNull String name, String color) {

    static TagResponse from(Tag tag) {
        return new TagResponse(tag.getId(), tag.getName(), tag.getColor());
    }
}

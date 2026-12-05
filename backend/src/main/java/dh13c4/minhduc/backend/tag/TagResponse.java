package dh13c4.minhduc.backend.tag;

public record TagResponse(Long id, String name, String color) {

    static TagResponse from(Tag tag) {
        return new TagResponse(tag.getId(), tag.getName(), tag.getColor());
    }
}

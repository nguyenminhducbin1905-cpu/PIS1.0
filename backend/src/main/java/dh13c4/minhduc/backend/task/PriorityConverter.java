package dh13c4.minhduc.backend.task;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Chuyen Priority (ten) thanh smallint (1 den 3) trong cot task.priority va nguoc lai. */
@Converter
public class PriorityConverter implements AttributeConverter<Priority, Short> {

    @Override
    public Short convertToDatabaseColumn(Priority priority) {
        return priority == null ? null : priority.code();
    }

    @Override
    public Priority convertToEntityAttribute(Short code) {
        return code == null ? null : Priority.fromCode(code);
    }
}

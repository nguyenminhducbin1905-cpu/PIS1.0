package dh13c4.minhduc.backend.task;

/** Mot dong du lieu toi thieu de tinh tien do (SRS R9); lay tu truy van, khong phai entity. */
public record TaskProgressRow(Long id, Long projectId, Long parentTaskId, TaskStatus status, int progress) {
}

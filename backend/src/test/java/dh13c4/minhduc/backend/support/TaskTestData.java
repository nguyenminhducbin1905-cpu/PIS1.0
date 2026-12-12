package dh13c4.minhduc.backend.support;

import dh13c4.minhduc.backend.task.Task;
import dh13c4.minhduc.backend.task.TaskStatus;
import java.time.Instant;

/** Tao Task mau thoa cac CHECK cua DB (TODO thi 0, DONE thi 100 kem completed_at, CANCELLED kem cancelled_at). */
public final class TaskTestData {

    private TaskTestData() {
    }

    /**
     * @param progress chi co y nghia voi IN_PROGRESS; TODO luon 0, DONE luon 100
     */
    public static Task task(Long projectId, Long parentTaskId, TaskStatus status, int progress) {
        Task task = new Task();
        task.setProjectId(projectId);
        task.setParentTaskId(parentTaskId);
        task.setTitle("zz-test-task");
        task.setStatus(status);
        switch (status) {
            case TODO -> task.setProgress(0);
            case IN_PROGRESS -> task.setProgress(progress);
            case DONE -> {
                task.setProgress(100);
                task.setCompletedAt(Instant.now());
            }
            case CANCELLED -> {
                task.setProgress(progress);
                task.setCancelledAt(Instant.now());
            }
        }
        return task;
    }
}

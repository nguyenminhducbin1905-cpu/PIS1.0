package dh13c4.minhduc.backend.task;

/** Trang thai Task (khop CHECK trong V1). TODO, IN_PROGRESS la viec "mo"; DONE, CANCELLED la viec "da dong". */
public enum TaskStatus {
    TODO,
    IN_PROGRESS,
    DONE,
    CANCELLED;

    public boolean isOpen() {
        return this == TODO || this == IN_PROGRESS;
    }
}

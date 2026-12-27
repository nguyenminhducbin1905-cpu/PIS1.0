import { useState } from "react"

import { Card } from "@/components/ui/card"
import { CreatePanel } from "@/components/ui/create-panel"
import { PageHeader } from "@/components/ui/page-header"
import { useEvents } from "@/features/event/event-api"
import {
  countEventsLinkedToTask,
  keptEventsSentence,
} from "@/features/event/event-links"
import { useProjects } from "@/features/project/project-api"
import {
  countRemindersOf,
  useAccountClock,
} from "@/features/reminder/reminder-api"
import { useReminderRetry } from "@/features/reminder/reminder-hooks"
import { ReminderManager } from "@/features/reminder/reminder-manager"
import { taskPresets } from "@/features/reminder/reminder-presets"
import { ReminderRetryNotice } from "@/features/reminder/reminder-retry-notice"
import { useTags } from "@/features/tag/tag-api"
import { useToday } from "@/features/today/today-api"
import { describeApiError } from "@/lib/api/errors"
import {
  parseIdFilter,
  useCreateOnArrival,
  useUrlParam,
} from "@/lib/url-filter"
import type { ReminderInput } from "@/features/reminder/reminder-api"
import { ReschedulePanel } from "./reschedule-panel"
import {
  useCreateTask,
  useDeleteTask,
  useTaskCommand,
  useTasks,
  useUpdateTask,
  type Task,
  type TaskCommand,
  type TaskScope,
} from "./task-api"
import { filterCards, filterSummary, isFiltering, toCards } from "./task-filter"
import { SCOPE_ALL, TaskFilterBar } from "./task-filter-bar"
import {
  TaskForm,
  type BlockerOption,
  type ParentOption,
  type ProjectOption,
  type TagOption,
} from "./task-form"
import { TaskItem } from "./task-item"
import { isOpenStatus } from "./task-labels"
import { closedBy, offerUndo } from "./undo"
import { useTaskFilter } from "./use-task-filter"

const FORM_ERRORS = {
  400: "Dữ liệu không hợp lệ (tiêu đề tối đa 255 ký tự, số phút không âm, Tag, Project hoặc task cha không tồn tại).",
  404: "Task không còn tồn tại.",
  409: "Không thực hiện được: Project hoặc Goal chứa task đã đóng, task cha đã hủy, subtask không thể có subtask, hoặc quan hệ chặn tạo vòng chờ nhau (kể cả giữa task cha và subtask của nó). Hãy khôi phục hoặc đổi quan hệ rồi thử lại.",
}

const STALE = "Trạng thái đã thay đổi, danh sách đã được làm mới."

/** Thông báo chính xác theo mã lỗi nghiệp vụ của backend (ConflictCode); ưu tiên hơn các câu chung theo mã trạng thái. */
const CONFLICT_MESSAGES: Record<string, string> = {
  BLOCK_CYCLE:
    "Quan hệ chặn tạo vòng chờ nhau (A chờ B và B chờ lại A, trực tiếp hoặc qua nhiều task). Hãy chọn task chặn khác.",
  PARENT_CHILD_BLOCK:
    "Task cha và subtask của nó không chặn nhau (task cha vốn đã chờ các subtask).",
  SUBTASK_DEPTH: "Subtask không thể có subtask (chỉ một cấp).",
  HAS_SUBTASKS:
    "Task đã có subtask nên không thể trở thành subtask của task khác.",
  PARENT_CANCELLED: "Task cha đã hủy: hãy mở lại task cha trước.",
  PARENT_DERIVED:
    "Task cha tự tính trạng thái và tiến độ theo subtask, không đặt tay được. Hãy thao tác trên subtask.",
  PROJECT_CLOSED: "Project đã xong hoặc đã cất: hãy khôi phục Project trước.",
  GOAL_CLOSED:
    "Goal chứa Project đã xong hoặc đã cất: hãy khôi phục Goal trước.",
  TASK_CANCELLED: "Task đã hủy: chỉ Mở lại được.",
  NOT_REOPENABLE: "Chỉ mở lại được task đã xong hoặc đã hủy.",
  NOT_CANCELABLE:
    "Chỉ hủy được task đang mở (task đã xong phải mở lại trước, task đã hủy thì không hủy lại).",
}

/** 409 mang nghia khac nhau tuy thao tac. */
function commandConflict(type: TaskCommand["type"]): string {
  switch (type) {
    case "progress":
    case "status":
      return "Không đặt được: task cha tự tính theo subtask, task đã hủy chỉ mở lại được, hoặc Project/Goal chứa task đã đóng."
    case "reopen":
      return "Không mở lại được: Project, Goal hoặc task cha chứa task này đã đóng (hãy khôi phục trước), hoặc task cha tự tính theo subtask."
    case "cancel":
      return "Không hủy được: task đã xong (hãy mở lại trước) hoặc đã bị hủy."
    case "reschedule":
      return STALE
  }
}

type Panel = { kind: "edit" | "reschedule" | "subtask"; taskId: number }

export function TaskPage() {
  // Pham vi xem nam tren URL (?project=5, ?project=inbox) de trang Goal link thang toi day.
  const [projectParam, setProjectParam] = useUrlParam("project")
  // Den tu menu "Tạo mới" cua trang Hom nay (?create=1): mo san khung Them task.
  const createOnArrival = useCreateOnArrival()
  const [panel, setPanel] = useState<Panel | null>(null)
  // Viec vua them luon hien, du khong khop bo loc dang chon; doi bo loc thi thoi.
  const [createdId, setCreatedId] = useState<number>()
  // Doi key de form them duoc dat lai tu dau sau khi them thanh cong hoac doi pham vi xem.
  const [createFormKey, setCreateFormKey] = useState(0)
  // Moc "bay gio" lay mot lan khi mo trang de danh dau qua han on dinh.
  const [now] = useState(() => Date.now())
  const { data: clock } = useAccountClock()
  // Cac dong dang mo chi tiet. Task cha gap san: danh sach ngan lai, subtask sap toi han da co o trang Hom nay.
  const [openIds, setOpenIds] = useState<ReadonlySet<number>>(new Set())

  const { data: projects } = useProjects()
  const scopeValue =
    parseIdFilter(
      projectParam,
      ["inbox"],
      projects?.map((project) => project.id)
    ) ?? SCOPE_ALL
  const scope: TaskScope =
    scopeValue === SCOPE_ALL || scopeValue === "inbox"
      ? scopeValue
      : Number(scopeValue)

  const { data: tasks, error } = useTasks(scope)
  // Danh sach day du de chon task chan (cho phep chan xuyen Project, Inbox) va dem task dang cho khi xoa.
  const { data: allTasks } = useTasks("all")
  // Dem su kien se mat lien ket khi xoa task (SRS E5).
  const { data: events } = useEvents()
  const { data: tags } = useTags()
  const { filter, setSearch, choose } = useTaskFilter(
    tags?.map((tag) => tag.id)
  )
  const byToday = filter.due !== null && filter.due !== "none"
  const today = useToday(byToday)
  const createTask = useCreateTask()
  const updateTask = useUpdateTask()
  const deleteTask = useDeleteTask()
  const command = useTaskCommand()
  const reminderRetry = useReminderRetry()

  const busy = command.isPending || deleteTask.isPending

  const projectOptions: ProjectOption[] = (projects ?? []).map((project) => ({
    id: project.id,
    name: project.name,
    closed: project.status !== "ACTIVE",
  }))
  const projectNames = new Map(
    projectOptions.map((project) => [project.id, project.name])
  )
  const tagOptions: TagOption[] = (tags ?? []).map((tag) => ({
    id: tag.id,
    name: tag.name,
    color: tag.color,
  }))
  const tagsById = new Map(tagOptions.map((tag) => [tag.id, tag]))

  const cards = toCards(tasks ?? [])
  const subtasksOf = new Map(cards.map((card) => [card.task.id, card.subtasks]))
  // Loc theo moc gio thi phai doi ca du lieu trang Hom nay, neu khong se bao nham la khong co viec nao.
  const ready = tasks !== undefined && (!byToday || today.data !== undefined)
  const loadError = error ?? (byToday ? today.error : null)
  const shownCards = ready
    ? filterCards(cards, filter, today.data, [panel?.taskId, createdId])
    : []

  /** Task thuong co the lam cha; khong tinh task da huy (tru cha hien tai) va chinh no. */
  function parentOptionsFor(task?: Task): ParentOption[] {
    return cards
      .map((card) => card.task)
      .filter(
        (root) =>
          root.id !== task?.id &&
          (root.status !== "CANCELLED" || root.id === task?.parentTaskId)
      )
      .map((root) => ({ id: root.id, title: root.title }))
  }

  /**
   * Task dang mo co the chan task nay (tu moi Project va Inbox); bo task do, cha, con cua no va (khi them
   * subtask) cha co dinh. Giu task chan hien tai du da dong de form hien dung gia tri.
   */
  function blockerOptionsFor(
    task?: Task,
    extraExcludedId?: number
  ): BlockerOption[] {
    return (allTasks ?? [])
      .filter(
        (candidate) =>
          candidate.id !== task?.id &&
          candidate.id !== extraExcludedId &&
          candidate.id !== task?.parentTaskId &&
          candidate.parentTaskId !== task?.id &&
          (isOpenStatus(candidate.status) ||
            candidate.id === task?.blockedByTaskId)
      )
      .map((candidate) => ({
        id: candidate.id,
        title: candidate.title,
        where:
          candidate.projectId === undefined
            ? "Inbox"
            : (projectNames.get(candidate.projectId) ?? ""),
      }))
  }

  function toggleOpen(taskId: number) {
    setOpenIds((ids) => {
      const next = new Set(ids)
      if (!next.delete(taskId)) {
        next.add(taskId)
      }
      return next
    })
  }

  /** Dong viec (xong, huy) thanh cong thi moi Hoan tac; mo lai thi loi moi cu het dung nen cat di. */
  function run(next: TaskCommand, before: Task) {
    command.mutate(next, {
      onSuccess: () => offerUndo(closedBy(next, before)),
    })
  }

  function openPanel(kind: Panel["kind"], taskId: number) {
    updateTask.reset()
    createTask.reset()
    command.reset()
    setPanel({ kind, taskId })
  }

  function closePanel() {
    updateTask.reset()
    createTask.reset()
    command.reset()
    setPanel(null)
  }

  function handleCancel(task: Task) {
    const openSubtasks = (subtasksOf.get(task.id) ?? []).filter((child) =>
      isOpenStatus(child.status)
    ).length
    if (openSubtasks > 0) {
      const confirmed = window.confirm(
        `Hủy "${task.title}"? ${openSubtasks} subtask đang mở cũng sẽ bị hủy (subtask đã xong giữ nguyên).`
      )
      if (!confirmed) {
        return
      }
    }
    run({ type: "cancel", id: task.id }, task)
  }

  /** Tao nhac da chon trong form tao cho task vua luu; loi thi hien thong bao Thu lai o dau trang. */
  function addReminders(task: Task, reminders: ReminderInput[]) {
    void reminderRetry.addReminders(
      { kind: "task", id: task.id },
      task.title,
      reminders
    )
  }

  /** So nhac se xoa theo (ca cua subtask); doc truc tiep tu may chu, null khi khong doc duoc. */
  async function reminderSentence(task: Task, subtasks: number) {
    try {
      const count = await countRemindersOf({ kind: "task", id: task.id })
      return count > 0
        ? `Cũng xóa ${count} nhắc việc${subtasks > 0 ? " (gồm cả của subtask)" : ""}, liên kết Tag và lịch sử đổi hạn của task. `
        : "Cũng xóa liên kết Tag và lịch sử đổi hạn của task. "
    } catch {
      return "Cũng xóa nhắc việc, liên kết Tag và lịch sử đổi hạn của task. "
    }
  }

  async function handleDelete(task: Task) {
    const subtasks = subtasksOf.get(task.id)?.length ?? 0
    const waiting = (allTasks ?? []).filter(
      (other) => other.blockedByTaskId === task.id
    ).length
    const reminders = await reminderSentence(task, subtasks)
    const confirmed = window.confirm(
      `Xóa vĩnh viễn "${task.title}"? ` +
        (subtasks > 0 ? `Sẽ xóa luôn ${subtasks} subtask. ` : "") +
        (waiting > 0
          ? `${waiting} task đang chờ task này sẽ được mở chặn. `
          : "") +
        keptEventsSentence(
          countEventsLinkedToTask(events ?? [], allTasks ?? [], task.id)
        ) +
        reminders +
        "Nếu chỉ bỏ dở việc, hãy dùng Hủy việc."
    )
    if (confirmed) {
      deleteTask.mutate(task.id)
    }
  }

  const commandMessage = command.isError
    ? describeApiError(
        command.error,
        {
          404: FORM_ERRORS[404],
          409: command.variables
            ? commandConflict(command.variables.type)
            : STALE,
        },
        CONFLICT_MESSAGES
      )
    : null
  const isRescheduleError = command.variables?.type === "reschedule"
  const pageCommandError = isRescheduleError ? null : commandMessage
  const rescheduleError = isRescheduleError ? commandMessage : null

  function renderPanel(task: Task, subtaskCount: number) {
    if (panel?.taskId !== task.id) {
      return null
    }

    if (panel.kind === "edit") {
      return (
        <div className="rounded-xl border p-3">
          <TaskForm
            mode="edit"
            initial={{
              title: task.title,
              description: task.description,
              reminderNote: task.reminderNote,
              priority: task.priority,
              projectId: task.projectId,
              parentTaskId: task.parentTaskId,
              blockedByTaskId: task.blockedByTaskId,
              estimatedMinutes: task.estimatedMinutes,
              actualMinutes: task.actualMinutes,
              tagIds: task.tagIds,
            }}
            projects={projectOptions}
            parents={parentOptionsFor(task)}
            blockers={blockerOptionsFor(task)}
            tags={tagOptions}
            lockProject={task.parentTaskId !== undefined}
            lockParent={subtaskCount > 0}
            submitLabel="Lưu"
            pending={updateTask.isPending}
            error={
              updateTask.isError
                ? describeApiError(
                    updateTask.error,
                    FORM_ERRORS,
                    CONFLICT_MESSAGES
                  )
                : null
            }
            onSubmit={(values) =>
              updateTask.mutate(
                { id: task.id, input: values },
                { onSuccess: closePanel }
              )
            }
            onCancel={closePanel}
          />
          <ReminderManager
            target={{ kind: "task", id: task.id }}
            presets={taskPresets(task.dueLocalDate)}
          />
        </div>
      )
    }

    if (panel.kind === "reschedule") {
      return (
        <ReschedulePanel
          taskId={task.id}
          currentDueAt={task.dueAt}
          pending={command.isPending}
          error={rescheduleError}
          onSubmit={(value) =>
            command.mutate(
              { type: "reschedule", id: task.id, ...value },
              { onSuccess: closePanel }
            )
          }
          onClose={closePanel}
        />
      )
    }

    // Them subtask: cha co dinh, project theo cha (R2).
    const losesOwnState =
      !task.hasEligibleSubtasks && (task.status === "DONE" || task.progress > 0)
    return (
      <div className="flex flex-col gap-3 rounded-xl border p-3">
        <h3 className="text-sm font-medium">Thêm subtask cho "{task.title}"</h3>
        {losesOwnState && (
          <p className="text-xs text-muted-foreground">
            Task này đang có trạng thái và tiến độ riêng. Thêm subtask đầu tiên
            sẽ đặt lại chúng theo subtask (subtask mới là "Chưa làm").
          </p>
        )}
        <TaskForm
          mode="create"
          initial={{ parentTaskId: task.id, projectId: task.projectId }}
          projects={projectOptions}
          parents={[{ id: task.id, title: task.title }]}
          blockers={blockerOptionsFor(undefined, task.id)}
          tags={tagOptions}
          lockProject
          lockParent
          withReminders
          submitLabel="Thêm subtask"
          pending={createTask.isPending}
          error={
            createTask.isError
              ? describeApiError(
                  createTask.error,
                  FORM_ERRORS,
                  CONFLICT_MESSAGES
                )
              : null
          }
          onSubmit={(values, reminders) =>
            createTask.mutate(
              { ...values, parentTaskId: task.id },
              {
                onSuccess: (created) => {
                  closePanel()
                  setCreatedId(created.id)
                  addReminders(created, reminders)
                },
              }
            )
          }
          onCancel={closePanel}
        />
      </div>
    )
  }

  /** shown: cac subtask khop bo loc, nam trong phan mo rong cua task cha. */
  function renderTask(task: Task, isSubtask: boolean, shown: Task[] = []) {
    const subtasks = subtasksOf.get(task.id) ?? []
    const hiddenSubtasks = subtasks.length - shown.length
    // Dang loc thi hien ngay subtask khop; subtask dang mo form hay vua them cung phai thay ngay.
    const showSubtasks =
      (shown.length > 0 && isFiltering(filter)) ||
      shown.some(({ id }) => id === panel?.taskId || id === createdId)

    return (
      <TaskItem
        task={task}
        now={now}
        today={clock?.today}
        projectName={
          scopeValue === SCOPE_ALL
            ? task.projectId === undefined
              ? "Inbox"
              : projectNames.get(task.projectId)
            : undefined
        }
        tags={task.tagIds.flatMap((id) => {
          const tag = tagsById.get(id)
          return tag ? [tag] : []
        })}
        subtasks={subtasks}
        isSubtask={isSubtask}
        open={openIds.has(task.id)}
        showSubtasks={showSubtasks}
        onToggle={() => toggleOpen(task.id)}
        busy={busy}
        onProgress={(progress) =>
          command.mutateAsync({ type: "progress", id: task.id, progress })
        }
        onDone={() =>
          run({ type: "status", id: task.id, status: "DONE" }, task)
        }
        onReopen={() => run({ type: "reopen", id: task.id }, task)}
        onCancel={() => handleCancel(task)}
        onEdit={() => openPanel("edit", task.id)}
        onReschedule={() => openPanel("reschedule", task.id)}
        onAddSubtask={() => openPanel("subtask", task.id)}
        onDelete={() => void handleDelete(task)}
        panel={renderPanel(task, subtasks.length)}
      >
        {subtasks.length > 0 && (
          <>
            {shown.length > 0 && (
              <ul>
                {shown.map((subtask) => (
                  <li key={subtask.id}>{renderTask(subtask, true)}</li>
                ))}
              </ul>
            )}
            {hiddenSubtasks > 0 && (
              <p className="px-2 py-1 text-xs text-muted-foreground">
                Đang ẩn {hiddenSubtasks} subtask không khớp bộ lọc.
              </p>
            )}
          </>
        )}
      </TaskItem>
    )
  }

  return (
    <div className="flex flex-col gap-4">
      <PageHeader title="Task" />

      {reminderRetry.retry && (
        <ReminderRetryNotice
          retry={reminderRetry.retry}
          onChange={reminderRetry.setRetry}
        />
      )}

      <CreatePanel
        key={`${createFormKey}-${scopeValue}`}
        title="Thêm task"
        defaultOpen={createOnArrival && createFormKey === 0}
        autoFocus={createOnArrival}
      >
        <TaskForm
          mode="create"
          initial={{
            projectId: typeof scope === "number" ? scope : undefined,
          }}
          projects={projectOptions}
          parents={parentOptionsFor()}
          blockers={blockerOptionsFor()}
          tags={tagOptions}
          withReminders
          submitLabel="Thêm task"
          pending={createTask.isPending}
          error={
            createTask.isError && panel === null
              ? describeApiError(
                  createTask.error,
                  FORM_ERRORS,
                  CONFLICT_MESSAGES
                )
              : null
          }
          onSubmit={(values, reminders) =>
            createTask.mutate(values, {
              onSuccess: (created) => {
                setCreateFormKey((key) => key + 1)
                setCreatedId(created.id)
                addReminders(created, reminders)
              },
            })
          }
        />
      </CreatePanel>

      <TaskFilterBar
        filter={filter}
        tags={tagOptions}
        summary={ready ? filterSummary(cards, filter, today.data) : ""}
        onSearch={(search) => {
          setCreatedId(undefined)
          setSearch(search)
        }}
        onChoose={(patch) => {
          setCreatedId(undefined)
          choose(patch)
        }}
        scope={{
          value: scopeValue,
          options: [
            { value: SCOPE_ALL, label: "Tất cả" },
            { value: "inbox", label: "Inbox" },
            ...projectOptions.map((project) => ({
              value: String(project.id),
              label: project.closed
                ? `${project.name} (đã đóng)`
                : project.name,
            })),
          ],
          onChange: (value) => {
            setPanel(null)
            setProjectParam(value === SCOPE_ALL ? null : value)
          },
        }}
      />

      {pageCommandError && (
        <p role="alert" className="text-sm text-destructive">
          {pageCommandError}
        </p>
      )}
      {deleteTask.isError && (
        <p role="alert" className="text-sm text-destructive">
          {describeApiError(deleteTask.error, FORM_ERRORS, CONFLICT_MESSAGES)}
        </p>
      )}

      {!ready && !loadError && (
        <p className="text-sm text-muted-foreground">Đang tải...</p>
      )}
      {loadError && (
        <p role="alert" className="text-sm text-destructive">
          {describeApiError(loadError)}
        </p>
      )}

      {ready && shownCards.length === 0 && !isFiltering(filter) && (
        <p className="text-sm text-muted-foreground">
          Không có task nào để hiển thị.
        </p>
      )}

      {shownCards.length > 0 && (
        <Card className="p-2">
          <ul>
            {shownCards.map(({ task, subtasks }) => (
              <li key={task.id}>{renderTask(task, false, subtasks)}</li>
            ))}
          </ul>
        </Card>
      )}
    </div>
  )
}

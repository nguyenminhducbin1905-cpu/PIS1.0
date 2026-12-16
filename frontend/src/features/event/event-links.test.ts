import { describe, expect, it } from "vitest"

import {
  countEventsLinkedToProject,
  countEventsLinkedToTask,
  keptEventsSentence,
} from "./event-links"

const tasks = [
  { id: 1 },
  { id: 2, parentTaskId: 1 },
  { id: 3, parentTaskId: 1 },
  { id: 4 },
]

const events = [
  { taskId: 1, projectId: 10 },
  { taskId: 2, projectId: 10 },
  { taskId: 4 },
  { projectId: 10 },
  {},
]

describe("countEventsLinkedToTask", () => {
  it("tinh ca su kien cua subtask vi subtask bi xoa theo", () => {
    expect(countEventsLinkedToTask(events, tasks, 1)).toBe(2)
  })

  it("subtask hoac task thuong chi tinh su kien cua chinh no", () => {
    expect(countEventsLinkedToTask(events, tasks, 2)).toBe(1)
    expect(countEventsLinkedToTask(events, tasks, 3)).toBe(0)
    expect(countEventsLinkedToTask(events, tasks, 4)).toBe(1)
  })
})

describe("countEventsLinkedToProject", () => {
  it("dem su kien gan voi Project", () => {
    expect(countEventsLinkedToProject(events, 10)).toBe(3)
    expect(countEventsLinkedToProject(events, 99)).toBe(0)
  })
})

describe("keptEventsSentence", () => {
  it("chi noi khi co su kien", () => {
    expect(keptEventsSentence(0)).toBe("")
    expect(keptEventsSentence(2)).toBe(
      "2 sự kiện trên lịch sẽ được giữ lại, chỉ mất liên kết. "
    )
  })
})

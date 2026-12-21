import { useState, type ReactNode } from "react"

import { Button } from "@/components/ui/button"
import { useAccountClock } from "@/features/reminder/reminder-api"
import { describeApiError } from "@/lib/api/errors"
import { cn } from "@/lib/utils"
import {
  useDashboard,
  type Dashboard,
  type Outcomes,
  type ProjectOutcomes,
} from "./dashboard-api"
import {
  barScale,
  hasRate,
  netLabel,
  onTimeCount,
  OUTCOME_GROUPS,
  RANGE_PRESETS,
  rangeFor,
  rateLabel,
  shortDate,
  type RangePreset,
} from "./dashboard-view"

function Block({ title, children }: { title: string; children: ReactNode }) {
  return (
    <section className="flex flex-col gap-3">
      <h2 className="text-sm font-medium">{title}</h2>
      {children}
    </section>
  )
}

/** Khoi 1 (S6): cot xong va tao moi tung ngay, roi tong cua ky. */
function FlowBlock({ flow }: { flow: Dashboard["flow"] }) {
  const scale = barScale(flow.days)
  const first = flow.days[0]
  const last = flow.days[flow.days.length - 1]

  return (
    <Block title="Dòng chảy công việc">
      <div className="flex flex-col gap-1">
        <div className="flex h-28 items-end gap-px rounded-lg border p-2">
          {flow.days.map((day) => (
            <div
              key={day.date}
              title={`${shortDate(day.date)}: xong ${day.done}, tạo mới ${day.created}`}
              className="flex h-full min-w-0 flex-1 items-end justify-center gap-px"
            >
              <div
                className="w-1/2 max-w-3 rounded-t-sm bg-emerald-500"
                style={{ height: `${scale(day.done)}%` }}
              />
              <div
                className="w-1/2 max-w-3 rounded-t-sm bg-muted-foreground/40"
                style={{ height: `${scale(day.created)}%` }}
              />
            </div>
          ))}
        </div>
        <div className="flex justify-between text-xs text-muted-foreground">
          <span>{first && shortDate(first.date)}</span>
          <span className="flex gap-3">
            <span className="flex items-center gap-1">
              <span className="size-2 rounded-sm bg-emerald-500" /> xong
            </span>
            <span className="flex items-center gap-1">
              <span className="size-2 rounded-sm bg-muted-foreground/40" /> tạo
              mới
            </span>
          </span>
          <span>{last && shortDate(last.date)}</span>
        </div>
      </div>
      <dl className="grid grid-cols-2 gap-x-4 gap-y-1 text-sm sm:grid-cols-3">
        <Stat label="Tạo mới" value={flow.created} />
        <Stat label="Xong" value={flow.done} />
        <Stat label="Hủy" value={flow.cancelled} />
        <Stat label="Chênh lệch" value={netLabel(flow.net)} />
        <Stat
          label="Đang mở hiện tại"
          value={
            flow.openInClosedBlocks > 0
              ? `${flow.openNow} (${flow.openInClosedBlocks} trong Project/Goal đã đóng)`
              : flow.openNow
          }
        />
      </dl>
    </Block>
  )
}

function Stat({ label, value }: { label: string; value: ReactNode }) {
  return (
    <div className="flex flex-col">
      <dt className="text-xs text-muted-foreground">{label}</dt>
      <dd className="tabular-nums">{value}</dd>
    </div>
  )
}

/** Hai ty le cua khoi 2 (S7, S10): luon co tu tren mau, phan tram chi khi du du lieu. */
function Rates({ outcomes }: { outcomes: Outcomes }) {
  const enough = hasRate(outcomes.onTimeRate)
  return (
    <div className="flex flex-col gap-1 text-sm">
      <p>
        Đúng hạn:{" "}
        <span className="font-medium tabular-nums">
          {rateLabel(
            onTimeCount(outcomes),
            outcomes.denominator,
            outcomes.onTimeRate
          )}
        </span>
      </p>
      <p>
        Đúng hạn không dời:{" "}
        <span className="font-medium tabular-nums">
          {rateLabel(
            outcomes.onTimeNotPostponed,
            outcomes.denominator,
            outcomes.strictOnTimeRate
          )}
        </span>
      </p>
      {!enough && (
        <p className="text-xs text-muted-foreground">
          Chưa đủ dữ liệu để tính phần trăm (cần ít nhất {outcomes.minSample}{" "}
          hạn đã có kết quả).
        </p>
      )}
    </div>
  )
}

/** Khoi 2 (S7) va bang theo Project (S8). */
function OutcomesBlock({
  outcomes,
  projects,
}: {
  outcomes: Outcomes
  projects: ProjectOutcomes[]
}) {
  return (
    <Block title="Kết quả của các hạn trong kỳ">
      <Rates outcomes={outcomes} />
      <ul className="flex flex-col divide-y rounded-lg border text-sm">
        {OUTCOME_GROUPS.map((group) => (
          <li
            key={group.key}
            className={cn(
              "flex justify-between px-3 py-1.5",
              !group.inDenominator && "text-muted-foreground"
            )}
          >
            <span>
              {group.label}
              {!group.inDenominator && " (ngoài mẫu số)"}
            </span>
            <span className="tabular-nums">{outcomes[group.key]}</span>
          </li>
        ))}
      </ul>
      {projects.length > 0 && (
        <div className="overflow-x-auto rounded-lg border">
          <table className="w-full text-sm">
            <thead className="text-xs text-muted-foreground">
              <tr className="border-b">
                <th className="px-3 py-1.5 text-left font-normal">Project</th>
                <th className="px-3 py-1.5 text-right font-normal">Đúng hạn</th>
                <th className="px-3 py-1.5 text-right font-normal">
                  Không dời
                </th>
                <th className="px-3 py-1.5 text-right font-normal">Trễ</th>
                <th className="px-3 py-1.5 text-right font-normal">Quá hạn</th>
                <th className="px-3 py-1.5 text-right font-normal">
                  Hủy sau hạn
                </th>
              </tr>
            </thead>
            <tbody className="divide-y">
              {projects.map((row) => (
                <tr key={row.projectId ?? "inbox"}>
                  <td className="px-3 py-1.5">
                    {row.projectName ?? "Inbox"}
                    {row.projectClosed && (
                      <span className="text-muted-foreground"> (đã đóng)</span>
                    )}
                  </td>
                  <td className="px-3 py-1.5 text-right tabular-nums">
                    {rateLabel(
                      onTimeCount(row.outcomes),
                      row.outcomes.denominator,
                      row.outcomes.onTimeRate
                    )}
                  </td>
                  <td className="px-3 py-1.5 text-right tabular-nums">
                    {rateLabel(
                      row.outcomes.onTimeNotPostponed,
                      row.outcomes.denominator,
                      row.outcomes.strictOnTimeRate
                    )}
                  </td>
                  <td className="px-3 py-1.5 text-right tabular-nums">
                    {row.outcomes.late}
                  </td>
                  <td className="px-3 py-1.5 text-right tabular-nums">
                    {row.outcomes.overdueOpen}
                  </td>
                  <td className="px-3 py-1.5 text-right tabular-nums">
                    {row.outcomes.cancelledAfterDue}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </Block>
  )
}

/** Khoi 3 (S9). */
function PostponementsBlock({
  postponements,
}: {
  postponements: Dashboard["postponements"]
}) {
  return (
    <Block title="Dời hạn">
      <p className="text-sm">
        {postponements.count} lần dời, {postponements.tasks} task bị dời.
        <span className="text-muted-foreground">
          {" "}
          Chỉ tính khi hạn sang ngày muộn hơn.
        </span>
      </p>
      {postponements.top.length > 0 && (
        <ul className="flex flex-col divide-y rounded-lg border text-sm">
          {postponements.top.map((item) => (
            <li
              key={item.taskId}
              className="flex justify-between gap-3 px-3 py-1.5"
            >
              <span className="min-w-0">
                {item.title}
                {item.parentTitle && (
                  <span className="text-muted-foreground">
                    {" "}
                    · {item.parentTitle}
                  </span>
                )}
              </span>
              <span className="shrink-0 tabular-nums">{item.count} lần</span>
            </li>
          ))}
        </ul>
      )}
    </Block>
  )
}

/**
 * Trang Thong ke (SRS S1 den S10). Moi so do do may chu tinh (GET /api/dashboard); "hom nay" lay tu may chu, khong tu
 * dong ho trinh duyet. Trang chi doc.
 */
export function DashboardPage() {
  const clock = useAccountClock()
  const [days, setDays] = useState<RangePreset>(7)
  const range = clock.data ? rangeFor(clock.data.today, days) : undefined
  const { data, isPending, isError, error, isFetching } = useDashboard(range)

  return (
    <div className="flex flex-col gap-6">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h1 className="text-2xl font-semibold tracking-tight">Thống kê</h1>
        <div className="flex gap-1">
          {RANGE_PRESETS.map((preset) => (
            <Button
              key={preset}
              size="sm"
              variant={preset === days ? "secondary" : "ghost"}
              aria-pressed={preset === days}
              onClick={() => setDays(preset)}
            >
              {preset} ngày
            </Button>
          ))}
        </div>
      </div>

      {(clock.isError || isError) && (
        <p role="alert" className="text-sm text-destructive">
          {describeApiError(clock.isError ? clock.error : error)}
        </p>
      )}
      {isPending && !isError && (
        <p className="text-sm text-muted-foreground">Đang tải...</p>
      )}

      {data && (
        <div className={cn("flex flex-col gap-6", isFetching && "opacity-60")}>
          <p className="text-sm text-muted-foreground">
            Từ {shortDate(data.from)} đến {shortDate(data.to)}. Số liệu tính từ
            trạng thái hiện tại: mở lại task hay đổi hạn có thể làm số của kỳ cũ
            thay đổi.
          </p>
          <FlowBlock flow={data.flow} />
          <OutcomesBlock outcomes={data.outcomes} projects={data.projects} />
          <PostponementsBlock postponements={data.postponements} />
        </div>
      )}
    </div>
  )
}

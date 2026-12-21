import { useState, type ReactNode } from "react"

import { Card } from "@/components/ui/card"
import { Segmented } from "@/components/ui/segmented"
import { StatTile } from "@/components/ui/stat-tile"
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
  netParts,
  onTimeCount,
  OUTCOME_GROUPS,
  RANGE_PRESETS,
  rangeFor,
  rateLabel,
  shortDate,
  type RangePreset,
} from "./dashboard-view"

/** Mot the Bento co tieu de nho. */
function Block({
  title,
  className,
  children,
}: {
  title: string
  className?: string
  children: ReactNode
}) {
  return (
    <Card className={cn("flex flex-col gap-3", className)}>
      <h2 className="text-sm font-semibold">{title}</h2>
      {children}
    </Card>
  )
}

/** Khoi 1 (S6), phan so: tong cua ky thanh cac o so lon. */
function FlowTotals({ flow }: { flow: Dashboard["flow"] }) {
  const net = netParts(flow.net)
  return (
    <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-5">
      <StatTile label="Tạo mới" value={flow.created} />
      <StatTile label="Xong" value={flow.done} />
      <StatTile label="Hủy" value={flow.cancelled} />
      <StatTile label="Chênh lệch" value={net.value} note={net.note} />
      <StatTile
        label="Đang mở hiện tại"
        className="col-span-2 sm:col-span-1"
        value={flow.openNow}
        note={
          flow.openInClosedBlocks > 0
            ? `${flow.openInClosedBlocks} trong Project/Goal đã đóng`
            : undefined
        }
      />
    </div>
  )
}

/** Khoi 1 (S6), phan bieu do: cot xong va tao moi tung ngay. */
function FlowChart({
  flow,
  className,
}: {
  flow: Dashboard["flow"]
  className?: string
}) {
  const scale = barScale(flow.days)
  const first = flow.days[0]
  const last = flow.days[flow.days.length - 1]

  return (
    <Block title="Dòng chảy công việc" className={className}>
      <div className="flex flex-col gap-1">
        <div className="flex h-40 items-end gap-px">
          {flow.days.map((day) => (
            <div
              key={day.date}
              title={`${shortDate(day.date)}: xong ${day.done}, tạo mới ${day.created}`}
              className="flex h-full min-w-0 flex-1 items-end justify-center gap-px"
            >
              <div
                className="w-1/2 max-w-3 rounded-t-sm bg-brand-700"
                style={{ height: `${scale(day.done)}%` }}
              />
              <div
                className="w-1/2 max-w-3 rounded-t-sm bg-muted-foreground"
                style={{ height: `${scale(day.created)}%` }}
              />
            </div>
          ))}
        </div>
        <div className="flex justify-between border-t pt-1 text-xs text-muted-foreground">
          <span>{first && shortDate(first.date)}</span>
          <span className="flex gap-3">
            <span className="flex items-center gap-1">
              <span className="size-2 rounded-sm bg-brand-700" /> xong
            </span>
            <span className="flex items-center gap-1">
              <span className="size-2 rounded-sm bg-muted-foreground" /> tạo mới
            </span>
          </span>
          <span>{last && shortDate(last.date)}</span>
        </div>
      </div>
    </Block>
  )
}

/** The den noi bat (S7, S10): ty le dung han cua ky. So lon la phan tram khi may chu tra, khong thi tu tren mau. */
function OnTimeCard({ outcomes }: { outcomes: Outcomes }) {
  const enough = hasRate(outcomes.onTimeRate)
  const onTime = onTimeCount(outcomes)
  return (
    <Card tone="strong" className="flex flex-col gap-3">
      <span className="text-xs text-neutral-400">Đúng hạn</span>
      <span className="text-5xl font-semibold tracking-tight tabular-nums">
        {enough
          ? `${outcomes.onTimeRate}%`
          : `${onTime}/${outcomes.denominator}`}
      </span>
      <div className="flex flex-col gap-1 text-sm text-neutral-300">
        {enough && (
          <span className="tabular-nums">
            {onTime}/{outcomes.denominator} hạn đã có kết quả
          </span>
        )}
        <span className="tabular-nums">
          Không dời hạn:{" "}
          {rateLabel(
            outcomes.onTimeNotPostponed,
            outcomes.denominator,
            outcomes.strictOnTimeRate
          )}
        </span>
        {!enough && (
          <span className="text-xs text-neutral-400">
            Chưa đủ dữ liệu để tính phần trăm (cần ít nhất {outcomes.minSample}{" "}
            hạn đã có kết quả).
          </span>
        )}
      </div>
    </Card>
  )
}

/** Khoi 2 (S7): so han theo tung nhom ket qua. */
function OutcomesBlock({ outcomes }: { outcomes: Outcomes }) {
  return (
    <Block title="Kết quả của các hạn trong kỳ">
      <ul className="flex flex-col divide-y text-sm">
        {OUTCOME_GROUPS.map((group) => (
          <li
            key={group.key}
            className={cn(
              "flex justify-between py-1.5",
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
    </Block>
  )
}

/** Bang theo Project (S8). */
function ProjectsBlock({ projects }: { projects: ProjectOutcomes[] }) {
  return (
    <Block title="Theo Project" className="lg:col-span-3">
      <div className="-mx-4 overflow-x-auto">
        <table className="w-full text-sm">
          <thead className="text-xs text-muted-foreground">
            <tr className="border-b">
              <th className="px-4 py-1.5 text-left font-normal">Project</th>
              <th className="px-3 py-1.5 text-right font-normal">Đúng hạn</th>
              <th className="px-3 py-1.5 text-right font-normal">Không dời</th>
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
                <td className="px-4 py-1.5">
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
    <Block title="Dời hạn" className="lg:col-span-2">
      <p className="text-sm">
        {postponements.count} lần dời, {postponements.tasks} task bị dời.
        <span className="text-muted-foreground">
          {" "}
          Chỉ tính khi hạn sang ngày muộn hơn.
        </span>
      </p>
      {postponements.top.length > 0 && (
        <ul className="flex flex-col divide-y text-sm">
          {postponements.top.map((item) => (
            <li key={item.taskId} className="flex justify-between gap-3 py-1.5">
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

const RANGE_OPTIONS = RANGE_PRESETS.map((preset) => ({
  value: preset,
  label: `${preset} ngày`,
}))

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
    <div className="flex flex-col gap-4">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div className="flex flex-col gap-1">
          <h1 className="text-2xl font-semibold tracking-tight">Thống kê</h1>
          {data && (
            <span className="text-xs text-muted-foreground">
              Từ {shortDate(data.from)} đến {shortDate(data.to)}
            </span>
          )}
        </div>
        <Segmented
          label="Khoảng thời gian"
          options={RANGE_OPTIONS}
          value={days}
          onChange={setDays}
        />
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
        <div className={cn("flex flex-col gap-4", isFetching && "opacity-60")}>
          <FlowTotals flow={data.flow} />
          <div className="grid items-start gap-4 lg:grid-cols-3">
            <FlowChart flow={data.flow} className="lg:col-span-2" />
            <OnTimeCard outcomes={data.outcomes} />
            <PostponementsBlock postponements={data.postponements} />
            <OutcomesBlock outcomes={data.outcomes} />
            {data.projects.length > 0 && (
              <ProjectsBlock projects={data.projects} />
            )}
          </div>
          <p className="text-xs text-muted-foreground">
            Số liệu tính từ trạng thái hiện tại: mở lại task hay đổi hạn có thể
            làm số của kỳ cũ thay đổi.
          </p>
        </div>
      )}
    </div>
  )
}

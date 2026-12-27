import { useEffect, useState, type FormEvent } from "react"

import { Button } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { PageHeader } from "@/components/ui/page-header"
import { describeApiError } from "@/lib/api/errors"
import {
  useDataSummary,
  useDownloadExport,
  useWipeData,
  type DataSummary,
} from "./data-api"
import {
  remainingTables,
  tableLabel,
  totalRows,
  WIPE_ERRORS_BY_CODE,
  WIPE_ERRORS_BY_STATUS,
} from "./data-view"

/** Lan Xoa toan bo vua xong: so dong da xoa va lan kiem lai (SRS D10). */
type WipeOutcome = {
  deleted: number
  recheckAfterSeconds: number
  rechecked: boolean
}

const DOWNLOAD_ERRORS = { 500: "Máy chủ không xuất được dữ liệu." }

function DownloadButton({ label }: { label: string }) {
  const download = useDownloadExport()

  return (
    <div className="flex flex-col gap-1">
      <Button
        type="button"
        variant="outline"
        className="self-start"
        disabled={download.isPending}
        onClick={() => download.mutate()}
      >
        {download.isPending ? "Đang tải..." : label}
      </Button>
      {download.isError && (
        <p role="alert" className="text-sm text-destructive">
          {describeApiError(download.error, DOWNLOAD_ERRORS)}
        </p>
      )}
    </div>
  )
}

/**
 * Hop xac nhan Xoa toan bo (SRS D11): ghi ten moi truong va so dong sap mat, nhac backup, go ten moi truong va mat
 * khau. Giao dien KHONG tu so ten: may chu so (D8). Chi bo khoang trang hai dau ten (ban phim dien thoai hay tu them).
 */
function WipePanel({
  summary,
  onDone,
  onCancel,
}: {
  summary: DataSummary
  onDone: (outcome: WipeOutcome) => void
  onCancel: () => void
}) {
  const wipe = useWipeData()
  const [instanceName, setInstanceName] = useState("")
  const [password, setPassword] = useState("")

  function handleSubmit(event: FormEvent) {
    event.preventDefault()
    wipe.mutate(
      { instanceName: instanceName.trim(), password },
      {
        onSuccess: (result) =>
          onDone({
            deleted: totalRows(result.deleted),
            recheckAfterSeconds: result.recheckAfterSeconds,
            rechecked: false,
          }),
        // Moi lan thu xong (dung hay sai) deu xoa o mat khau.
        onSettled: () => setPassword(""),
      }
    )
  }

  return (
    <form
      onSubmit={handleSubmit}
      className="flex flex-col gap-3 rounded-xl border border-destructive/40 p-3"
    >
      <p className="text-sm">
        Môi trường:{" "}
        <span className="font-mono font-medium">{summary.instanceName}</span>.
        Sắp xóa <span className="font-medium">{totalRows(summary.tables)}</span>{" "}
        dòng; tài khoản được giữ.
      </p>
      <p className="text-sm text-muted-foreground">
        Trên máy chủ: chạy backup ngay trước khi xóa (README, quy trình Xóa toàn
        bộ trên máy chủ). Bản xuất JSON không nạp ngược được; muốn quay lại phải
        khôi phục từ bản backup pg_dump.
      </p>
      <DownloadButton label="Tải bản xuất trước" />
      <div className="flex flex-col gap-1.5">
        <Label htmlFor="wipe-instance">Gõ tên môi trường để xác nhận</Label>
        <Input
          id="wipe-instance"
          value={instanceName}
          onChange={(event) => setInstanceName(event.target.value)}
          autoComplete="off"
          autoCapitalize="none"
          autoCorrect="off"
          spellCheck={false}
        />
      </div>
      <div className="flex flex-col gap-1.5">
        <Label htmlFor="wipe-password">Mật khẩu tài khoản</Label>
        <Input
          id="wipe-password"
          type="password"
          value={password}
          onChange={(event) => setPassword(event.target.value)}
          autoComplete="current-password"
        />
      </div>
      {wipe.isError && (
        <p role="alert" className="text-sm text-destructive">
          {describeApiError(
            wipe.error,
            WIPE_ERRORS_BY_STATUS,
            WIPE_ERRORS_BY_CODE
          )}
        </p>
      )}
      <div className="flex gap-2">
        <Button
          type="submit"
          variant="destructive"
          disabled={
            wipe.isPending || instanceName.trim() === "" || password === ""
          }
        >
          {wipe.isPending ? "Đang xóa..." : "Xóa toàn bộ"}
        </Button>
        <Button
          type="button"
          variant="ghost"
          onClick={onCancel}
          disabled={wipe.isPending}
        >
          Đóng
        </Button>
      </div>
    </form>
  )
}

/** Ket qua sau khi xoa: so dong da xoa, roi so dong con lai sau lan kiem lai (SRS D10). */
function WipeOutcomeNotice({
  outcome,
  summary,
}: {
  outcome: WipeOutcome
  summary: DataSummary
}) {
  const remaining = remainingTables(summary.tables)

  return (
    <div
      role="status"
      className="flex flex-col gap-1 rounded-lg bg-muted p-3 text-sm"
    >
      <p>Đã xóa {outcome.deleted} dòng.</p>
      {!outcome.rechecked && (
        <p className="text-muted-foreground">
          Sẽ kiểm lại số dòng sau {outcome.recheckAfterSeconds} giây...
        </p>
      )}
      {outcome.rechecked && remaining.length === 0 && (
        <p>Đã kiểm lại: không còn dòng nào.</p>
      )}
      {outcome.rechecked && remaining.length > 0 && (
        <p className="text-destructive">
          Đã kiểm lại: còn{" "}
          {remaining
            .map((table) => `${tableLabel(table.name)} (${table.count})`)
            .join(", ")}
          . Có thể do một tin nhắc đang gửi đúng lúc xóa; bấm Xóa toàn bộ lần
          nữa để xóa nốt.
        </p>
      )}
    </div>
  )
}

/** Trang Du lieu (SRS D11): so dong, tai ban xuat, Xoa toan bo. */
export function DataPage() {
  const { data: summary, isPending, isError, error, refetch } = useDataSummary()
  const [confirming, setConfirming] = useState(false)
  const [outcome, setOutcome] = useState<WipeOutcome | null>(null)

  // Kiem lai mot lan sau thoi gian may chu tra ve (SRS D10). So dong ngay sau khi xoa da tu lam moi (useWipeData).
  const waiting = outcome !== null && !outcome.rechecked
  const recheckAfterSeconds = outcome?.recheckAfterSeconds
  useEffect(() => {
    if (!waiting || recheckAfterSeconds === undefined) {
      return
    }
    const timer = setTimeout(() => {
      void refetch().then(() =>
        setOutcome((current) =>
          current === null ? null : { ...current, rechecked: true }
        )
      )
    }, recheckAfterSeconds * 1_000)
    return () => clearTimeout(timer)
  }, [waiting, recheckAfterSeconds, refetch])

  return (
    <div className="flex flex-col gap-4">
      <PageHeader title="Dữ liệu" />

      {isPending && (
        <p className="text-sm text-muted-foreground">Đang tải...</p>
      )}
      {isError && (
        <p role="alert" className="text-sm text-destructive">
          {describeApiError(error)}
        </p>
      )}

      {summary && (
        <Card className="flex flex-col gap-2">
          <h2 className="text-sm font-semibold">Số dòng</h2>
          <ul className="flex flex-col divide-y text-sm">
            {summary.tables.map((table) => (
              <li key={table.name} className="flex justify-between py-1.5">
                <span>
                  {tableLabel(table.name)}
                  {table.group === "ACCOUNT" && (
                    <span className="text-muted-foreground">
                      {" "}
                      (giữ khi xóa)
                    </span>
                  )}
                </span>
                <span className="tabular-nums">{table.count}</span>
              </li>
            ))}
          </ul>
        </Card>
      )}

      <Card className="flex flex-col gap-2">
        <h2 className="text-sm font-semibold">Xuất dữ liệu</h2>
        <p className="text-sm text-muted-foreground">
          Một file JSON chứa toàn bộ dữ liệu, nguyên dạng bảng CSDL. File chưa
          mã hóa: cất nơi an toàn. Bản 1.0 chưa nạp ngược file này vào PIS được.
        </p>
        <DownloadButton label="Tải bản xuất" />
      </Card>

      {summary && (
        <Card className="flex flex-col gap-2 ring-destructive/30">
          <h2 className="text-sm font-semibold text-destructive">
            Xóa toàn bộ
          </h2>
          {!summary.wipeEnabled && (
            <p className="text-sm text-muted-foreground">
              Xóa toàn bộ đang tắt trên máy chủ này. Cách bật tạm: README, quy
              trình Xóa toàn bộ trên máy chủ.
            </p>
          )}
          {summary.wipeEnabled && (
            <>
              <p className="text-sm text-muted-foreground">
                Xóa mọi Goal, Project, Task, Tag, sự kiện, nhắc việc, lịch sử và
                Memory; giữ tài khoản. Không hoàn tác được trong PIS.
              </p>
              {outcome && (
                <WipeOutcomeNotice outcome={outcome} summary={summary} />
              )}
              {confirming ? (
                <WipePanel
                  summary={summary}
                  onDone={(result) => {
                    setConfirming(false)
                    setOutcome(result)
                  }}
                  onCancel={() => setConfirming(false)}
                />
              ) : (
                <Button
                  type="button"
                  variant="destructive"
                  className="self-start"
                  onClick={() => {
                    setOutcome(null)
                    setConfirming(true)
                  }}
                >
                  Xóa toàn bộ...
                </Button>
              )}
            </>
          )}
        </Card>
      )}
    </div>
  )
}

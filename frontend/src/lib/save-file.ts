/** Luu mot Blob thanh file tai ve tren trinh duyet (tao link tam, bam, roi go). */
export function saveFile(blob: Blob, fileName: string) {
  const url = URL.createObjectURL(blob)
  const link = document.createElement("a")
  link.href = url
  link.download = fileName
  document.body.appendChild(link)
  link.click()
  link.remove()
  // Thu hoi sau khi trinh duyet da bat dau tai.
  setTimeout(() => URL.revokeObjectURL(url), 1_000)
}

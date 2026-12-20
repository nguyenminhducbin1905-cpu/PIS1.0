import { describe, expect, it } from "vitest"

import { fileNameFromDisposition } from "./content-disposition"

describe("fileNameFromDisposition", () => {
  it("doc ten file trong ngoac kep", () => {
    expect(
      fileNameFromDisposition(
        'attachment; filename="pis-export-20261221-0010.json"'
      )
    ).toBe("pis-export-20261221-0010.json")
  })

  it("doc ten file khong co ngoac kep", () => {
    expect(fileNameFromDisposition("attachment; filename=pis.json")).toBe(
      "pis.json"
    )
  })

  it("khong co header hoac khong co ten thi null", () => {
    expect(fileNameFromDisposition(null)).toBeNull()
    expect(fileNameFromDisposition("attachment")).toBeNull()
  })

  it("bo phan thu muc trong ten", () => {
    expect(fileNameFromDisposition('attachment; filename="../../x.json"')).toBe(
      "x.json"
    )
  })
})

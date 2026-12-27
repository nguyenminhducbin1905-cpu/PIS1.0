import { stripMarks } from "./strip-marks"

/** Moi chu dang go deu co trong noi dung, khong phan biet hoa thuong, dau, thu tu (BR-18). O tim trong thi khop het. */
export function matchesSearch(content: string, search: string): boolean {
  const plain = stripMarks(content)
  return stripMarks(search)
    .split(/\s+/)
    .every((word) => plain.includes(word))
}

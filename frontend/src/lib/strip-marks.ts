/** Chu thuong, khong dau: "Đến Hạn" thanh "den han". Cung cach voi VietnameseText.stripMarks cua may chu. */
export function stripMarks(text: string): string {
  return text
    .toLowerCase()
    .replaceAll("đ", "d")
    .normalize("NFD")
    .replace(/\p{M}/gu, "")
}

import { renderToStaticMarkup } from "react-dom/server"
import { describe, expect, it } from "vitest"

import { Markdown } from "./markdown"

/** Bo class de chi con cau truc. */
function html(text: string): string {
  return renderToStaticMarkup(<Markdown text={text} />)
    .replace(/ class="[^"]*"/g, "")
    .replace(/^<div>|<\/div>$/g, "")
}

describe("Markdown", () => {
  it("shows the kinds of text Claude wrote in the ten measured tasks", () => {
    expect(html("# Kế hoạch\n\n### Tuần 1\n\nKịp **hạn nộp**.")).toBe(
      "<h3>Kế hoạch</h3><h4>Tuần 1</h4><p>Kịp <strong>hạn nộp</strong>.</p>"
    )
    expect(html("- **Rủi ro:** góp ý\n- Tuần này sát")).toBe(
      "<ul><li><strong>Rủi ro:</strong> góp ý</li><li>Tuần này sát</li></ul>"
    )
    expect(html("3. Ba\n4. Bốn\n   - con")).toBe(
      '<ol start="3"><li>Ba</li><li>Bốn<ul><li>con</li></ul></li></ol>'
    )
  })

  it("shows a table with its alignment", () => {
    const table = "| Ngày | Giờ |\n|---|--:|\n| T5 17/12 | **1,5** |"
    expect(html(table)).toBe(
      "<div><table><thead><tr><th>Ngày</th><th>Giờ</th></tr></thead>" +
        "<tbody><tr><td>T5 17/12</td><td><strong>1,5</strong></td></tr></tbody></table></div>"
    )
    const cells = renderToStaticMarkup(<Markdown text={table} />)
    expect(cells.match(/text-right/g)).toHaveLength(2)
  })

  it("never runs or loads anything written in the text", () => {
    const shown = html(
      '<script>alert(1)</script>\n\n<img src="https://la.vn/a.png" onerror="x"> ' +
        "![anh](https://la.vn/b.png) [bấm](javascript:alert(1)) https://la.vn"
    )
    expect(shown).not.toMatch(/<(script|img|a)\b/)
    expect(shown).toContain("&lt;script&gt;alert(1)&lt;/script&gt;")
    expect(shown).toContain("![anh](https://la.vn/b.png)")
    expect(shown).toContain("https://la.vn")
  })

  it("keeps signs that are not formatting", () => {
    expect(html('A & B < C, 5 * 3, "x", \\*sao\\*, ~2 giờ')).toBe(
      "<p>A &amp; B &lt; C, 5 * 3, &quot;x&quot;, *sao*, ~2 giờ</p>"
    )
  })
})

import { marked, type MarkedToken, type Token } from "marked"

import { cn } from "@/lib/utils"

const ALIGN = {
  left: "text-left",
  center: "text-center",
  right: "text-right",
} as const

/**
 * Hien chu Markdown do AI viet. marked chi dung de doc cau truc, phan hien la React: HTML, link va anh nam trong chu thi
 * hien nguyen van, khong chay va khong tu tai gi tu ben ngoai.
 */
function Markdown({ text }: { text: string }) {
  return (
    <div className="flex flex-col gap-3 text-sm break-words">
      <Nodes tokens={marked.lexer(text)} />
    </div>
  )
}

function Nodes({ tokens = [] }: { tokens?: Token[] }) {
  return tokens.map((token, index) => (
    <Node key={index} token={token as MarkedToken} />
  ))
}

function Node({ token }: { token: MarkedToken }) {
  switch (token.type) {
    case "heading": {
      const Heading = token.depth < 3 ? "h3" : "h4"
      return (
        <Heading
          className={
            token.depth < 3 ? "text-base font-semibold" : "font-semibold"
          }
        >
          <Nodes tokens={token.tokens} />
        </Heading>
      )
    }
    case "paragraph":
      return (
        <p>
          <Nodes tokens={token.tokens} />
        </p>
      )
    case "list": {
      const List = token.ordered ? "ol" : "ul"
      return (
        <List
          start={token.ordered ? Number(token.start) : undefined}
          className={cn(
            "flex flex-col gap-1 pl-5",
            token.ordered ? "list-decimal" : "list-disc"
          )}
        >
          {token.items.map((item, index) => (
            <li key={index}>
              <Nodes tokens={item.tokens} />
            </li>
          ))}
        </List>
      )
    }
    case "table":
      return (
        <div className="overflow-x-auto">
          <table className="w-full">
            <thead className="text-xs text-muted-foreground">
              <tr className="border-b">
                {token.header.map((cell, index) => (
                  <th
                    key={index}
                    className={cn(
                      "px-2 py-1.5 font-normal first:pl-0",
                      ALIGN[cell.align ?? "left"]
                    )}
                  >
                    <Nodes tokens={cell.tokens} />
                  </th>
                ))}
              </tr>
            </thead>
            <tbody className="divide-y">
              {token.rows.map((row, index) => (
                <tr key={index}>
                  {row.map((cell, column) => (
                    <td
                      key={column}
                      className={cn(
                        "px-2 py-1.5 align-top first:pl-0",
                        ALIGN[cell.align ?? "left"]
                      )}
                    >
                      <Nodes tokens={cell.tokens} />
                    </td>
                  ))}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )
    case "blockquote":
      return (
        <blockquote className="flex flex-col gap-2 border-l-2 pl-3 text-muted-foreground">
          <Nodes tokens={token.tokens} />
        </blockquote>
      )
    case "code":
      return (
        <pre className="overflow-x-auto rounded-lg bg-muted p-3 text-xs">
          {token.text}
        </pre>
      )
    case "hr":
      return <hr />
    case "strong":
      return (
        <strong className="font-semibold">
          <Nodes tokens={token.tokens} />
        </strong>
      )
    case "em":
      return (
        <em>
          <Nodes tokens={token.tokens} />
        </em>
      )
    case "del":
      return (
        <del>
          <Nodes tokens={token.tokens} />
        </del>
      )
    case "codespan":
      return <code className="rounded bg-muted px-1">{token.text}</code>
    case "br":
      return <br />
    case "space":
      return null
    case "text":
      return "tokens" in token && token.tokens ? (
        <Nodes tokens={token.tokens} />
      ) : (
        token.text
      )
    case "escape":
      return token.text
    default:
      return token.raw
  }
}

export { Markdown }

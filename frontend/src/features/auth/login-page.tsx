import { useState, type FormEvent } from "react"
import { Navigate } from "react-router"
import { useMutation, useQueryClient } from "@tanstack/react-query"

import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { describeApiError } from "@/lib/api/errors"
import { setToken, useIsAuthenticated } from "@/lib/auth/token-store"
import { login } from "./auth-api"

export function LoginPage() {
  const authenticated = useIsAuthenticated()
  const queryClient = useQueryClient()
  const [username, setUsername] = useState("")
  const [password, setPassword] = useState("")

  const loginMutation = useMutation({
    mutationFn: login,
    onSuccess: (response) => {
      // Phien moi: bo du lieu cache cua phien truoc roi moi luu token.
      queryClient.clear()
      setToken(response.accessToken)
    },
  })

  if (authenticated) {
    return <Navigate to="/goals" replace />
  }

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    loginMutation.mutate({ username, password })
  }

  return (
    <main className="flex min-h-svh items-center justify-center p-6">
      <form
        onSubmit={handleSubmit}
        className="flex w-full max-w-sm flex-col gap-4"
      >
        <h1 className="text-lg font-medium">Đăng nhập PIS</h1>

        <div className="flex flex-col gap-2">
          <Label htmlFor="username">Tên đăng nhập</Label>
          <Input
            id="username"
            autoComplete="username"
            autoFocus
            required
            value={username}
            onChange={(event) => setUsername(event.target.value)}
          />
        </div>

        <div className="flex flex-col gap-2">
          <Label htmlFor="password">Mật khẩu</Label>
          <Input
            id="password"
            type="password"
            autoComplete="current-password"
            required
            value={password}
            onChange={(event) => setPassword(event.target.value)}
          />
        </div>

        {loginMutation.isError && (
          <p role="alert" className="text-sm text-destructive">
            {describeApiError(loginMutation.error, {
              401: "Sai tên đăng nhập hoặc mật khẩu.",
            })}
          </p>
        )}

        <Button type="submit" disabled={loginMutation.isPending}>
          {loginMutation.isPending ? "Đang đăng nhập..." : "Đăng nhập"}
        </Button>
      </form>
    </main>
  )
}

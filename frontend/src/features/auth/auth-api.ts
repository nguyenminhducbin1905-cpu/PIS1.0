import { api } from "@/lib/api/client"
import type { components } from "@/lib/api/schema"

type Schemas = components["schemas"]

export type LoginRequest = Schemas["LoginRequest"]
export type LoginResponse = Schemas["LoginResponse"]

export function login(request: LoginRequest) {
  return api.post<LoginResponse>("/api/auth/login", request)
}

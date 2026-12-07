import { QueryClient } from "@tanstack/react-query"

import { ApiError } from "@/lib/api/errors"

export const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      // Loi 4xx (chua dang nhap, khong ton tai...) thu lai cung vo ich;
      // chi thu lai loi mang va loi 5xx.
      retry: (failureCount, error) =>
        !(error instanceof ApiError && error.status < 500) && failureCount < 2,
    },
  },
})

// 계정 API (api-spec 4장). 받은 토큰은 화면이 AuthContext의 signIn으로 보관한다.

import { request } from "@/lib/api/request";

/** AUTH-1 가입. { accessToken, tokenType, expiresIn, user } */
export function signup(email, password, name) {
  return request("/api/auth/signup", {
    method: "POST",
    body: { email: email, password: password, name: name },
  });
}

/** AUTH-4 로그인. { accessToken, tokenType, expiresIn, user } */
export function login(email, password) {
  return request("/api/auth/login", {
    method: "POST",
    body: { email: email, password: password },
  });
}

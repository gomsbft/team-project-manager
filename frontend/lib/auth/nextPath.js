/** 로그인 뒤 돌아갈 주소. 다른 사이트로 보내지 않도록 이 서비스 안의 경로만 받는다 */
export function safeNextPath(next) {
  if (next && next.startsWith("/") && !next.startsWith("//")) {
    return next;
  }
  return "/";
}

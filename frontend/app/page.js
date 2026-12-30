import { redirect } from "next/navigation";

// 홈(⑦)을 만들기 전까지 개발용 가상 데이터의 프로젝트 100으로 보낸다
export default function Home() {
  redirect("/projects/100");
}

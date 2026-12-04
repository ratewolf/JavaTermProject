package final_project.controller;

import final_project.domain.Member;

// 현재 로그인한 회원을 기억한다. 프로그램 전체에서 하나만 쓰므로 static으로 만든다.
public class Session {
    private static Member loginMember = null;

    public static void login(Member member) {
        loginMember = member;
    }

    public static void logout() {
        loginMember = null;
    }

    public static boolean isLogin() {
        return loginMember != null;
    }

    public static boolean isAdmin() {
        return loginMember != null && loginMember.isAdmin();
    }

    public static Member getMember() {
        return loginMember;
    }

    // 로그인하지 않았으면 null
    public static String getMemberId() {
        if (loginMember == null) {
            return null;
        }
        return loginMember.getMemberId();
    }
}

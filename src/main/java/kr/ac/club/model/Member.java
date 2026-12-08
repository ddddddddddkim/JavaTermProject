package kr.ac.club.model;

/** 동아리 회원. 식별자와 학번은 서로 다른 개념이다. */
public record Member(long id, String studentNo, String name, String department, String phone) {
    @Override public String toString() { return name + " (" + studentNo + ")"; }
}

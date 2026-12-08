package kr.ac.club.model;

/** 비품 한 행은 대여 가능한 실물 한 개를 뜻한다. */
public record Equipment(long id, String assetCode, String name, String category,
                        String location, boolean usable) {
    @Override public String toString() { return name + " (" + assetCode + ")"; }
}

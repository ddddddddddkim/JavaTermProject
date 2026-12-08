package kr.ac.club.model;

import java.time.LocalDate;

public record Rental(long id, long memberId, long equipmentId, String memberName,
                     String equipmentName, LocalDate rentedOn, LocalDate dueOn,
                     LocalDate returnedOn, String note) {
    public boolean isReturned() { return returnedOn != null; }
    public boolean isOverdue() { return !isReturned() && dueOn.isBefore(LocalDate.now()); }
}

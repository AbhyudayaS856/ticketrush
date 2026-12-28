package com.Abhyudaya.ticketrush.dto;
import com.Abhyudaya.ticketrush.entity.SeatStatus;

public record SeatResponse(
        Long id,
        String label,
        SeatStatus status
) {
}
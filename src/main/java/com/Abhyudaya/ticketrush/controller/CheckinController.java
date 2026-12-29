package com.Abhyudaya.ticketrush.controller;
import com.Abhyudaya.ticketrush.dto.CheckinRequest;
import com.Abhyudaya.ticketrush.dto.CheckinResponse;
import com.Abhyudaya.ticketrush.service.CheckinService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/checkin")
public class CheckinController {

    private final CheckinService checkinService;

    public CheckinController(CheckinService checkinService) {
        this.checkinService = checkinService;
    }

    @PostMapping
    public CheckinResponse checkIn(@Valid @RequestBody CheckinRequest request) {
        return checkinService.checkIn(request);
    }
}
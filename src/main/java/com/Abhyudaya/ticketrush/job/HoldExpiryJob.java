package com.Abhyudaya.ticketrush.job;
import com.Abhyudaya.ticketrush.service.BookingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class HoldExpiryJob {

    private static final Logger log = LoggerFactory.getLogger(HoldExpiryJob.class);

    private final BookingService bookingService;

    public HoldExpiryJob(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    // Runs 30 seconds after the previous run finished, forever
    @Scheduled(fixedDelay = 30_000)
    public void releaseExpiredHolds() {
        int released = bookingService.releaseExpiredHolds();
        if (released > 0) {
            log.info("Released {} expired seat hold(s)", released);
        }
    }
}
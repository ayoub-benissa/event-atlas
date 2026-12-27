package tn.iit.eventatlas.bookings;

import java.util.UUID;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "events", url = "${EVENT_URL:http://localhost:8082}")
interface EventClient {
    record Reserve(UUID reservationKey) {}
    record Receipt(long eventId, UUID reservationKey) {}

    @PostMapping("/internal/events/{id}/reservations")
    Receipt reserve(@PathVariable("id") long id, @RequestBody Reserve request);
}

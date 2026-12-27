package tn.iit.eventatlas.events;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
class EventController {
    private final EventService events;

    EventController(EventService events) { this.events = events; }

    @PostMapping("/api/events")
    ResponseEntity<EventDto> create(@Valid @RequestBody EventDto.Create input) {
        var event = events.create(input);
        return ResponseEntity.created(URI.create("/api/events/" + event.id())).body(event);
    }

    @GetMapping("/api/events")
    List<EventDto> list() { return events.list(); }

    @GetMapping("/api/events/{id}")
    EventDto get(@PathVariable @Positive long id) { return events.get(id); }

    @PostMapping("/internal/events/{id}/reservations")
    EventDto.Receipt reserve(@PathVariable @Positive long id, @Valid @RequestBody EventDto.Reserve input) {
        return events.reserve(id, input.reservationKey());
    }

    @GetMapping("/internal/events/{id}/reservations/{key}")
    EventDto.Receipt receipt(@PathVariable @Positive long id, @PathVariable UUID key) {
        return events.receipt(id, key);
    }
}

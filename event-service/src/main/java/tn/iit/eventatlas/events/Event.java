package tn.iit.eventatlas.events;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
class Event {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(nullable = false)
    String title;
    @Column(nullable = false)
    String venue;
    @Column(nullable = false)
    Instant startsAt;
    int capacity;
    int availableSeats;

    protected Event() {}

    Event(EventDto.Create input) {
        title = input.title().strip();
        venue = input.venue().strip();
        startsAt = input.startsAt();
        capacity = input.capacity();
        availableSeats = capacity;
    }
}

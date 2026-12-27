package tn.iit.eventatlas.events;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
class Reservation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(nullable = false, unique = true)
    UUID reservationKey;
    @Column(nullable = false)
    long eventId;

    protected Reservation() {}

    Reservation(long eventId, UUID key) {
        this.eventId = eventId;
        this.reservationKey = key;
    }
}

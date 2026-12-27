package tn.iit.eventatlas.bookings;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "event_id"}))
class Booking {
    enum Status { PENDING, CONFIRMED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(name = "user_id", nullable = false)
    long userId;
    @Column(name = "event_id", nullable = false)
    long eventId;
    @Column(nullable = false, unique = true)
    UUID reservationKey;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    Status status;

    protected Booking() {}

    Booking(long userId, long eventId) {
        this.userId = userId;
        this.eventId = eventId;
        reservationKey = UUID.randomUUID();
        status = Status.PENDING;
    }
}

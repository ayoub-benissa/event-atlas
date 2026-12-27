package tn.iit.eventatlas.events;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface ReservationRepository extends JpaRepository<Reservation, Long> {
    boolean existsByEventIdAndReservationKey(long eventId, UUID reservationKey);
}

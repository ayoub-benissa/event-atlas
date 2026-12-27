package tn.iit.eventatlas.bookings;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.transaction.annotation.Transactional;

interface BookingRepository extends JpaRepository<Booking, Long> {
    Optional<Booking> findByUserIdAndEventId(long userId, long eventId);
    List<Booking> findByUserIdOrderByIdDesc(long userId);

    @Transactional @Modifying
    @Query("update Booking b set b.status = 'CONFIRMED' where b.id = ?1 and b.status = 'PENDING'")
    int confirm(long id);

    @Transactional @Modifying
    @Query("delete from Booking b where b.id = ?1 and b.status = 'PENDING'")
    void discardPending(long id);
}

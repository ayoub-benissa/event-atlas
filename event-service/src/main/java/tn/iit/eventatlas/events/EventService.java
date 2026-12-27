package tn.iit.eventatlas.events;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@Service
class EventService {
    private final EventRepository events;
    private final ReservationRepository reservations;

    EventService(EventRepository events, ReservationRepository reservations) {
        this.events = events;
        this.reservations = reservations;
    }

    EventDto create(EventDto.Create input) {
        return EventDto.from(events.save(new Event(input)));
    }

    List<EventDto> list() {
        return events.findAllByOrderByStartsAtAsc().stream().map(EventDto::from).toList();
    }

    EventDto get(long id) {
        return events.findById(id).map(EventDto::from)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Event not found"));
    }

    @Transactional
    public EventDto.Receipt reserve(long id, UUID key) {
        Event event = events.lockById(id)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Event not found"));
        // A lost HTTP reply can cause the same request to arrive again, even when sold out.
        if (!reservations.existsByEventIdAndReservationKey(id, key)) {
            if (!event.startsAt.isAfter(Instant.now())) {
                throw new ResponseStatusException(CONFLICT, "Event has started");
            }
            if (event.availableSeats == 0) {
                throw new ResponseStatusException(CONFLICT, "Event sold out");
            }
            event.availableSeats--;
            reservations.save(new Reservation(id, key));
        }
        return new EventDto.Receipt(id, key);
    }

    EventDto.Receipt receipt(long id, UUID key) {
        if (!reservations.existsByEventIdAndReservationKey(id, key)) {
            throw new ResponseStatusException(NOT_FOUND, "Reservation not found");
        }
        return new EventDto.Receipt(id, key);
    }
}

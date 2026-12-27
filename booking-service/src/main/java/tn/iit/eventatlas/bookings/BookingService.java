package tn.iit.eventatlas.bookings;

import feign.FeignException;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@Service
class BookingService {
    private final BookingRepository bookings;
    private final UserClient users;
    private final EventClient events;

    BookingService(BookingRepository bookings, UserClient users, EventClient events) {
        this.bookings = bookings;
        this.users = users;
        this.events = events;
    }

    BookingDto book(BookingDto.Create input) {
        try {
            var user = users.find(input.userId());
            if (user == null || user.id() != input.userId()) {
                throw new ResponseStatusException(SERVICE_UNAVAILABLE, "Could not verify user");
            }
        } catch (FeignException e) {
            if (e.status() == 404) throw new ResponseStatusException(NOT_FOUND, "User not found");
            throw new ResponseStatusException(SERVICE_UNAVAILABLE, "User service unavailable");
        }

        // Repository methods commit independently. Never hold a DB lock across an HTTP call.
        Booking intent = bookings.findByUserIdAndEventId(input.userId(), input.eventId())
                .orElseGet(() -> start(input));
        if (intent.status == Booking.Status.CONFIRMED) throw duplicate();

        try {
            var receipt = events.reserve(intent.eventId, new EventClient.Reserve(intent.reservationKey));
            if (receipt == null || receipt.eventId() != intent.eventId
                    || !intent.reservationKey.equals(receipt.reservationKey())) {
                throw unavailable();
            }
        } catch (FeignException e) {
            if (e.status() == 404 || e.status() == 409) {
                bookings.discardPending(intent.id);
                if (e.status() == 404) throw new ResponseStatusException(NOT_FOUND, "Event not found");
                throw new ResponseStatusException(CONFLICT, "Event sold out or already started");
            }
            // The event service might have committed. Keep the same key for the next POST.
            throw unavailable();
        }
        if (bookings.confirm(intent.id) == 0) throw duplicate();
        return get(intent.id);
    }

    private Booking start(BookingDto.Create input) {
        try {
            return bookings.saveAndFlush(new Booking(input.userId(), input.eventId()));
        } catch (DataIntegrityViolationException race) {
            throw duplicate();
        }
    }

    private ResponseStatusException duplicate() {
        return new ResponseStatusException(CONFLICT, "Booking already exists for this attendee");
    }

    private ResponseStatusException unavailable() {
        return new ResponseStatusException(SERVICE_UNAVAILABLE,
                "Event service unavailable. Retry this booking to check the reservation.");
    }

    BookingDto get(long id) {
        return bookings.findById(id).map(BookingDto::from)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Booking not found"));
    }

    List<BookingDto> list(long userId) {
        return bookings.findByUserIdOrderByIdDesc(userId).stream().map(BookingDto::from).toList();
    }
}

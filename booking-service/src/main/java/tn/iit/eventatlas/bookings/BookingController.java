package tn.iit.eventatlas.bookings;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bookings")
class BookingController {
    private final BookingService bookings;

    BookingController(BookingService bookings) { this.bookings = bookings; }

    @PostMapping
    ResponseEntity<BookingDto> create(@Valid @RequestBody BookingDto.Create input) {
        var booking = bookings.book(input);
        return ResponseEntity.created(URI.create("/api/bookings/" + booking.id())).body(booking);
    }

    @GetMapping("/{id}")
    BookingDto get(@PathVariable @Positive long id) { return bookings.get(id); }

    @GetMapping
    List<BookingDto> list(@RequestParam @Positive long userId) { return bookings.list(userId); }
}

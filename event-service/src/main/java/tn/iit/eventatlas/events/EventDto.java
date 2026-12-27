package tn.iit.eventatlas.events;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.UUID;

record EventDto(Long id, String title, String venue, Instant startsAt, int capacity, int availableSeats) {
    record Create(@NotBlank @Size(max = 120) String title,
                  @NotBlank @Size(max = 120) String venue,
                  @NotNull @Future Instant startsAt,
                  @Positive int capacity) {}

    record Reserve(@NotNull UUID reservationKey) {}
    record Receipt(long eventId, UUID reservationKey) {}

    static EventDto from(Event event) {
        return new EventDto(event.id, event.title, event.venue, event.startsAt,
                event.capacity, event.availableSeats);
    }
}

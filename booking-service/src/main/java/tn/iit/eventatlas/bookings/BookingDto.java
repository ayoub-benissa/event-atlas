package tn.iit.eventatlas.bookings;

import jakarta.validation.constraints.Positive;

record BookingDto(Long id, long userId, long eventId, Booking.Status status) {
    record Create(@Positive long userId, @Positive long eventId) {}

    static BookingDto from(Booking booking) {
        return new BookingDto(booking.id, booking.userId, booking.eventId, booking.status);
    }
}

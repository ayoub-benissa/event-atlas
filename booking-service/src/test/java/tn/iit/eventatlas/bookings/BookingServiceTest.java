package tn.iit.eventatlas.bookings;

import feign.FeignException;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class BookingServiceTest {
    @Test
    void retryUsesThePersistedKeyAfterAnUncertainOutcome() {
        var repo = mock(BookingRepository.class);
        UserClient users = id -> new UserClient.User(id, "Aya", "aya@example.org");
        var keys = new ArrayList<UUID>();
        var timeout = mock(FeignException.class);
        when(timeout.status()).thenReturn(-1);
        EventClient events = (id, request) -> {
            keys.add(request.reservationKey());
            if (keys.size() == 1) throw timeout;
            return new EventClient.Receipt(id, request.reservationKey());
        };
        var pending = new Booking(1, 2);
        pending.id = 7L;
        when(repo.findByUserIdAndEventId(1, 2)).thenReturn(Optional.empty(), Optional.of(pending));
        when(repo.saveAndFlush(any())).thenReturn(pending);
        when(repo.confirm(7)).thenAnswer(call -> {
            pending.status = Booking.Status.CONFIRMED;
            return 1;
        });
        when(repo.findById(7L)).thenReturn(Optional.of(pending));
        var service = new BookingService(repo, users, events);
        var input = new BookingDto.Create(1, 2);
        assertThatThrownBy(() -> service.book(input)).isInstanceOfSatisfying(ResponseStatusException.class,
                e -> assertThat(e.getStatusCode().value()).isEqualTo(503));
        verify(repo, never()).discardPending(anyLong());
        assertThat(service.book(input).status()).isEqualTo(Booking.Status.CONFIRMED);
        assertThat(keys).containsExactly(pending.reservationKey, pending.reservationKey);
    }
}

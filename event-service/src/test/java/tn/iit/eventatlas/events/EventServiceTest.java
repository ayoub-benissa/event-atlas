package tn.iit.eventatlas.events;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.server.ResponseStatusException;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:seat_test")
class EventServiceTest {
    @Autowired EventService events;

    private long create(int capacity) {
        return events.create(new EventDto.Create("Night show", "Sfax", Instant.now().plusSeconds(3600), capacity)).id();
    }

    @Test
    void replayAfterLostResponseStillFindsTheSameSeat() {
        long id = create(1);
        UUID key = UUID.randomUUID();
        var first = events.reserve(id, key);
        assertThat(events.reserve(id, key)).isEqualTo(first);
        assertThat(events.receipt(id, key)).isEqualTo(first);
        assertThat(events.get(id).availableSeats()).isZero();
    }

    @Test
    void duplicateKeyOnAnotherEventRollsBackItsSeatChange() {
        UUID key = UUID.randomUUID();
        events.reserve(create(1), key);
        long second = create(1);
        assertThatThrownBy(() -> events.reserve(second, key))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(events.get(second).availableSeats()).isOne();
    }

    @Test
    void simultaneousRequestsHaveExactlyOneWinner() throws Exception {
        long id = create(1);
        var start = new CyclicBarrier(2);
        Callable<Integer> attempt = () -> {
            start.await(5, TimeUnit.SECONDS);
            try {
                events.reserve(id, UUID.randomUUID());
                return 201;
            } catch (ResponseStatusException e) {
                return e.getStatusCode().value();
            }
        };
        try (var pool = Executors.newFixedThreadPool(2)) {
            var a = pool.submit(attempt);
            var b = pool.submit(attempt);
            assertThat(List.of(a.get(), b.get())).containsExactlyInAnyOrder(201, 409);
        }
        assertThat(events.get(id).availableSeats()).isZero();
    }
}

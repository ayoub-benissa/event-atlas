package tn.iit.eventatlas.events;

import java.time.*;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.*;

@Configuration
@ConditionalOnProperty(name = "atlas.samples", havingValue = "true", matchIfMissing = true)
class SampleEvents {
    @Bean
    ApplicationRunner seed(EventRepository repository, EventService service) {
        return args -> {
            if (repository.count() != 0) return;
            var today = LocalDate.now(ZoneId.of("Africa/Tunis"));
            service.create(new EventDto.Create("Medina Jazz Nights", "Dar El Jeld, Tunis",
                    today.plusDays(5).atTime(19, 0).toInstant(ZoneOffset.UTC), 1));
            service.create(new EventDto.Create("Coastal Design Forum", "The Foundry, Sfax",
                    today.plusDays(9).atTime(9, 0).toInstant(ZoneOffset.UTC), 42));
            service.create(new EventDto.Create("Cinema on the Roof", "Studio 12, Sousse",
                    today.plusDays(12).atTime(18, 30).toInstant(ZoneOffset.UTC), 24));
            service.create(new EventDto.Create("Ceramics at Sunrise", "Atelier Bleu, Nabeul",
                    today.plusDays(17).atTime(7, 0).toInstant(ZoneOffset.UTC), 8));
        };
    }
}

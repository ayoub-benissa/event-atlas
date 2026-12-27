package tn.iit.eventatlas.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class Routes {
    @Bean
    RouteLocator publicApi(RouteLocatorBuilder builder,
                           @Value("${USER_URL:http://localhost:8081}") String users,
                           @Value("${EVENT_URL:http://localhost:8082}") String events,
                           @Value("${BOOKING_URL:http://localhost:8083}") String bookings) {
        return builder.routes()
                .route("users", r -> r.path("/api/users", "/api/users/**").uri(users))
                .route("events", r -> r.path("/api/events", "/api/events/**").uri(events))
                .route("bookings", r -> r.path("/api/bookings", "/api/bookings/**").uri(bookings))
                .build();
    }
}

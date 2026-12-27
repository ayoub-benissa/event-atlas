package tn.iit.eventatlas.bookings;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "users", url = "${USER_URL:http://localhost:8081}")
interface UserClient {
    record User(long id, String name, String email) {}

    @GetMapping("/api/users/{id}")
    User find(@PathVariable("id") long id);
}

package tn.iit.eventatlas.users;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
class UserController {
    private final UserService users;

    UserController(UserService users) { this.users = users; }

    @PostMapping
    ResponseEntity<UserDto> create(@Valid @RequestBody UserDto.Create input) {
        var user = users.create(input);
        return ResponseEntity.created(URI.create("/api/users/" + user.id())).body(user);
    }

    @GetMapping
    List<UserDto> list() { return users.list(); }

    @GetMapping("/{id}")
    UserDto get(@Positive @PathVariable long id) { return users.get(id); }
}

package tn.iit.eventatlas.users;

import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@Service
class UserService {
    private final UserRepository users;

    UserService(UserRepository users) { this.users = users; }

    UserDto create(UserDto.Create input) {
        String email = input.email().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email)) {
            throw new ResponseStatusException(CONFLICT, "Email already registered");
        }
        return UserDto.from(users.saveAndFlush(new Attendee(input.name().strip(), email)));
    }

    UserDto get(long id) {
        return users.findById(id).map(UserDto::from)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "User not found"));
    }

    List<UserDto> list() {
        return users.findAll().stream().map(UserDto::from).toList();
    }
}

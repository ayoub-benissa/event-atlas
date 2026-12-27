package tn.iit.eventatlas.users;

import jakarta.validation.constraints.*;

record UserDto(Long id, String name, String email) {
    record Create(@NotBlank @Size(max = 80) String name,
                  @NotBlank @Email @Size(max = 254) String email) {}

    static UserDto from(Attendee user) {
        return new UserDto(user.id, user.name, user.email);
    }
}

package tn.iit.eventatlas.users;

import org.springframework.data.jpa.repository.JpaRepository;

interface UserRepository extends JpaRepository<Attendee, Long> {
    boolean existsByEmail(String email);
}

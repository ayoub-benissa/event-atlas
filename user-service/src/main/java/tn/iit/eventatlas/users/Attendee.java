package tn.iit.eventatlas.users;

import jakarta.persistence.*;

@Entity
class Attendee {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(nullable = false, length = 80)
    String name;
    @Column(nullable = false, unique = true)
    String email;

    protected Attendee() {}

    Attendee(String name, String email) {
        this.name = name;
        this.email = email;
    }
}

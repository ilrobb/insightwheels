package com.insightwheels.repository.app;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.insightwheels.entity.app.AppUser;
import com.insightwheels.entity.app.Role;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    // Login: l'email va passata già in minuscolo.
    Optional<AppUser> findByEmail(String email);

    // Registrazione: email già usata?
    boolean existsByEmail(String email);

    // Job dei KO: a chi mandare l'email.
    List<AppUser> findByRole(Role role);
}

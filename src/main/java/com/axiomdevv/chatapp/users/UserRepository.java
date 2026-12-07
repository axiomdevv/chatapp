package com.axiomdevv.chatapp.users;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

interface UserRepository extends JpaRepository<User,Long> {

    Optional<User> findByUsernameIgnoreCase(String username);
    Optional<User> findByEmail(String email);

    boolean existsByUsernameIgnoreCase(String username);
    boolean existsByEmail(String email);
}

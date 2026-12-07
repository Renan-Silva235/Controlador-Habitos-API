package com.habito_controle.User.repository;

import com.habito_controle.User.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmail(String email);

    @Query("select u from User u where email = :email and emailVerified = true")
    Optional<User> findByEmailAndEmailVerified(@Param("email") String email);

    boolean existsByEmail(String email);
}

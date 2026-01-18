package com.planxcel.planxcel.repositories;

import com.planxcel.planxcel.entities.User;
import com.planxcel.planxcel.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for User entity.
 * Provides database access methods for user queries.
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    Optional<User> findByEmail(String email);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
    List<User> findByRole(Role role);
    /**
     * Find all employees assigned to a specific lead
     * @param leadId the ID of the lead
     * @return list of employees under the specified lead
     */
    List<User> findByAssignedLeadId(Long leadId);
}


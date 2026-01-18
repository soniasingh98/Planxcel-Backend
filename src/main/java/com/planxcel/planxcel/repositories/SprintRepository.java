package com.planxcel.planxcel.repositories;

import com.planxcel.planxcel.entities.Sprint;
import com.planxcel.planxcel.enums.SprintStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface SprintRepository extends JpaRepository<Sprint, Long> {

    List<Sprint> findByLeadId(Long leadId);

    List<Sprint> findByLeadIdAndStatus(Long leadId, SprintStatus status);

    List<Sprint> findByLeadIdAndStatusOrderByCreatedAtDesc(Long leadId, SprintStatus status);

    // Find active sprints (end date is in present or future) for a specific lead
    @Query("SELECT s FROM Sprint s WHERE s.lead.id = :leadId AND s.endDate >= :currentDate ORDER BY s.endDate ASC")
    List<Sprint> findActiveSprintsByLeadId(@Param("leadId") Long leadId, @Param("currentDate") LocalDateTime currentDate);
}
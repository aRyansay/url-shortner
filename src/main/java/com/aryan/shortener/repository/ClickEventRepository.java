package com.aryan.shortener.repository;

import com.aryan.shortener.model.ClickEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ClickEventRepository extends JpaRepository<ClickEvent, Long> {

    List<ClickEvent> findTop10ByShortCodeOrderByClickedAtDesc(String shortCode);

    @Query("SELECT c.referrer, COUNT(c) FROM ClickEvent c WHERE c.shortCode = :shortCode "
            + "GROUP BY c.referrer ORDER BY COUNT(c) DESC")
    List<Object[]> topReferrers(@Param("shortCode") String shortCode);

    long countByShortCode(String shortCode);
}

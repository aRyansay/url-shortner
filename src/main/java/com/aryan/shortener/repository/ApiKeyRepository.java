package com.aryan.shortener.repository;

import com.aryan.shortener.model.ApiKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ApiKeyRepository extends JpaRepository<ApiKey, Long> {

    @Query("SELECT k.owner FROM ApiKey k WHERE k.keyValue = :keyValue AND k.active = true")
    Optional<String> findActiveOwnerByKey(@Param("keyValue") String keyValue);
}

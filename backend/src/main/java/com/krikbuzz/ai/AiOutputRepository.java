package com.krikbuzz.ai;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AiOutputRepository extends JpaRepository<AiOutput, UUID> {
}

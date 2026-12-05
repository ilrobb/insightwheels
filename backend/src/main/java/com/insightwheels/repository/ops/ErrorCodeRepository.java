package com.insightwheels.repository.ops;

import org.springframework.data.jpa.repository.JpaRepository;
import com.insightwheels.entity.ops.ErrorCode;

// La chiave è il codice (String), non un Long.
public interface ErrorCodeRepository extends JpaRepository<ErrorCode, String> {
}

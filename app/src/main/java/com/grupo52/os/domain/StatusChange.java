package com.grupo52.os.domain;

import com.grupo52.os.domain.enums.Status;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StatusChange {
    private Long id;
    private Status status;
    private LocalDateTime createdAt;
}

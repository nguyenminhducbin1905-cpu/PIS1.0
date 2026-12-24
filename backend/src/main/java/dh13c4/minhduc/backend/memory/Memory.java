package dh13c4.minhduc.backend.memory;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/** Mot dieu chu muon tro ly nho lau dai (bang ai.memory, SRS H12). Chi co Memory da duyet, khong co ban nhap. */
@Entity
@Table(name = "memory", schema = "ai")
@Getter
@Setter
public class Memory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "memory_id")
    private Long id;

    private String content;

    @Enumerated(EnumType.STRING)
    private MemorySource source;

    private Instant createdAt;

    private Instant updatedAt;
}

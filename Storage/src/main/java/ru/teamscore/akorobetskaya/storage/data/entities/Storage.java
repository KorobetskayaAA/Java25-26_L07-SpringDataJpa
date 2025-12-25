package ru.teamscore.akorobetskaya.storage.data.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import ru.teamscore.akorobetskaya.storage.data.entities.embeddable.AuditedEntity;
import ru.teamscore.akorobetskaya.storage.data.entities.embeddable.ReferenceEntity;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "storage")
public class Storage {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false)
    @EqualsAndHashCode.Include
    private UUID id;

    @Embedded
    private ReferenceEntity referenceEntity;

    @Column(name = "title")
    private String title;

    @Column(name = "location")
    private String location;

    @JsonIgnore
    @OneToMany(mappedBy = "storage", orphanRemoval = true)
    private Set<StoredItem> storedItems = new LinkedHashSet<>();

    @Embedded
    private final AuditedEntity auditedEntity = new AuditedEntity();

    public Storage(String code, String title, String location) {
        this.referenceEntity = new ReferenceEntity(code);
        this.title = title;
        this.location = location;
    }

    @Override
    public String toString() {
        return title + " [" + referenceEntity.getCode() + "] " + location;
    }
}

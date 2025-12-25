package ru.teamscore.akorobetskaya.storage.data.entities;


import jakarta.persistence.*;
import lombok.*;
import ru.teamscore.akorobetskaya.storage.data.entities.embeddable.AuditedEntity;
import ru.teamscore.akorobetskaya.storage.data.entities.embeddable.DocumentEntity;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "operation_document")
public class OperationDocument {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false)
    @EqualsAndHashCode.Include
    private UUID id;

    @Embedded
    private final DocumentEntity documentEntity = new DocumentEntity();

    @ManyToOne
    @JoinColumn(name = "source_id")
    private Storage source;

    @ManyToOne
    @JoinColumn(name = "destination_id")
    private Storage destination;

    @Setter(AccessLevel.NONE)
    @OneToMany(mappedBy = "operationDocument", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<Operation> operations = new LinkedHashSet<>();

    @Embedded
    private final AuditedEntity auditedEntity = new AuditedEntity();
}
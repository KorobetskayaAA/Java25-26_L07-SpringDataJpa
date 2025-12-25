package ru.teamscore.akorobetskaya.storage.data.entities.embeddable;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Embeddable
public class ReferenceEntity {
    @Column(name = "code", nullable = false, unique = true, length = 9)
    private String code;
}

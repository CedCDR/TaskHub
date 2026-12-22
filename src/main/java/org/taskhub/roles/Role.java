package org.taskhub.roles;

import jakarta.annotation.Nonnull;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.*;
import org.taskhub.entities.BaseEntity;

@Getter
@Setter
@NoArgsConstructor
// Ohne explicitlyIncluded würde die von der Datenbank generierten ID beim Vergleich
// von zwei Rollen-Objekten verwendet werden
@EqualsAndHashCode(onlyExplicitlyIncluded = true)

@Entity
public class Role {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    @EqualsAndHashCode.Include //Nur Namen vergleichen
    @Column(unique = true) //Keine Rollen mit identischen Namen
    @NotBlank
    private String name;
}

package ro.ubb.soa.apavel.model;

import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.GenericGenerator;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import java.util.List;

@Getter
@Setter
@Entity
public class SneakerStore {
    @Id
    @GeneratedValue(generator = "UUID")
    @GenericGenerator(
            name = "UUID",
            strategy = "org.hibernate.id.UUIDGenerator"
    )
    private String sneakerStoreId;
    private String sneakerStoreName;
    private String sneakerStoreAddress;
    private String sneakerStoreDescription;
    private Float sneakerStoreRating;

    @OneToMany
    private List<Sneaker> inventory;
}

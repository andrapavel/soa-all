package ro.ubb.soa.apavel.model;

import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.GenericGenerator;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;

@Getter
@Setter
@Entity
public class Sneaker {
    @Id
    @GeneratedValue(generator = "UUID")
    @GenericGenerator(
            name = "UUID",
            strategy = "org.hibernate.id.UUIDGenerator"
    )
    private String sneakerId;
    private String sneakerBrand;
    private String sneakerName;
    private Float sneakerPrice;
    private Float sneakerSize;
    private Integer pairsAvailable;
    private Boolean isInStock;
}

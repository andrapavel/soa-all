package ro.ubb.soa.apavel.model;

import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Cascade;
import org.hibernate.annotations.CascadeType;
import org.hibernate.annotations.GenericGenerator;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import java.util.List;

@Getter
@Setter
@Entity
public class SneakerStoreOrder {
    @Id
    @GeneratedValue(generator = "UUID")
    @GenericGenerator(
            name = "UUID",
            strategy = "org.hibernate.id.UUIDGenerator"
    )
    private String orderId;
    private String username;
    private String name;
    private String deliveryAddress;
    private String phoneNumber;
    private Float price;
    private String emailAddress;
    @OneToMany
    @Cascade(CascadeType.ALL)
    private List<OrderItem> items;
}

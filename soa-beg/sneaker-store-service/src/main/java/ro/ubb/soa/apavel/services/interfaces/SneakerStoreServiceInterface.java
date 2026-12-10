package ro.ubb.soa.apavel.services.interfaces;

import org.springframework.stereotype.Service;
import ro.ubb.soa.apavel.model.SneakerStore;

import java.util.List;

@Service
public interface SneakerStoreServiceInterface {
    public List<SneakerStore> getAllSneakerStores();

    public SneakerStore getSneakerStoreById(String id);

}

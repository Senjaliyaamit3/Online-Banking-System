package repository;

import domain.Customer;
import java.util.*;

public class CustomerRespository {
    private final Map<String, Customer> customersById = new HashMap<>();

    // ✅ નવા Customer ઉમેરવા માટે
    public void save(Customer customer) {
        customersById.put(customer.getId(), customer);
    }

    // ✅ IDથી Customer શોધવા માટે
    public Optional<Customer> findById(String id) {
        return Optional.ofNullable(customersById.get(id));
    }

    // ✅ બધા Customerની યાદી આપવા માટે
    public List<Customer> findAll() {
        return new ArrayList<>(customersById.values());
    }
}
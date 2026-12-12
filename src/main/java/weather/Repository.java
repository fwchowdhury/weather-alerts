package weather;

import java.util.List;
import java.util.Optional;

/** Repository pattern: services read and write subscriptions only through this interface. */
public interface Repository<T, ID> {
    void save(T item);
    Optional<T> findById(ID id);
    List<T> findAll();
    void delete(ID id);
}

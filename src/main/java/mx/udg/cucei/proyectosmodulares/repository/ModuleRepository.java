package mx.udg.cucei.proyectosmodulares.repository;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;
import mx.udg.cucei.proyectosmodulares.model.Module;

import java.util.List;
import java.util.Optional;

@Repository
public interface ModuleRepository extends CrudRepository<Module, Integer> {
    Optional<Module> findByName(String name);
    boolean existsByNameIgnoreCaseAndDeletedAtIsNull(String name);
    List<Module> findAllByDeletedAtIsNull();
    Optional<Module> findByIdAndDeletedAtIsNull(int id);
}

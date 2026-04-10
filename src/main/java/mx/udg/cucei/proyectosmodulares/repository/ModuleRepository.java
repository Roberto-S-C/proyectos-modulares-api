package mx.udg.cucei.proyectosmodulares.repository;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;
import mx.udg.cucei.proyectosmodulares.model.Module;

@Repository
public interface ModuleRepository extends CrudRepository<Module, Integer> {
}

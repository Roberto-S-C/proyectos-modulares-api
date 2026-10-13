package mx.udg.cucei.proyectosmodulares.repository;

import mx.udg.cucei.proyectosmodulares.model.ProjectModule;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjectModuleRepository extends CrudRepository<ProjectModule, Integer> {
    List<ProjectModule> findByModuleId(int moduleId);
}

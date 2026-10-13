package mx.udg.cucei.proyectosmodulares.repository;

import mx.udg.cucei.proyectosmodulares.model.ProjectModulePreevaluation;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ProjectModulePreevaluationRepository extends CrudRepository<ProjectModulePreevaluation, Integer> {
    Optional<ProjectModulePreevaluation> findByProjectModuleIdAndEvaluatorId(int projectModuleId, String evaluatorId);

    boolean existsByProjectModule_Module_Id(int moduleId);
}

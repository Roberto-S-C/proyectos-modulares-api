package mx.udg.cucei.proyectosmodulares.repository;

import mx.udg.cucei.proyectosmodulares.model.ProjectEvaluator;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProjectEvaluatorRepository extends CrudRepository<ProjectEvaluator, Integer> {
    boolean existsByEvaluatorIdAndProjectId(String evaluatorId, int projectId);
}

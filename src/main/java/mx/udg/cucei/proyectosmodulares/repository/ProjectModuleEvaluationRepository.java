package mx.udg.cucei.proyectosmodulares.repository;

import mx.udg.cucei.proyectosmodulares.model.ProjectModuleEvaluation;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectModuleEvaluationRepository extends CrudRepository<ProjectModuleEvaluation, Integer> {
    List<ProjectModuleEvaluation> findByProjectModuleId(int projectModuleId);

    Optional<ProjectModuleEvaluation> findByEvaluatorIdAndProjectModuleIdAndModuleQuestionId(String evaluatorId, int projectModuleId, int moduleQuestionId);

    List<ProjectModuleEvaluation> findByProjectModule_Project_Id(int projectId);

    boolean existsByProjectModule_Module_Id(int moduleId);

    List<ProjectModuleEvaluation> findByModuleQuestionId(int moduleQuestionId);

    List<ProjectModuleEvaluation> findByPresentationSemester_Semester(String semester);
}

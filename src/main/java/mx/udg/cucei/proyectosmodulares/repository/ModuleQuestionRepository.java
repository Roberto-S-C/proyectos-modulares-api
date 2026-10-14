package mx.udg.cucei.proyectosmodulares.repository;

import mx.udg.cucei.proyectosmodulares.model.ModuleQuestion;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ModuleQuestionRepository extends CrudRepository<ModuleQuestion, Integer> {
    // Includes retired questions, unlike Module.questions
    List<ModuleQuestion> findByModuleId(int moduleId);
}

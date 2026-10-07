package mx.udg.cucei.proyectosmodulares.repository;

import mx.udg.cucei.proyectosmodulares.model.PreevaluationComment;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PreevaluationCommentRepository extends CrudRepository<PreevaluationComment, Integer> {
    List<PreevaluationComment> findByProjectIdOrderByCreatedAtDesc(int projectId);
}

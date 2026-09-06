package mx.udg.cucei.proyectosmodulares.repository;

import mx.udg.cucei.proyectosmodulares.model.FileReview;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FileReviewRepository extends CrudRepository<FileReview, Integer> {

}

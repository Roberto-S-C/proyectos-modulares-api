package mx.udg.cucei.proyectosmodulares.repository;

import mx.udg.cucei.proyectosmodulares.model.PresentationSemester;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PresentationSemesterRepository extends CrudRepository<PresentationSemester, Integer> {
    Optional<PresentationSemester> findBySemester(String semester);
}

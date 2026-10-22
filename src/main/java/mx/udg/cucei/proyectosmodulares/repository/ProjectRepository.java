package mx.udg.cucei.proyectosmodulares.repository;

import mx.udg.cucei.proyectosmodulares.enums.ProjectStatus;
import mx.udg.cucei.proyectosmodulares.model.Project;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface ProjectRepository extends CrudRepository<Project, Integer> {
    @Query("SELECT p FROM Project p WHERE p.status IS NULL OR p.status <> :status")
    List<Project> findByStatusNotOrNull(@Param("status") ProjectStatus status);

    List<Project> findByStatusNotIn(Collection<ProjectStatus> statuses);

    List<Project> findByPresentationSemester_SemesterOrderByIdAsc(String semester);

    @Query("""
            SELECT p.status AS status, COUNT(p) AS total
            FROM Project p
            WHERE p.presentationSemester.semester = :presentationSemester
            GROUP BY p.status
            """)
    List<ProjectStatusCount> countByStatusForPresentationSemester(@Param("presentationSemester") String presentationSemester);
}

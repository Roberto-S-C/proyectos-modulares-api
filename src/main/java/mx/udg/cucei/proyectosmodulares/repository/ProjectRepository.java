package mx.udg.cucei.proyectosmodulares.repository;

import mx.udg.cucei.proyectosmodulares.dto.ProjectDto;
import mx.udg.cucei.proyectosmodulares.enums.ProjectStatus;
import mx.udg.cucei.proyectosmodulares.model.Project;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

    // The project lists select the DTO columns directly: loading Project entities would also load
    // each one's advisor (and their projectMembership), semester and files, several queries per project.
    String PROJECT_DTO_SELECT = """
            SELECT new mx.udg.cucei.proyectosmodulares.dto.ProjectDto(
                p.id, p.name, p.status, p.description,
                ps.evaluationDate, ps.preevaluationDate, ps.semester, COALESCE(f.url, ''))
            FROM Project p
            JOIN p.presentationSemester ps
            LEFT JOIN p.files f ON f.fileType.name = 'Portada'
            """;

    // An empty name, semester or status means "any"
    String PROJECT_SEARCH_FILTERS = """
            WHERE (:name = '' OR lower(p.name) LIKE CONCAT('%', lower(:name), '%'))
              AND (:semester = '' OR ps.semester = :semester)
              AND (:status = '' OR CAST(p.status AS String) = :status)
            """;

    @Query(value = PROJECT_DTO_SELECT + PROJECT_SEARCH_FILTERS,
            countQuery = "SELECT COUNT(p) FROM Project p JOIN p.presentationSemester ps " + PROJECT_SEARCH_FILTERS)
    Page<ProjectDto> searchProjects(@Param("name") String name,
                                    @Param("semester") String semester,
                                    @Param("status") String status,
                                    Pageable pageable);

    @Query(PROJECT_DTO_SELECT + "ORDER BY p.name, p.id")
    List<ProjectDto> findAllProjectDtos();

    @Query("""
            SELECT p.status AS status, COUNT(p) AS total
            FROM Project p
            WHERE p.presentationSemester.semester = :presentationSemester
            GROUP BY p.status
            """)
    List<ProjectStatusCount> countByStatusForPresentationSemester(@Param("presentationSemester") String presentationSemester);
}

package mx.udg.cucei.proyectosmodulares.repository;

import mx.udg.cucei.proyectosmodulares.model.ProjectFile;
import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface ProjectFileRepository  extends CrudRepository<ProjectFile, Integer> {
    List<ProjectFile> findByFileTypeId(int fileTypeId);
}

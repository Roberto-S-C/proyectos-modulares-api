package mx.udg.cucei.proyectosmodulares.service;

import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.enums.ProjectFileStatus;
import mx.udg.cucei.proyectosmodulares.enums.ProjectStatus;
import mx.udg.cucei.proyectosmodulares.model.FileType;
import mx.udg.cucei.proyectosmodulares.model.Project;
import mx.udg.cucei.proyectosmodulares.model.ProjectFile;
import mx.udg.cucei.proyectosmodulares.repository.FileTypeRepository;
import mx.udg.cucei.proyectosmodulares.repository.ProjectFileRepository;
import mx.udg.cucei.proyectosmodulares.repository.ProjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProjectFileService {
    private final ProjectFileRepository projectFileRepository;
    private final FileTypeRepository fileTypeRepository;
    private final ProjectRepository projectRepository;

    @Transactional
    public List<ProjectFile> createDefaultProjectFiles (Project project) {
        List<ProjectFile> projectFiles = new ArrayList<>();
        fileTypeRepository.findAll()
                        .forEach(fileType -> {
                            ProjectFile projectFile = new ProjectFile();
                            projectFile.setUrl("");
                            if (fileType.getName().equals("Portada")) projectFile.setUrl("default_project.jpg");
                            projectFile.setStatus(ProjectFileStatus.FALTANTE);
                            projectFile.setFileType(fileType);
                            projectFile.setProject(project);
                            projectFiles.add(projectFile);
                        });
        projectFileRepository.saveAll(projectFiles);
        return projectFiles;
    }

    @Transactional
    public List<ProjectFile> createProjectFilesForFileType(FileType fileType) {
        List<ProjectFile> projectFiles = new ArrayList<>();
        projectRepository.findByStatusNotOrNull(ProjectStatus.APROVADO)
                .forEach(project -> {
                    ProjectFile projectFile = new ProjectFile();
                    projectFile.setUrl("");
                    projectFile.setStatus(ProjectFileStatus.FALTANTE);
                    projectFile.setFileType(fileType);
                    projectFile.setProject(project);
                    projectFiles.add(projectFile);
                });
        projectFileRepository.saveAll(projectFiles);
        return projectFiles;
    }

    public boolean fileBelongsToProject(int projectId, ProjectFile file) {
        if (file.getProject().getId() == projectId) return true;
        return false;
    }

    public boolean isProjectFileAccessible(ProjectFile file) {
        ProjectFileStatus fileStatus = file.getStatus();
        if (fileStatus.equals(ProjectFileStatus.CARGANDO) || fileStatus.equals(ProjectFileStatus.FALLIDO) || fileStatus.equals(ProjectFileStatus.FALTANTE)) return false;
        return true;
    }

}

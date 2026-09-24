package mx.udg.cucei.proyectosmodulares.repository;

import mx.udg.cucei.proyectosmodulares.enums.ProjectStatus;

public interface ProjectStatusCount {
    ProjectStatus getStatus();
    long getTotal();
}

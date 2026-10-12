package mx.udg.cucei.proyectosmodulares.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class SemesterScheduler {
    private final ProjectService projectService;

    /**
     * Every day right after midnight: first roll projects over into the next semester, then flag
     * the ones that reached their preevaluation date without a new module as ATRASADO. Both are
     * idempotent, so a missed run is caught up by the next one (except ATRASADO, which only
     * fires on the preevaluation date itself).
     */
    @Scheduled(cron = "0 5 0 * * *")
    public void runDailySemesterJobs() {
        try {
            projectService.rolloverProjects();
        }
        catch (Exception e) {
            log.error("Semester rollover failed", e);
        }

        try {
            projectService.markLateProjects();
        }
        catch (Exception e) {
            log.error("Marking ATRASADO projects failed", e);
        }
    }
}

package mx.udg.cucei.proyectosmodulares.service;

import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.dto.CreatePresentationSemesterDto;
import mx.udg.cucei.proyectosmodulares.dto.PresentationSemesterDto;
import mx.udg.cucei.proyectosmodulares.dto.UpdatePresentationSemesterDto;
import mx.udg.cucei.proyectosmodulares.exception.BadRequestException;
import mx.udg.cucei.proyectosmodulares.exception.ResourceNotAvailableException;
import mx.udg.cucei.proyectosmodulares.exception.ResourceNotFoundException;
import mx.udg.cucei.proyectosmodulares.mapper.PresentationSemesterMapper;
import mx.udg.cucei.proyectosmodulares.model.PresentationSemester;
import mx.udg.cucei.proyectosmodulares.repository.PresentationSemesterRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

@Service
@RequiredArgsConstructor
public class PresentationSemesterService {
    private static final int ALLOWED_YEARS_AHEAD = 3;
    private static final Pattern SEMESTER_PATTERN = Pattern.compile("^\\d{4}[AB]$");

    private final PresentationSemesterRepository presentationSemesterRepository;

    public List<PresentationSemesterDto> getAllPresentationSemesters() {
        List<PresentationSemester> presentationSemesters = StreamSupport
                .stream(presentationSemesterRepository.findAll().spliterator(), false)
                .collect(Collectors.toList());

        return PresentationSemesterMapper.presentationSemestersToDto(presentationSemesters);
    }

    public PresentationSemesterDto getPresentationSemester(int id) {
        PresentationSemester presentationSemester = presentationSemesterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Presentation Semester " + id + " not found"));

        return PresentationSemesterMapper.presentationSemesterToDto(presentationSemester);
    }

    @Transactional
    public PresentationSemesterDto createPresentationSemester(CreatePresentationSemesterDto createDto) {
        String semester = createDto.semester();

        if (!isWithinAllowedRange(semester)) {
            throw new BadRequestException("Presentation Semester " + semester + " is invalid, it must not have passed and must be within " + ALLOWED_YEARS_AHEAD + " years from today");
        }

        if (presentationSemesterRepository.findBySemester(semester).isPresent()) {
            throw new ResourceNotAvailableException("Presentation Semester " + semester + " already exists");
        }

        LocalDate date = parseDate(createDto.date());
        validateDateForSemester(semester, date);

        PresentationSemester presentationSemester = new PresentationSemester();
        presentationSemester.setSemester(semester);
        presentationSemester.setDate(date);
        presentationSemesterRepository.save(presentationSemester);

        return PresentationSemesterMapper.presentationSemesterToDto(presentationSemester);
    }

    @Transactional
    public PresentationSemesterDto updatePresentationSemesterDate(int id, UpdatePresentationSemesterDto updateDto) {
        PresentationSemester presentationSemester = presentationSemesterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Presentation Semester " + id + " not found"));

        if (hasPassed(presentationSemester)) {
            throw new ResourceNotAvailableException("Presentation Semester " + presentationSemester.getSemester() + " has already passed and can't be modified");
        }

        validateDateForSemester(presentationSemester.getSemester(), updateDto.date());

        presentationSemester.setDate(updateDto.date());
        presentationSemesterRepository.save(presentationSemester);

        return PresentationSemesterMapper.presentationSemesterToDto(presentationSemester);
    }

    public PresentationSemester findOrCreateBySemester(String semester) {
        return presentationSemesterRepository.findBySemester(semester)
                .orElseGet(() -> {
                    PresentationSemester newPresentationSemester = new PresentationSemester();
                    newPresentationSemester.setSemester(semester);
                    return presentationSemesterRepository.save(newPresentationSemester);
                });
    }

    /** A semester has passed once its presentation date is behind us or the half-year it belongs to is over. */
    public static boolean hasPassed(PresentationSemester presentationSemester) {
        LocalDate today = LocalDate.now();
        if (presentationSemester.getDate() != null && presentationSemester.getDate().isBefore(today)) return true;
        return isWellFormed(presentationSemester.getSemester()) && getSemesterEnd(presentationSemester.getSemester()).isBefore(today);
    }

    /**
     * The semester a project created today gets registered into. Registration for a semester
     * opens the month it starts and stays "on time" through its 3rd month; after that latecomers
     * are pushed to the next semester instead:
     *   Jan-Mar  -> this year's A (on time)
     *   Apr-Sep  -> this year's B (Apr-Jun is late for A, Jul-Sep is on time for B)
     *   Oct-Dec  -> next year's A (late for B)
     */
    public static String getProjectRegistrationSemester() {
        LocalDate today = LocalDate.now();
        int year = today.getYear();
        int month = today.getMonthValue();

        if (month <= 3) return year + "A";
        if (month <= 9) return year + "B";
        return (year + 1) + "A";
    }

    /** 2026A is Jan 1 - Jun 30 of 2026, 2026B is Jul 1 - Dec 31 of 2026. */
    public static LocalDate getSemesterStart(String semester) {
        int year = Integer.parseInt(semester.substring(0, 4));
        return semester.endsWith("A") ? LocalDate.of(year, 1, 1) : LocalDate.of(year, 7, 1);
    }

    public static LocalDate getSemesterEnd(String semester) {
        int year = Integer.parseInt(semester.substring(0, 4));
        return semester.endsWith("A") ? LocalDate.of(year, 6, 30) : LocalDate.of(year, 12, 31);
    }

    /** Whether `semester` comes strictly after `other` (e.g. "2027A" is after "2026B"). */
    public static boolean isAfter(String semester, String other) {
        return getSemesterStart(semester).isAfter(getSemesterStart(other));
    }

    /** A semester can be created while it hasn't ended yet and starts at most ALLOWED_YEARS_AHEAD years from today. */
    private static boolean isWithinAllowedRange(String semester) {
        if (!isWellFormed(semester)) return false;
        LocalDate today = LocalDate.now();
        return !getSemesterEnd(semester).isBefore(today) && !getSemesterStart(semester).isAfter(today.plusYears(ALLOWED_YEARS_AHEAD));
    }

    private static boolean isWellFormed(String semester) {
        return semester != null && SEMESTER_PATTERN.matcher(semester).matches();
    }

    private static LocalDate parseDate(String date) {
        try {
            return LocalDate.parse(date);
        }
        catch (DateTimeParseException e) {
            throw new BadRequestException("Invalid date " + date + ", expected format yyyy-MM-dd");
        }
    }

    private static void validateDateForSemester(String semester, LocalDate date) {
        if (date.isBefore(LocalDate.now())) {
            throw new BadRequestException("The presentation date can't be a date that has already passed");
        }

        if (isWellFormed(semester)) {
            LocalDate start = getSemesterStart(semester);
            LocalDate end = getSemesterEnd(semester);
            if (date.isBefore(start) || date.isAfter(end)) {
                throw new BadRequestException("The presentation date must be between " + start + " and " + end + " for " + semester);
            }
        }
    }
}

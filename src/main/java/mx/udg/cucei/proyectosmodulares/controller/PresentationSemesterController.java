package mx.udg.cucei.proyectosmodulares.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.dto.CreatePresentationSemesterDto;
import mx.udg.cucei.proyectosmodulares.dto.PresentationSemesterDto;
import mx.udg.cucei.proyectosmodulares.dto.UpdatePresentationSemesterDto;
import mx.udg.cucei.proyectosmodulares.service.PresentationSemesterService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/presentation-semesters")
@RequiredArgsConstructor
public class PresentationSemesterController {
    private final PresentationSemesterService presentationSemesterService;

    @GetMapping
    public List<PresentationSemesterDto> getPresentationSemesters() {
        return presentationSemesterService.getAllPresentationSemesters();
    }

    @GetMapping("/{id}")
    public PresentationSemesterDto getPresentationSemester(@PathVariable int id) {
        return presentationSemesterService.getPresentationSemester(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public PresentationSemesterDto createPresentationSemester(@Valid @RequestBody CreatePresentationSemesterDto createDto) {
        return presentationSemesterService.createPresentationSemester(createDto);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public PresentationSemesterDto updatePresentationSemester(@PathVariable int id, @Valid @RequestBody UpdatePresentationSemesterDto updateDto) {
        return presentationSemesterService.updatePresentationSemesterDate(id, updateDto);
    }
}

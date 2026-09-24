package mx.udg.cucei.proyectosmodulares.service;

import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.dto.PresentationSemesterDto;
import mx.udg.cucei.proyectosmodulares.dto.UpdatePresentationSemesterDto;
import mx.udg.cucei.proyectosmodulares.exception.ResourceNotFoundException;
import mx.udg.cucei.proyectosmodulares.mapper.PresentationSemesterMapper;
import mx.udg.cucei.proyectosmodulares.model.PresentationSemester;
import mx.udg.cucei.proyectosmodulares.repository.PresentationSemesterRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

@Service
@RequiredArgsConstructor
public class PresentationSemesterService {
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

    public PresentationSemesterDto updatePresentationSemesterDate(int id, UpdatePresentationSemesterDto updateDto) {
        PresentationSemester presentationSemester = presentationSemesterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Presentation Semester " + id + " not found"));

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
}

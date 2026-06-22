package com.healthcare.mapper;

import com.healthcare.dto.request.DoctorRequest;
import com.healthcare.dto.response.DoctorLeaveResponse;
import com.healthcare.dto.response.DoctorResponse;
import com.healthcare.entity.Doctor;
import com.healthcare.entity.DoctorLeave;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

@Mapper(unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface DoctorMapper {

    @Mapping(target = "active", ignore = true)
    @Mapping(target = "availableDays", ignore = true)
    Doctor toEntity(DoctorRequest request);

    DoctorResponse toResponse(Doctor doctor);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "availableDays", ignore = true)
    void updateEntity(DoctorRequest request, @MappingTarget Doctor doctor);

    @Mapping(target = "doctorId", source = "doctor.id")
    DoctorLeaveResponse toLeaveResponse(DoctorLeave leave);
}

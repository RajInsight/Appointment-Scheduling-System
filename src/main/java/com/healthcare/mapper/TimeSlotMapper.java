package com.healthcare.mapper;

import com.healthcare.dto.response.TimeSlotResponse;
import com.healthcare.entity.TimeSlot;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface TimeSlotMapper {

    @Mapping(target = "doctorId", source = "doctor.id")
    @Mapping(target = "available", expression = "java(slot.hasCapacity())")
    TimeSlotResponse toResponse(TimeSlot slot);
}

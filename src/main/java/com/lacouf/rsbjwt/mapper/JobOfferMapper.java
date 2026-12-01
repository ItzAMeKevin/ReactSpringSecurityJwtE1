package com.lacouf.rsbjwt.mapper;


import com.lacouf.rsbjwt.model.JobOffer;
import com.lacouf.rsbjwt.service.dto.JobOfferCreateDTO;
import com.lacouf.rsbjwt.service.dto.JobOfferDetailDTO;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

import com.lacouf.rsbjwt.service.dto.JobOfferDto;

@Mapper(componentModel = "spring", uses = AdresseMapper.class)
public interface JobOfferMapper {

    @Mapping(target = "employer", ignore = true)
    JobOffer toEntity(JobOfferCreateDTO dto);


    @Mapping(target = "companyName", source = "employer.companyName")
    @Mapping(target = "location", source = "adresse")
    @Mapping(target = "refusalFeedback", source = "refusalFeedback")
    @Mapping(target = "numberOfPositions", source = "numberOfPositions")
    @Mapping(target = "hiredCount", ignore = true)
    @Mapping(target = "pendingCandidateCount", ignore = true)
    JobOfferDetailDTO toDto(JobOffer entity);


    @Mapping(target = "companyName", source = "employer.companyName")
    JobOfferDto toDtoSimple(JobOffer entity);

    List<JobOfferDetailDTO> toDtoList(List<JobOffer> entities);

    List<JobOfferDto> toDtoListJobOffers(List<JobOffer> entities);
}
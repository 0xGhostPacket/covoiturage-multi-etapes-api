package com.youcode.covoiturageapi.mapper;

import com.youcode.covoiturageapi.dto.ReservationResponseDto;
import com.youcode.covoiturageapi.entity.Reservation;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface ReservationMapper {

    @Mapping(source = "passager.id", target = "passagerId")
    @Mapping(source = "trajet.id", target = "trajetId")
    @Mapping(source = "pointMontee.id", target = "pointMonteeId")
    @Mapping(source = "pointMontee.ville", target = "villeMontee")
    @Mapping(source = "pointDescente.id", target = "pointDescenteId")
    @Mapping(source = "pointDescente.ville", target = "villeDescente")
    ReservationResponseDto toResponseDto(Reservation reservation);

    List<ReservationResponseDto> toResponseDtoList(List<Reservation> reservations);
}
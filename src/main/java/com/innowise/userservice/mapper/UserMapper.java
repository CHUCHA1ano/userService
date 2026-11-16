package com.innowise.userservice.mapper;

import com.innowise.userservice.model.dto.UserCreateDto;
import com.innowise.userservice.model.dto.UserInternalCreateDto;
import com.innowise.userservice.model.dto.UserResponseDto;
import com.innowise.userservice.model.dto.UserUpdateDto;
import com.innowise.userservice.model.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring",
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE,
        uses = PaymentCardMapper.class)
public interface UserMapper {

    User toEntity(UserCreateDto dto);

    User toEntity(UserInternalCreateDto dto);

    UserResponseDto toResponse(User entity);

    void updateEntity(UserUpdateDto dto, @MappingTarget User entity);
}

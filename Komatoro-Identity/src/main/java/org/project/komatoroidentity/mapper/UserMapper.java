package org.project.komatoroidentity.mapper;

import org.mapstruct.*;
import org.project.komatoroidentity.dto.request.Registration;
import org.project.komatoroidentity.dto.response.User;

import java.util.List;

@Mapper(componentModel = "spring",
    unmappedTargetPolicy = ReportingPolicy.IGNORE,
    nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface UserMapper {
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "verified", constant = "false")
    @Mapping(target = "password", source = "password")
    @Mapping(target = "username", source = "username")
    @Mapping(target = "email", source = "email")
    @Mapping(target = "role", source = "role", defaultValue = "USER")
    org.project.komatoroidentity.model.User dtoCreateToEntity(Registration dto);

    User toResponse(org.project.komatoroidentity.model.User user);

    List<User> toResponseList(List<org.project.komatoroidentity.model.User> users);
}

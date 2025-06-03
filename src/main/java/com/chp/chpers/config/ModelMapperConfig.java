package com.chp.chpers.config;

import com.chp.chpers.dto.AuthzDTO;
import com.chp.chpers.dto.AuthzDTO.PermissionDto;
import com.chp.chpers.dto.AuthzDTO.RoleDto;
import com.chp.chpers.entity.PermissionEntity;
import com.chp.chpers.entity.RoleEntity;
import org.modelmapper.Converter;
import org.modelmapper.ModelMapper;
import org.modelmapper.convention.MatchingStrategies;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Set;
import java.util.stream.Collectors;

@Configuration
public class ModelMapperConfig {

    @Bean
    public ModelMapper modelMapper() {
        ModelMapper mm = new ModelMapper();

        // Cấu hình chung
        mm.getConfiguration()
                .setMatchingStrategy(MatchingStrategies.STANDARD)
                .setFieldMatchingEnabled(true)
                .setFieldAccessLevel(org.modelmapper.config.Configuration.AccessLevel.PRIVATE)
                .setSkipNullEnabled(true);

        // Converter: PermissionEntity -> PermissionDto
        Converter<PermissionEntity, PermissionDto> permissionConverter = ctx -> {
            PermissionEntity src = ctx.getSource();
            return new PermissionDto(
                    src.getResource().getCode(),
                    src.getOperation().name()
            );
        };
        mm.typeMap(PermissionEntity.class, PermissionDto.class)
                .setConverter(permissionConverter);

        // Converter: RoleEntity -> RoleDto
        Converter<RoleEntity, RoleDto> roleConverter = ctx -> {
            RoleEntity src = ctx.getSource();
            Set<PermissionDto> perms = src.getPermissions().stream()
                    .map(entity -> mm.map(entity, PermissionDto.class))
                    .collect(Collectors.toSet());
            return new RoleDto(
                    src.getId(),
                    src.getName(),
                    src.getDescription()
            );
        };
        mm.typeMap(RoleEntity.class, RoleDto.class)
                .setConverter(roleConverter);

        // Converter: RoleEntity -> RoleDtoForList
        Converter<RoleEntity, AuthzDTO.RoleDtoForList> roleForListConverter = ctx -> {
            RoleEntity src = ctx.getSource();
            return new AuthzDTO.RoleDtoForList(
                    src.getId(),
                    src.getName(),
                    src.getDescription(),
                    src.getCreatedAt(),
                    src.getCreatedBy(),
                    src.getIsDeleted() != null && src.getIsDeleted() // Chuyển đổi Boolean sang boolean
            );
        };
        mm.typeMap(RoleEntity.class, AuthzDTO.RoleDtoForList.class)
                .setConverter(roleForListConverter);


        return mm;
    }
}

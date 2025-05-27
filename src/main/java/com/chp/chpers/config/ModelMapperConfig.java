package com.chp.chpers.config;

import com.chp.chpers.dto.authz.AuthzDTO.PermissionDto;
import com.chp.chpers.dto.authz.AuthzDTO.RoleDto;
import com.chp.chpers.entity.PermissionEntity;
import com.chp.chpers.entity.RoleEntity;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeMap;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.stream.Collectors;

@Configuration
public class ModelMapperConfig {

    @Bean
    public ModelMapper modelMapper() {
        ModelMapper mapper = new ModelMapper();

        /* ===== PermissionEntity -> PermissionDto ===== */
        TypeMap<PermissionEntity, PermissionDto> permTypeMap =
                mapper.createTypeMap(PermissionEntity.class, PermissionDto.class);

        permTypeMap.setConverter(ctx -> {
            PermissionEntity src = ctx.getSource();
            return new PermissionDto(
                    src.getId(),
                    src.getName(),
                    src.getDescription(),
                    src.getParentPermission() != null ? src.getParentPermission().getId() : null
            );
        });

        /* ===== RoleEntity -> RoleDto ===== */
        TypeMap<RoleEntity, RoleDto> roleTypeMap =
                mapper.createTypeMap(RoleEntity.class, RoleDto.class);

        roleTypeMap.setConverter(ctx -> {
            RoleEntity src = ctx.getSource();
            return new RoleDto(
                    src.getId(),
                    src.getName(),
                    src.getDescription(),
                    src.getPermissions() == null ? null :
                            src.getPermissions().stream()
                                    .map(p -> mapper.map(p, PermissionDto.class))
                                    .collect(Collectors.toSet())
            );
        });

        return mapper;
    }
}

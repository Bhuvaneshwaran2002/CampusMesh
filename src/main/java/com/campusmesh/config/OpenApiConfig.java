package com.campusmesh.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    org.springdoc.core.customizers.OperationCustomizer formBodies(){
        return (operation,method)->{
            if(!java.util.Set.of("createUser","createUserByAdmin","login","password","profile","createBookingRequest","reject","change")
                    .contains(method.getMethod().getName()) || operation.getParameters()==null) return operation;
            var form=new io.swagger.v3.oas.models.media.ObjectSchema();
            operation.getParameters().removeIf(parameter->{
                if(!"query".equals(parameter.getIn())) return false;
                var field=parameter.getSchema();
                if(parameter.getName().toLowerCase(java.util.Locale.ROOT).contains("password")) field.setFormat("password");
                form.addProperty(parameter.getName(),field);
                if(Boolean.TRUE.equals(parameter.getRequired())) form.addRequiredItem(parameter.getName());
                return true;
            });
            operation.setRequestBody(new io.swagger.v3.oas.models.parameters.RequestBody().required(true).content(
                new io.swagger.v3.oas.models.media.Content().addMediaType("application/x-www-form-urlencoded",
                        new io.swagger.v3.oas.models.media.MediaType().schema(form))));
            return operation;
        };
    }

    @Bean
    OpenAPI campusMeshOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("CampusMesh API")
                        .version("v1")
                        .description("College resource conflict resolution and smart scheduling API."))
                .components(new Components()
                        .addSecuritySchemes("bearerAuth",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")))
                .addSecurityItem(
                        new SecurityRequirement().addList("bearerAuth")
                );
    }
}
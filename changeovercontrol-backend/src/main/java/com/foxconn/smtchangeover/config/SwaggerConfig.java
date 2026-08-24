package com.foxconn.smtchangeover.config;

import com.fasterxml.jackson.databind.type.TypeFactory;
import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.core.converter.ModelConverter;
import io.swagger.v3.core.converter.ModelConverterContext;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.tags.Tag;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Iterator;
import java.util.List;

@Configuration
public class SwaggerConfig implements WebMvcConfigurer, ModelConverter {
    @Value("${springdoc.api-docs.info.version}")
    private String version;

    // --- CONSTANTES (Para usar nas Interfaces) ---
    public static final String TAG_AUTH = "Autenticação";
    public static final String TAG_WORK_ORDER = "Work Orders";
    public static final String TAG_BOM = "BOM";
    public static final String TAG_FEEDER = "Feeder List";
    public static final String TAG_CHECK_LIST = "Check List";
    public static final String TAG_CHECK_LIST_OPERATION = "Check List Operation";
    public static final String TAG_TR_ITEM = "WareHouse";
    public static final String TAG_ASSEMBLY = "Montagem SMT";
    public static final String TAG_FLOW = "Fluxos";
    public static final String TAG_ABSENCE_SIGN = "Sinalização de Ausência";
    public static final String TAG_USERS = "Usuários";
    public static final String TAG_ROLES = "Perfis";
    public static final String TAG_MODULES = "Módulos";
    public static final String TAG_PASSWORD = "Senha";
    public static final String TAG_CHECKLIST_OCCURRENCE = "Checklist Occurrence";
    public static final String TAG_WHATSAPP = "WhatsApp (WAHA)";
    public static final String TAG_NOTIFICATIONS = "Notificações";
    public static final String TAG_WAHA_MONITOR = "Monitor WAHA";
    public static final String TAG_WAHA_HEALTH = "Saúde WAHA";
    public static final String TAG_IN_APP_NOTIFICATIONS = "Notificações In-App";
    public static final String TAG_REGISTER = "Cadastros Gerais";
    public static final String TAG_DASHBOARD = "Dashboard";
    public static final String TAG_CHECKLIST_DASHBOARD = "Dashboard Checklist Operacional";
    public static final String TAG_CHECKLIST_OCCURRENCE_LIVE = "Ocorrências do Checklist (Tempo Real)";
    public static final String TAG_NOTIFICATION_CLEANUP = "Limpeza de Notificações";

    // --- DESCRIÇÕES (Internas) ---
    private static final String DESC_AUTH = "Endpoint de Login";
    private static final String DESC_WORK_ORDER = "Gerenciamento de Work Orders";
    private static final String DESC_BOM = "Gerenciamento de BOMs";
    private static final String DESC_FEEDER = "Gerenciamento de Feeder Lists";
    private static final String DESC_CHECK_LIST = "Gerenciamento de Check List";
    private static final String DESC_CHECK_LIST_OPERATION = "Gerenciamento de Check List";
    private static final String DESC_TR_ITEM = "Gerenciamento de WareHouse";
    private static final String DESC_ASSEMBLY = "Gerenciamento de Montagens SMT";
    private static final String DESC_USERS = "Gerenciamento de usuários do sistema";
    private static final String DESC_ROLES = "Gerenciamento de perfis e permissões";
    private static final String DESC_MODULES = "Gerenciamento de módulos do sistema";
    private static final String DESC_CHECKLIST_OCCURRENCE = "Gerenciamento de Ocorrências do Checklist";


    @Bean
    public OpenAPI customOpenAPI() {
        final String securitySchemeName = "Bearer Token";

        return new OpenAPI()
                .addSecurityItem(new SecurityRequirement()
                        .addList(securitySchemeName))
                .components(new Components()
                        .addSecuritySchemes(securitySchemeName, new SecurityScheme()
                                .name(securitySchemeName)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .info(new Info()
                        .title("SMT Changeover API")
                        .description("API para controle de changeover SMT")
                        .version(version)
                        .contact(new Contact()
                                .name("Foxconn Team")
                                .email("danilo.pinto@foxconn.com")))
                .tags(
                        List.of(
                                new Tag().name(TAG_AUTH).description(DESC_AUTH),
                                new Tag().name(TAG_WORK_ORDER).description(DESC_WORK_ORDER),
                                new Tag().name(TAG_BOM).description(DESC_BOM),
                                new Tag().name(TAG_FEEDER).description(DESC_FEEDER),
                                new Tag().name(TAG_CHECK_LIST).description(DESC_CHECK_LIST),
                                new Tag().name(TAG_CHECK_LIST_OPERATION).description(DESC_CHECK_LIST_OPERATION),
                                new Tag().name(TAG_ASSEMBLY).description(DESC_ASSEMBLY),
                                new Tag().name(TAG_TR_ITEM).description(DESC_TR_ITEM),
                                new Tag().name(TAG_USERS).description(DESC_USERS),
                                new Tag().name(TAG_ROLES).description(DESC_ROLES),
                                new Tag().name(TAG_MODULES).description(DESC_MODULES),
                                new Tag().name(TAG_WAHA_MONITOR).description("Monitoramento de envios WhatsApp (WAHA)"),
                                new Tag().name(TAG_REGISTER).description("Gerenciamento de cadastros gerais"),
                                new Tag().name(TAG_IN_APP_NOTIFICATIONS).description("Central de notificações in-app do usuário autenticado"),
                                new Tag().name(TAG_DASHBOARD).description("Dashboard de indicadores de Changeover SMT"),
                                new Tag().name(TAG_CHECKLIST_DASHBOARD).description("Dashboard de relatórios de execução de checklist"),
                                new Tag().name(TAG_CHECKLIST_OCCURRENCE_LIVE).description("Monitor em tempo real das ocorrências de checklists em execução")
                        )
                );
    }

    @Bean
    public OpenApiCustomizer swaggerPageableCustomizer() {
        return openApi -> openApi.getPaths().values().stream()
                .flatMap(pathItem -> pathItem.readOperations().stream())
                .forEach(operation -> {
                    if (operation.getParameters() != null) {
                        operation.getParameters().forEach(parameter -> {
                            switch (parameter.getName()) {
                                case "page":
                                    parameter.setDescription("Número da página");
                                    break;
                                case "size":
                                    parameter.setDescription("Quantidade de itens por página");
                                    break;
                                case "sort":
                                    parameter.setDescription("Critério de ordenação: propriedade,(asc|desc). " +
                                            "Ex: partNumber,asc");
                                    break;
                            }
                        });
                    }
                });
    }

    //    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/swagger-ui.html")
                .setViewName("redirect:/swagger-ui/index.html");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/swagger-ui/**")
                .addResourceLocations("classpath:/static/swagger-ui/");
    }

    @Override
    public Schema<?> resolve(AnnotatedType type, ModelConverterContext context, Iterator<ModelConverter> chain) {
        if (type.getType() == null) {
            return chain.hasNext() ? chain.next().resolve(type, context, chain) : null;
        }

        String className = TypeFactory.defaultInstance().constructType(type.getType()).getRawClass().getName();

        // ❌ Oculta classes do pacote "models" ou "entities"
        if (className.startsWith("com.foxconn.smtchangeover.model")) {
            return null;
        }

        return chain.hasNext() ?
                chain
                        .next()
                        .resolve(type, context, chain)
                : null;
    }
}
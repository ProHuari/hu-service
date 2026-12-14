package com.huariservice.huariia.services;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.huariservice.huariia.config.CacheConfig;
import com.huariservice.huariia.dto.senado.SenadoMatterDto;
import com.huariservice.huariia.dto.senado.SenadoSenatorDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Service orchestrating integration with the Senado Federal Open Data API
 * for active senators and legislative matters with resilient fallbacks.
 */
@Slf4j
@Service
public class SenadoIntegrationService {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String baseUrl;

    @org.springframework.beans.factory.annotation.Autowired
    public SenadoIntegrationService(
            @Qualifier("senadoRestClient") RestClient restClient,
            @Value("${app.senado.base-url:https://legis.senado.leg.br/dadosabertos}") String baseUrl) {
        this(restClient, new ObjectMapper(), baseUrl);
    }

    public SenadoIntegrationService(
            RestClient restClient,
            ObjectMapper objectMapper,
            String baseUrl) {
        this.restClient = restClient;
        this.objectMapper = objectMapper != null ? objectMapper : new ObjectMapper();
        this.baseUrl = baseUrl;
    }

    /**
     * Lists current active federal senators, optionally filtered by state (UF) and party.
     */
    @Cacheable(value = CacheConfig.SENADO_SENATORS, unless = "#result == null || #result.isEmpty()")
    public List<SenadoSenatorDto> fetchCurrentSenators(String state, String party) {
        try {
            String rawJson = restClient.get()
                    .uri("/senador/lista/atual.json")
                    .retrieve()
                    .body(String.class);

            if (rawJson == null || rawJson.isBlank()) {
                return Collections.emptyList();
            }

            List<SenadoSenatorDto> senators = parseSenatorsFromJson(rawJson);

            return senators.stream()
                    .filter(s -> state == null || state.isBlank()
                            || (s.siglaUf() != null && s.siglaUf().equalsIgnoreCase(state.trim())))
                    .filter(s -> party == null || party.isBlank()
                            || (s.siglaPartido() != null && s.siglaPartido().equalsIgnoreCase(party.trim())))
                    .toList();
        } catch (RestClientResponseException ex) {
            log.warn("Senado API returned HTTP status {}: {}", ex.getStatusCode().value(), ex.getMessage());
            return Collections.emptyList();
        } catch (ResourceAccessException ex) {
            log.warn("Timeout or network error connecting to Senado API: {}", ex.getMessage());
            return Collections.emptyList();
        } catch (Exception ex) {
            log.warn("Unexpected error reading senators from Senado API: {}", ex.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * Queries legislative matters from Senado Federal API with defensive fallback.
     */
    @Cacheable(value = CacheConfig.SENADO_MATTERS, unless = "#result == null || #result.isEmpty()")
    public List<SenadoMatterDto> fetchMatters(String sigla, Integer year) {
        try {
            String type = (sigla != null && !sigla.isBlank()) ? sigla.trim().toUpperCase() : "PL";
            UriComponentsBuilder builder = UriComponentsBuilder.fromPath("/materia/pesquisa/lista.json")
                    .queryParam("sigla", type);
            if (year != null && year > 0) {
                builder.queryParam("ano", year);
            }

            String rawJson = restClient.get()
                    .uri(builder.build().toUriString())
                    .retrieve()
                    .body(String.class);

            if (rawJson == null || rawJson.isBlank()) {
                return Collections.emptyList();
            }

            return parseMattersFromJson(rawJson);
        } catch (RestClientResponseException ex) {
            log.warn("Senado API matters returned HTTP status {}: {}", ex.getStatusCode().value(), ex.getMessage());
            return Collections.emptyList();
        } catch (ResourceAccessException ex) {
            log.warn("Timeout connecting to Senado API matters: {}", ex.getMessage());
            return Collections.emptyList();
        } catch (Exception ex) {
            log.warn("Unexpected error reading matters from Senado API: {}", ex.getMessage());
            return Collections.emptyList();
        }
    }

    private List<SenadoSenatorDto> parseSenatorsFromJson(String json) {
        List<SenadoSenatorDto> list = new ArrayList<>();
        try {
            JsonNode root = objectMapper.readTree(json);
            JsonNode parlamentaresNode = root.path("ListaParlamentarEmExercicio")
                    .path("Parlamentares")
                    .path("Parlamentar");

            if (parlamentaresNode.isArray()) {
                for (JsonNode node : parlamentaresNode) {
                    list.add(extractSenator(node));
                }
            } else if (!parlamentaresNode.isMissingNode() && !parlamentaresNode.isNull()) {
                list.add(extractSenator(parlamentaresNode));
            }
        } catch (Exception ex) {
            log.warn("Error parsing Senado senators JSON payload: {}", ex.getMessage());
        }
        return list;
    }

    private SenadoSenatorDto extractSenator(JsonNode node) {
        JsonNode idNode = node.path("IdentificacaoParlamentar");
        Long codigo = idNode.path("CodigoParlamentar").asLong(0L);
        String nomeParlamentar = idNode.path("NomeParlamentar").asText(null);
        String nomeCompleto = idNode.path("NomeCompletoParlamentar").asText(null);
        String sexo = idNode.path("SexoParlamentar").asText(null);
        String formaTratamento = idNode.path("FormaTratamento").asText(null);
        String urlFoto = idNode.path("UrlFotoParlamentar").asText(null);
        String siglaPartido = idNode.path("SiglaPartidoParlamentar").asText(null);
        String siglaUf = idNode.path("UfParlamentar").asText(null);
        String email = idNode.path("EmailParlamentar").asText(null);
        String participacao = node.path("Mandato").path("DescricaoParticipacao").asText(null);

        return new SenadoSenatorDto(
                codigo,
                nomeParlamentar,
                nomeCompleto,
                sexo,
                formaTratamento,
                urlFoto,
                siglaPartido,
                siglaUf,
                email,
                participacao
        );
    }

    private List<SenadoMatterDto> parseMattersFromJson(String json) {
        List<SenadoMatterDto> list = new ArrayList<>();
        try {
            JsonNode root = objectMapper.readTree(json);
            JsonNode materiasNode = root.path("PesquisaBasicaMateria")
                    .path("Materias")
                    .path("Materia");

            if (materiasNode.isArray()) {
                for (JsonNode node : materiasNode) {
                    list.add(extractMatter(node));
                }
            } else if (!materiasNode.isMissingNode() && !materiasNode.isNull()) {
                list.add(extractMatter(materiasNode));
            }
        } catch (Exception ex) {
            log.warn("Error parsing Senado matters JSON payload: {}", ex.getMessage());
        }
        return list;
    }

    private SenadoMatterDto extractMatter(JsonNode node) {
        JsonNode idNode = node.path("IdentificacaoMateria");
        JsonNode dadosNode = node.path("DadosBasicosMateria");

        long codigo = parseLongSafe(firstNonBlankText(
                node.path("Codigo"),
                idNode.path("CodigoMateria")), 0L);

        String sigla = firstNonBlankText(
                node.path("Sigla"),
                idNode.path("SiglaSubtipoMateria"));
        if (sigla == null) {
            sigla = "PL";
        }

        int numero = parseIntSafe(firstNonBlankText(
                node.path("Numero"),
                idNode.path("NumeroMateria")), 0);

        int ano = parseIntSafe(firstNonBlankText(
                node.path("Ano"),
                idNode.path("AnoMateria")), 0);

        String ementa = firstNonBlankText(
                node.path("Ementa"),
                dadosNode.path("EmentaMateria"));

        String autor = firstNonBlankText(
                node.path("Autor"),
                node.path("AutoresPrincipal").path("AutorPrincipal").path("NomeAutor"));

        String rawUrl = firstNonBlankText(
                node.path("UrlDetalheMateria"),
                dadosNode.path("UrlDetalheMateria"));

        String url = (codigo > 0 && (rawUrl == null || rawUrl.contains("/dadosabertos/")))
                ? "https://www25.senado.leg.br/web/atividade/materias/-/materia/" + codigo
                : rawUrl;

        return new SenadoMatterDto(
                codigo,
                sigla,
                numero,
                ano,
                ementa,
                autor,
                url
        );
    }

    private String firstNonBlankText(JsonNode... nodes) {
        for (JsonNode candidate : nodes) {
            if (candidate != null && !candidate.isMissingNode() && !candidate.isNull()) {
                String value = candidate.asText("").trim();
                if (!value.isEmpty()) {
                    return value;
                }
            }
        }
        return null;
    }

    private long parseLongSafe(String raw, long defaultValue) {
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    private int parseIntSafe(String raw, int defaultValue) {
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }
}

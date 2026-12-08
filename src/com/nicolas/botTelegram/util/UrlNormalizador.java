package com.nicolas.botTelegram.util;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Deixa a URL de uma notícia na forma canônica, para que a mesma matéria vinda
 * de queries diferentes tenha sempre a mesma chave de deduplicação.
 * Se a URL não puder ser interpretada, devolve a original sem alterar.
 */
public final class UrlNormalizador {

    // Parâmetros de rastreamento que não mudam o conteúdo da página.
    private static final List<String> PARAMETROS_RASTREAMENTO =
            List.of("fbclid", "gclid", "mc_cid", "mc_eid", "ref", "ref_src", "igshid");

    private UrlNormalizador() {
    }

    public static String normalizar(String url) {
        if (url == null) {
            return null;
        }
        try {
            URI uri = new URI(url.trim());
            if (uri.getScheme() == null || uri.getRawAuthority() == null) {
                return url;
            }

            String scheme = uri.getScheme().toLowerCase();
            String authority = uri.getRawAuthority().toLowerCase();
            String path = uri.getRawPath() == null ? "" : uri.getRawPath();
            if (path.length() > 1 && path.endsWith("/")) {
                path = path.substring(0, path.length() - 1);
            }

            String query = removerRastreamento(uri.getRawQuery());

            StringBuilder resultado = new StringBuilder(scheme).append("://").append(authority).append(path);
            if (query != null && !query.isEmpty()) {
                resultado.append('?').append(query);
            }
            // O fragmento (#...) não entra na chave: não muda a página buscada pelo servidor.
            return resultado.toString();
        } catch (URISyntaxException e) {
            return url;
        }
    }

    private static String removerRastreamento(String query) {
        if (query == null || query.isEmpty()) {
            return null;
        }
        return List.of(query.split("&")).stream()
                .filter(parametro -> !ehRastreamento(parametro))
                .collect(Collectors.joining("&"));
    }

    private static boolean ehRastreamento(String parametro) {
        int igual = parametro.indexOf('=');
        String chave = (igual < 0 ? parametro : parametro.substring(0, igual)).toLowerCase();
        return chave.startsWith("utm_") || PARAMETROS_RASTREAMENTO.contains(chave);
    }
}

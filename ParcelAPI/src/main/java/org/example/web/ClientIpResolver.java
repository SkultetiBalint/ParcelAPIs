package org.example.web;

import jakarta.servlet.http.HttpServletRequest;

/**
 * A kliens IP-címének meghatározása (a bejelentkezési korláthoz).
 *
 * <p>Az X-Forwarded-For fejlécet a kód szándékosan nem olvassa közvetlenül, mert azt bárki
 * hamisíthatja. A {@code server.forward-headers-strategy=native} beállítás miatt a Tomcat
 * RemoteIpValve csak megbízható belső proxytól (gateway, reverse proxy) fogadja el a
 * fejlécet, és ilyenkor a {@link HttpServletRequest#getRemoteAddr()} már a valódi
 * kliens címét adja vissza.</p>
 */
public final class ClientIpResolver {

    private ClientIpResolver() {
    }

    public static String resolve(HttpServletRequest request) {
        return request.getRemoteAddr();
    }
}

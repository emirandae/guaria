package com.guaria.controller;

import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

/**
 * Lee los textos de messages.properties en el idioma de la sesión.
 *
 * @author Emilio José Miranda Elizondo
 */
@Component
public class Mensajes {

    private final MessageSource messageSource;

    public Mensajes(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    public String get(String clave, Object... argumentos) {
        return messageSource.getMessage(clave, argumentos, clave, LocaleContextHolder.getLocale());
    }
}

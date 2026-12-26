package com.belmonte.ms_vehiculos.security;

import com.belmonte.ms_vehiculos.exception.SesionRequeridaException;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

//Permite recibir un UsuarioSesion como parametro en los controladores.
//El api-gateway descarta las cabeceras X-User-* que envie el cliente y pone las del token
public class UsuarioSesionResolver implements HandlerMethodArgumentResolver {
    private static final String HEADER_ROL = "X-User-Rol";
    private static final String HEADER_REF = "X-User-Ref";

    @Override
    public boolean supportsParameter(MethodParameter parametro) {
        return UsuarioSesion.class.equals(parametro.getParameterType());
    }

    @Override
    public UsuarioSesion resolveArgument(
            MethodParameter parametro,
            ModelAndViewContainer contenedor,
            NativeWebRequest request,
            WebDataBinderFactory binderFactory
    ) {
        String rol = request.getHeader(HEADER_ROL);
        if (rol == null || rol.isBlank()) {
            throw new SesionRequeridaException();
        }
        return new UsuarioSesion(rol, leerId(request.getHeader(HEADER_REF)));
    }

    //el administrador no tiene ficha: llega sin X-User-Ref
    private Long leerId(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(valor);
        } catch (NumberFormatException e) {
            throw new SesionRequeridaException();
        }
    }
}


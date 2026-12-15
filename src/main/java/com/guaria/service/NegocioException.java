package com.guaria.service;

/**
 * Una regla del negocio impide la operación: el banco rechazó la tarjeta, ya
 * no hay unidades suficientes, el pedido no está en el estado correcto, etc.
 * La clave apunta al mensaje de messages.properties que ve la persona.
 *
 * @author Emilio José Miranda Elizondo
 */
public class NegocioException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final transient Object[] argumentos;

    public NegocioException(String clave, Object... argumentos) {
        super(clave);
        this.argumentos = argumentos;
    }

    public String getClave() {
        return getMessage();
    }

    public Object[] getArgumentos() {
        return argumentos;
    }
}

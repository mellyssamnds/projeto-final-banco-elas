package com.bancoelas.exception;

// 401: credenciais inválidas no login
public class NaoAutorizadoException extends RuntimeException {
    public NaoAutorizadoException(String mensagem) {
        super(mensagem);
    }
}

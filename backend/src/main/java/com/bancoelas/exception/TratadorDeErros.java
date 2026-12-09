package com.bancoelas.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@RestControllerAdvice
public class TratadorDeErros {

    // 404: algo não existe (cliente, conta, transação)
    @ExceptionHandler(NaoEncontradoException.class)
    public ResponseEntity<ErroResposta> tratarNaoEncontrado(NaoEncontradoException e) {
        return montarResposta(HttpStatus.NOT_FOUND, e.getMessage(), List.of());
    }

    // 401: e-mail ou senha incorretos
    @ExceptionHandler(NaoAutorizadoException.class)
    public ResponseEntity<ErroResposta> tratarNaoAutorizado(NaoAutorizadoException e) {
        return montarResposta(HttpStatus.UNAUTHORIZED, e.getMessage(), List.of());
    }

    // 409: regra de negócio violada (RN01, RN04...)
    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<ErroResposta> tratarRegraNegocio(RegraNegocioException e) {
        return montarResposta(HttpStatus.CONFLICT, e.getMessage(), List.of());
    }

    // 400: campos inválidos no DTO (@NotBlank, @Positive...)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroResposta> tratarValidacao(MethodArgumentNotValidException e) {
        List<String> detalhes = new ArrayList<>();
        for (FieldError erro : e.getBindingResult().getFieldErrors()) {
            detalhes.add(erro.getField() + ": " + erro.getDefaultMessage());
        }
        return montarResposta(HttpStatus.BAD_REQUEST, "Dados inválidos.", detalhes);
    }

    // 400: JSON mal formatado ou valor de enum que não existe (ex.: "tipo": "XYZ")
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErroResposta> tratarJsonInvalido(HttpMessageNotReadableException e) {
        return montarResposta(HttpStatus.BAD_REQUEST, "Corpo da requisição inválido ou mal formatado.", List.of());
    }

    private ResponseEntity<ErroResposta> montarResposta(HttpStatus status, String mensagem, List<String> detalhes) {
        ErroResposta erro = new ErroResposta(status.value(), mensagem, detalhes, LocalDateTime.now());
        return ResponseEntity.status(status).body(erro);
    }
}

package com.senior.infrastructure.web;

import com.senior.application.employee.interfaces.EmployeeResourceNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ResponseStatus;

public final class ApiErrors {
    private ApiErrors() {}

    public static int status(Throwable failure) {
        if (failure instanceof EmployeeResourceNotFoundException) {
            return 404;
        }
        if (failure instanceof DataIntegrityViolationException) {
            return 409;
        }
        if (failure instanceof ErrorResponse response) {
            return response.getStatusCode().value();
        }
        ResponseStatus responseStatus = AnnotatedElementUtils.findMergedAnnotation(
                failure.getClass(), ResponseStatus.class);
        if (responseStatus != null) {
            return responseStatus.code().value();
        }
        return 500;
    }

    public static ApiError forStatus(int status) {
        HttpStatus known = HttpStatus.resolve(status);
        String title = known == null ? "HTTP Error" : known.getReasonPhrase();
        String message = switch (status) {
            case 400 -> "Requisição inválida.";
            case 401 -> "Autenticação necessária.";
            case 403 -> "Acesso negado.";
            case 404 -> "Recurso não encontrado.";
            case 405 -> "Método não permitido.";
            case 406 -> "Formato de resposta não aceito.";
            case 409 -> "Conflito com os dados existentes.";
            case 415 -> "Tipo de conteúdo não suportado.";
            case 422 -> "Não foi possível processar a requisição.";
            case 429 -> "Muitas requisições.";
            case 500 -> "Erro interno do servidor.";
            case 502 -> "Erro de comunicação com serviço externo.";
            case 503 -> "Serviço indisponível.";
            case 504 -> "Tempo de resposta do serviço externo esgotado.";
            default -> "Não foi possível processar a requisição.";
        };
        return new ApiError(status, title, message);
    }
}

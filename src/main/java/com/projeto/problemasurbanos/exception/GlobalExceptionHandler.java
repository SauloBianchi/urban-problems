package com.projeto.problemasurbanos.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException ex) {
        ErrorResponse erro = new ErrorResponse(
                HttpStatus.NOT_FOUND.value(), "Recurso nao encontrado", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(erro);
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusiness(BusinessException ex) {
        ErrorResponse erro = new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(), "Regra de negocio violada", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(erro);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        List<String> detalhes = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .toList();
        ErrorResponse erro = new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(), "Erro de validacao", "Um ou mais campos sao invalidos", detalhes);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(erro);
    }

    // Ex: categoria/prioridade/status com valor fora do enum, ou JSON mal formado
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException ex) {
        ErrorResponse erro = new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(), "Requisicao invalida",
                "Corpo da requisicao ilegivel ou com valor invalido (verifique enums e formato do JSON)");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(erro);
    }

    // Ex: /problemas/categoria/XYZ ou /pessoas/abc -> valor da URL nao converte para o tipo esperado
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        ErrorResponse erro = new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(), "Parametro invalido",
                "Valor invalido para o parametro '" + ex.getName() + "': " + ex.getValue());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(erro);
    }

    @ExceptionHandler(AuthenticationFailedException.class)
    public ResponseEntity<ErrorResponse> handleAuthFailed(AuthenticationFailedException ex) {
        ErrorResponse erro = new ErrorResponse(HttpStatus.UNAUTHORIZED.value(), "Nao autenticado", ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(erro);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        ErrorResponse erro = new ErrorResponse(HttpStatus.FORBIDDEN.value(), "Acesso negado", ex.getMessage());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(erro);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleUploadGrande(MaxUploadSizeExceededException ex) {
        ErrorResponse erro = new ErrorResponse(HttpStatus.BAD_REQUEST.value(), "Arquivo muito grande", "A imagem deve ter no maximo 5 MB.");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(erro);
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ErrorResponse> handleSemArquivo(MissingServletRequestPartException ex) {
        ErrorResponse erro = new ErrorResponse(HttpStatus.BAD_REQUEST.value(), "Requisicao invalida", "Envie o arquivo no campo 'arquivo'.");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(erro);
    }

    // Rota que nao existe (ex: abrir http://localhost:8080/ no navegador) -> 404, nao 500
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResource(NoResourceFoundException ex) {
        ErrorResponse erro = new ErrorResponse(
                HttpStatus.NOT_FOUND.value(), "Rota nao encontrada",
                "Nenhum endpoint corresponde a esta URL. Consulte a lista de rotas no README.");
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(erro);
    }

    // Verbo HTTP errado para a rota (ex: GET em uma rota que so aceita POST) -> 405
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        ErrorResponse erro = new ErrorResponse(
                HttpStatus.METHOD_NOT_ALLOWED.value(), "Metodo nao permitido", ex.getMessage());
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(erro);
    }

    // Duas requisicoes iguais ao mesmo tempo (ex.: duplo clique em "apoiar") batem na restricao de unicidade do banco
    @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleConflito(org.springframework.dao.DataIntegrityViolationException ex) {
        log.warn("Conflito de integridade no banco: {}", ex.getMostSpecificCause().getMessage());
        ErrorResponse erro = new ErrorResponse(
                HttpStatus.CONFLICT.value(), "Conflito", "A operacao ja foi registrada ou conflita com outro registro. Atualize a pagina e tente de novo.");
        return ResponseEntity.status(HttpStatus.CONFLICT).body(erro);
    }

    // Duas pessoas editaram o mesmo registro ao mesmo tempo (controle de concorrencia otimista)
    @ExceptionHandler(org.springframework.dao.OptimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponse> handleEdicaoConcorrente(org.springframework.dao.OptimisticLockingFailureException ex) {
        log.warn("Edicao concorrente detectada: {}", ex.getMessage());
        ErrorResponse erro = new ErrorResponse(
                HttpStatus.CONFLICT.value(), "Conflito", "Este registro foi alterado por outra pessoa agora ha pouco. Recarregue a pagina e tente de novo.");
        return ResponseEntity.status(HttpStatus.CONFLICT).body(erro);
    }

    // O detalhe do erro vai so para o log do servidor; o cliente recebe uma mensagem generica (sem SQL, classes ou caminhos)
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneric(Exception ex) {
        log.error("Erro nao tratado", ex);
        ErrorResponse erro = new ErrorResponse(
                HttpStatus.INTERNAL_SERVER_ERROR.value(), "Erro interno", "Ocorreu um erro inesperado. Tente novamente em instantes.");
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(erro);
    }
}

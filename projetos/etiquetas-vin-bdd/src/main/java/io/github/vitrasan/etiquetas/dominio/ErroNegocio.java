package io.github.vitrasan.etiquetas.dominio;

/** Operação recusada por uma regra. O código é estável; a mensagem é para o usuário. */
public class ErroNegocio extends RuntimeException {

    public enum Codigo {
        VIN_INVALIDO, MODELO_INVALIDO, ANO_INVALIDO, QUANTIDADE_INVALIDA, ETIQUETAS_INVALIDAS, MOTIVO_OBRIGATORIO,
        NAO_AUTENTICADO, SEM_PERMISSAO, VEICULO_NAO_ENCONTRADO, VEICULO_DUPLICADO,
        JA_IMPRESSO, NAO_IMPRESSO, LIMITE_REIMPRESSOES, ESTOQUE_INSUFICIENTE
    }

    private final Codigo codigo;

    ErroNegocio(Codigo codigo, String mensagem) {
        super(mensagem);
        this.codigo = codigo;
    }

    public Codigo codigo() {
        return codigo;
    }
}

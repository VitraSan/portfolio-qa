package io.github.vitrasan.etiquetas.dominio;

import io.github.vitrasan.etiquetas.dominio.ErroNegocio.Codigo;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

/**
 * Regras de impressão de etiquetas, com o estado em memória.
 * Os métodos são sincronizados: conferir "já impresso" e imprimir tem de ser uma operação só, senão dois
 * operadores imprimem o mesmo VIN ao mesmo tempo.
 */
public class SistemaEtiquetas {

    public record Impressao(Vin vin, Fabricante fabricante, Veiculo.Status status, List<Etiqueta> etiquetas, long evento) { }

    public record Reimpressao(Vin vin, int reimpressoes, int restantes, List<Etiqueta> etiquetas, long evento) { }

    public record Liberacao(Vin vin, Veiculo.Status status, long evento) { }

    private static final int LIMITE_REIMPRESSOES = 3;
    private static final int TAMANHO_MINIMO_MOTIVO = 10;
    private static final int PRIMEIRO_ANO_MODELO = 2000;
    private static final List<Integer> TODAS = List.of(1, 2, 3, 4);

    private final Clock relogio;
    private final Map<String, Perfil> usuarios = new HashMap<>();
    private final Map<Vin, Veiculo> veiculos = new HashMap<>();
    private final List<Evento> eventos = new ArrayList<>();
    private int saldoInicial;
    private Estoque.Contagem ultimaContagem;
    /** Eventos até este número são anteriores à última contagem e não entram no consumo. */
    private long eventosJaContados;

    public SistemaEtiquetas(Clock relogio) {
        this.relogio = relogio;
    }

    public synchronized void cadastrarUsuario(String login, Perfil perfil) {
        usuarios.put(login, perfil);
    }

    /** Simula o MES enviando um veículo produzido. */
    public synchronized Veiculo cadastrarVeiculo(String vinLido, String modelo, Integer anoModelo) {
        Vin vin = new Vin(vinLido);
        exigir(!veiculos.containsKey(vin), Codigo.VEICULO_DUPLICADO, "VIN %s já cadastrado".formatted(vin));
        exigir(modelo != null && !modelo.isBlank(), Codigo.MODELO_INVALIDO, "Modelo obrigatório");
        int ultimoAno = LocalDate.now(relogio).getYear() + 1;
        exigir(anoModelo != null && anoModelo >= PRIMEIRO_ANO_MODELO && anoModelo <= ultimoAno, Codigo.ANO_INVALIDO,
                "Ano modelo deve estar entre %d e %d".formatted(PRIMEIRO_ANO_MODELO, ultimoAno));
        return guardar(new Veiculo(vin, modelo.strip(), anoModelo, vin.fabricante(), Veiculo.Status.PENDENTE, 0));
    }

    public synchronized Impressao imprimir(String vin, String usuario) {
        autenticar(usuario);
        Veiculo v = consultarVeiculo(vin);
        exigir(v.status() != Veiculo.Status.IMPRESSO, Codigo.JA_IMPRESSO,
                "VIN %s já teve as etiquetas impressas. Use a reimpressão.".formatted(v.vin()));
        exigirEstoque(Etiqueta.POR_VEICULO);

        Veiculo impresso = guardar(v.com(Veiculo.Status.IMPRESSO));
        List<Etiqueta> etiquetas = gerar(impresso, TODAS);
        Evento e = registrar(Evento.Tipo.IMPRESSAO, impresso, usuario, etiquetas.size(), null);
        return new Impressao(impresso.vin(), impresso.fabricante(), impresso.status(), etiquetas, e.seq());
    }

    /** @param numeros quais das 4 etiquetas; nulo = todas */
    public synchronized Reimpressao reimprimir(String vin, String usuario, String motivo, List<Integer> numeros) {
        exigirPerfil(usuario, Perfil.ADMIN);
        exigirMotivo(motivo);
        Veiculo v = consultarVeiculo(vin);
        exigirImpresso(v);
        exigir(v.reimpressoes() < LIMITE_REIMPRESSOES, Codigo.LIMITE_REIMPRESSOES,
                "Limite de %d reimpressões por VIN atingido".formatted(LIMITE_REIMPRESSOES));
        List<Integer> lista = validarNumeros(numeros == null ? TODAS : numeros);
        exigirEstoque(lista.size());

        Veiculo reimpresso = guardar(v.comMaisUmaReimpressao());
        List<Etiqueta> etiquetas = gerar(reimpresso, lista);
        Evento e = registrar(Evento.Tipo.REIMPRESSAO, reimpresso, usuario, etiquetas.size(), motivo.strip());
        int feitas = reimpresso.reimpressoes();
        return new Reimpressao(reimpresso.vin(), feitas, LIMITE_REIMPRESSOES - feitas, etiquetas, e.seq());
    }

    /** Libera o VIN para ser impresso de novo pelo fluxo normal (ex.: veículo voltou para retrabalho). */
    public synchronized Liberacao liberar(String vin, String usuario, String motivo) {
        exigirPerfil(usuario, Perfil.ESTOQUE);
        exigirMotivo(motivo);
        Veiculo v = consultarVeiculo(vin);
        exigirImpresso(v);
        Veiculo liberado = guardar(v.com(Veiculo.Status.LIBERADO));
        Evento e = registrar(Evento.Tipo.LIBERACAO, liberado, usuario, 0, motivo.strip());
        return new Liberacao(liberado.vin(), liberado.status(), e.seq());
    }

    /** Contagem física: define o novo saldo inicial. O consumo passa a contar a partir daqui. */
    public synchronized Estoque registrarContagem(BigDecimal quantidade, String usuario) {
        exigirPerfil(usuario, Perfil.ESTOQUE);
        saldoInicial = inteiroNaoNegativo(quantidade);
        ultimaContagem = new Estoque.Contagem(relogio.instant(), usuario);
        eventosJaContados = eventos.size();
        return estoque();
    }

    public synchronized Estoque estoque() {
        Map<Fabricante, Integer> consumo = new EnumMap<>(Map.of(Fabricante.ALFA, 0, Fabricante.BETA, 0));
        eventos.stream().filter(e -> e.seq() > eventosJaContados)
                .forEach(e -> consumo.merge(e.fabricante(), e.quantidade(), Integer::sum));
        return Estoque.calcular(saldoInicial, consumo, ultimaContagem);
    }

    public synchronized Veiculo consultarVeiculo(String vinLido) {
        Vin vin = new Vin(vinLido);
        exigir(veiculos.containsKey(vin), Codigo.VEICULO_NAO_ENCONTRADO, "VIN %s não encontrado no MES".formatted(vin));
        return veiculos.get(vin);
    }

    public synchronized List<Evento> historico(String vin) {
        Vin procurado = consultarVeiculo(vin).vin();
        return eventos.stream().filter(e -> e.vin().equals(procurado)).toList();
    }

    private Veiculo guardar(Veiculo v) {
        veiculos.put(v.vin(), v);
        return v;
    }

    private Evento registrar(Evento.Tipo tipo, Veiculo v, String usuario, int quantidade, String motivo) {
        Evento e = new Evento(eventos.size() + 1L, tipo, v.vin(), v.fabricante(), usuario, quantidade, motivo, relogio.instant());
        eventos.add(e);
        return e;
    }

    private static List<Etiqueta> gerar(Veiculo v, List<Integer> numeros) {
        return numeros.stream().map(n -> Etiqueta.de(v, n)).toList();
    }

    private Perfil autenticar(String usuario) {
        exigir(usuario != null && usuarios.containsKey(usuario), Codigo.NAO_AUTENTICADO, "Usuário não identificado");
        return usuarios.get(usuario);
    }

    private void exigirPerfil(String usuario, Perfil perfil) {
        exigir(autenticar(usuario) == perfil, Codigo.SEM_PERMISSAO, "Ação exige perfil " + perfil);
    }

    private void exigirEstoque(int necessario) {
        int saldo = estoque().saldo();
        exigir(saldo >= necessario, Codigo.ESTOQUE_INSUFICIENTE,
                "Estoque insuficiente: saldo %d, necessário %d".formatted(saldo, necessario));
    }

    private static void exigirImpresso(Veiculo v) {
        exigir(v.status() == Veiculo.Status.IMPRESSO, Codigo.NAO_IMPRESSO,
                "VIN %s não está com etiquetas impressas".formatted(v.vin()));
    }

    private static void exigirMotivo(String motivo) {
        exigir(motivo != null && motivo.strip().length() >= TAMANHO_MINIMO_MOTIVO, Codigo.MOTIVO_OBRIGATORIO,
                "Motivo obrigatório com pelo menos %d caracteres".formatted(TAMANHO_MINIMO_MOTIVO));
    }

    private static List<Integer> validarNumeros(List<Integer> numeros) {
        boolean validos = !numeros.isEmpty()
                && numeros.stream().allMatch(n -> n != null && TODAS.contains(n))
                && new HashSet<>(numeros).size() == numeros.size();
        exigir(validos, Codigo.ETIQUETAS_INVALIDAS, "Informe ao menos uma etiqueta, de 1 a 4, sem repetição");
        return numeros.stream().sorted().toList();
    }

    private static int inteiroNaoNegativo(BigDecimal quantidade) {
        try {
            int n = quantidade == null ? -1 : quantidade.intValueExact();
            exigir(n >= 0, Codigo.QUANTIDADE_INVALIDA, "Quantidade deve ser um inteiro maior ou igual a zero");
            return n;
        } catch (ArithmeticException e) {
            throw new ErroNegocio(Codigo.QUANTIDADE_INVALIDA, "Quantidade deve ser um inteiro maior ou igual a zero");
        }
    }

    private static void exigir(boolean condicao, Codigo codigo, String mensagem) {
        if (!condicao) {
            throw new ErroNegocio(codigo, mensagem);
        }
    }
}

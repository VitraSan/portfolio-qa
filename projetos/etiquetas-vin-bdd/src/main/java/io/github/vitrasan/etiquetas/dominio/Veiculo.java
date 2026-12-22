package io.github.vitrasan.etiquetas.dominio;

public record Veiculo(Vin vin, String modelo, int anoModelo, Fabricante fabricante, Status status, int reimpressoes) {

    public enum Status { PENDENTE, IMPRESSO, LIBERADO }

    Veiculo com(Status novo) {
        return new Veiculo(vin, modelo, anoModelo, fabricante, novo, reimpressoes);
    }

    Veiculo comMaisUmaReimpressao() {
        return new Veiculo(vin, modelo, anoModelo, fabricante, status, reimpressoes + 1);
    }
}

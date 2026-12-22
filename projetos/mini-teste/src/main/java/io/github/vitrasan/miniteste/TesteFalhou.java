package io.github.vitrasan.miniteste;

/** A verificação não bateu. Diferente de qualquer outro erro, que indica teste quebrado. */
public class TesteFalhou extends AssertionError {

    public TesteFalhou(String mensagem) {
        super(mensagem);
    }
}

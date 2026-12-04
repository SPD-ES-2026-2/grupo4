package br.ufg.inf.ordemsync.desktop;

/**
 * Classe auxiliar de inicializacao para execucao do JavaFX a partir de IDEs ou JARs sem module-path.
 */
public final class InicializadorDesktop {

    private InicializadorDesktop() {
    }

    /**
     * Encaminha a execucao para {@link MainApp#main(String[])}.
     *
     * @param args argumentos de linha de comando
     */
    public static void main(String[] args) {
        MainApp.main(args);
    }
}

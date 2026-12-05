package br.ufg.inf.ordemsync.api.config;

import br.ufg.inf.ordemsync.api.modelo.CampoTemplate;
import br.ufg.inf.ordemsync.api.modelo.TemplateCategoriaDocumento;
import br.ufg.inf.ordemsync.api.repositorio.TemplateCategoriaMongoRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Inicializador idempotente que garante a existencia dos 4 templates padrao de categorias
 * na colecao {@code templates_categoria} do MongoDB durante a subida da {@code os-api}.
 */
@Component
public class InicializadorTemplatesCategoria implements CommandLineRunner {

    private final TemplateCategoriaMongoRepository repositorio;

    /**
     * Inicializa o componente com o repositorio MongoDB de templates de categoria.
     *
     * @param repositorio repositorio ODM da colecao {@code templates_categoria}
     */
    public InicializadorTemplatesCategoria(TemplateCategoriaMongoRepository repositorio) {
        this.repositorio = repositorio;
    }

    /**
     * Executa o provisionamento idempotente dos 4 templates iniciais:
     * {@code ELETRONICO}, {@code VEICULO}, {@code PREDIAL_CLIMATIZACAO} e {@code SERVICO_GERAL}.
     *
     * @param args argumentos de linha de comando da aplicacao
     */
    @Override
    public void run(String... args) {
        List<TemplateCategoriaDocumento> padroes = construirTemplatesPadrao();
        for (TemplateCategoriaDocumento template : padroes) {
            if (!repositorio.existsByCodigoCategoria(template.getCodigoCategoria())) {
                repositorio.save(template);
            }
        }
    }

    /**
     * Constroi a definicao dos 4 templates iniciais suportados nativamente pelo OrdemSync.
     *
     * @return lista imutavel com os 4 templates padrao
     */
    public List<TemplateCategoriaDocumento> construirTemplatesPadrao() {
        TemplateCategoriaDocumento eletronico = new TemplateCategoriaDocumento(
                "ELETRONICO",
                "Eletronicos e Informatica",
                "Checklist e ficha tecnica para notebooks, desktops, servidores, smartphones e eletronica embarcada.",
                true,
                List.of(
                        "Conferir estado fisico da carcaca, tela e dobradicas",
                        "Testar fonte de alimentacao e circuito de carga",
                        "Validar lacres de garantia e acessorios entregues",
                        "Confirmar integridade de backup antes de intervencoes em armazenamento"),
                List.of(
                        new CampoTemplate("numeroSerie", "Numero de Serie", "", true),
                        new CampoTemplate("processador", "Processador", "", false),
                        new CampoTemplate("memoriaRam", "Memoria RAM", "GB", false),
                        new CampoTemplate("armazenamento", "Armazenamento", "GB", false),
                        new CampoTemplate("sistemaOperacional", "Sistema Operacional", "", false),
                        new CampoTemplate("voltagem", "Voltagem", "V", false)));

        TemplateCategoriaDocumento veiculo = new TemplateCategoriaDocumento(
                "VEICULO",
                "Veiculos e Frotas",
                "Checklist de recepcao automotiva e parametros de identificacao para manutencao preventiva e corretiva.",
                true,
                List.of(
                        "Registrar quilometragem do hodometro e nivel de combustivel",
                        "Inspecionar lataria, vidros, farois e pneus na entrada",
                        "Verificar luzes de advertencia no painel e scanner OBD-II",
                        "Conferir estepe, macaco e itens obrigatorios de seguranca"),
                List.of(
                        new CampoTemplate("placa", "Placa", "", true),
                        new CampoTemplate("chassi", "Chassi (VIN)", "", true),
                        new CampoTemplate("anoFabricacao", "Ano de Fabricacao", "", false),
                        new CampoTemplate("quilometragem", "Quilometragem", "km", true),
                        new CampoTemplate("combustivel", "Combustivel", "", false),
                        new CampoTemplate("cor", "Cor", "", false)));

        TemplateCategoriaDocumento predialClimatizacao = new TemplateCategoriaDocumento(
                "PREDIAL_CLIMATIZACAO",
                "Predial e Climatizacao",
                "Checklist para sistemas de ar-condicionado, refrigeracao comercial e manutencao eletrica/hidraulica predial.",
                true,
                List.of(
                        "Medir tensao de alimentacao e corrente nominal do compressor",
                        "Inspecionar limpeza de filtros, serpentinas e bandeja de dreno",
                        "Verificar pressao de gas refrigerante e vazamentos nas tubulacoes",
                        "Validar isolacao termica, disjuntores e aterramento eletrico"),
                List.of(
                        new CampoTemplate("capacidadeBtu", "Capacidade Termica", "BTU/h", true),
                        new CampoTemplate("tensaoEletrica", "Tensao Eletrica", "V", true),
                        new CampoTemplate("tipoGasRefrigerante", "Gas Refrigerante", "", false),
                        new CampoTemplate("localInstalacao", "Local de Instalacao", "", true),
                        new CampoTemplate("ambiente", "Ambiente Atendido", "", false),
                        new CampoTemplate("pressaoTrabalho", "Pressao de Trabalho", "PSI", false)));

        TemplateCategoriaDocumento servicoGeral = new TemplateCategoriaDocumento(
                "SERVICO_GERAL",
                "Servicos Gerais (Atributos Dinamicos)",
                "Template flexivel baseado no Attribute Pattern para ativos customizados com pares chave/valor/unidade.",
                true,
                List.of(
                        "Documentar condicao inicial do ativo com descricao objetiva",
                        "Registrar medicoes especificas na ficha de atributos dinamicos",
                        "Validar requisitos de seguranca e isolamento antes do servico",
                        "Confirmar teste funcional final com o solicitante"),
                List.of(
                        new CampoTemplate("potencia", "Potencia Nominal", "W", false),
                        new CampoTemplate("pressao", "Pressao Operacional", "bar", false),
                        new CampoTemplate("temperatura", "Temperatura de Operacao", "C", false)));

        return List.of(eletronico, veiculo, predialClimatizacao, servicoGeral);
    }
}

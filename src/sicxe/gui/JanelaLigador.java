package sicxe.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import sicxe.carregador.EscritorObjeto;
import sicxe.carregador.ModuloObjeto;
import sicxe.ligador.ErroLigacao;
import sicxe.ligador.LeitorModulos;
import sicxe.ligador.Ligador;
import sicxe.ligador.LigadorConsole;
import sicxe.maquina.ErroExecucao;
import sicxe.maquina.Palavra;
import sicxe.montador.Montador;

// Janela do ligador (Etapa 4). A esquerda, os modulos (.asm ou .obj) na
// ordem em que vao ficar na memoria. A direita, em abas: o mapa de carga (a
// tabela de simbolos globais), o programa ligado e o programa objeto de cada
// modulo. Embaixo, as mensagens.
//
// "Ligar" liga os modulos a partir do endereco do campo "Carga em": e o
// carregador-ligador dos slides, e o mapa de carga ja sai com os enderecos
// de verdade (com 4000 e os tres programas do Beck, igual a secao 3.2.3).
// "Carregar no simulador" grava o programa ligado na pasta temporaria e
// chama o carregarArquivo da JanelaPrincipal com o endereco do campo. O
// programa ligado continua relocavel: mudar o campo depois de ligar e
// carregar em outro lugar tambem funciona (o relocador aplica os M).

public class JanelaLigador extends JFrame {

    private static final Color COR_ERRO = new Color(215, 40, 40);
    private static final Color COR_OK = new Color(30, 130, 60);

    private final JanelaPrincipal simulador;

    private final DefaultListModel<File> arquivos = new DefaultListModel<>();
    private final JList<File> listaModulos = new JList<>(arquivos);
    private final JTextField campoEndereco = new JTextField("4000", 6);
    private final JTextArea mapaDeCarga = new JTextArea();
    private final JTextArea programaLigado = new JTextArea();
    private final JTextArea objetosDosModulos = new JTextArea();
    private final JTextArea mensagens = new JTextArea(4, 40);
    private final JTabbedPane abas = new JTabbedPane();
    private final JButton botaoCarregar = new JButton("Carregar no simulador");

    private Ligador.Resultado resultado;            // a ultima ligacao sem erro
    private File pasta = new File("testes/ligador");

    public JanelaLigador(JanelaPrincipal simulador) {
        super("Ligador SIC/XE");
        this.simulador = simulador;
        montarInterface();
    }

    private void montarInterface() {
        setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);   // fechar so esconde
        setSize(1150, 650);
        setLocationRelativeTo(null);

        Font mono = new Font(Font.MONOSPACED, Font.PLAIN, 13);
        for (JTextArea area : new JTextArea[] { mapaDeCarga, programaLigado, objetosDosModulos, mensagens }) {
            area.setFont(mono);
            area.setEditable(false);
        }
        listaModulos.setFont(mono);
        listaModulos.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice,
                                                          boolean selecionado, boolean foco) {
                return super.getListCellRendererComponent(lista, (indice + 1) + ". " + ((File) valor).getName(),
                        indice, selecionado, foco);
            }
        });

        JButton botaoAdicionar = new JButton("Adicionar modulos");
        JButton botaoRemover = new JButton("Remover");
        JButton botaoSubir = new JButton("Subir");
        JButton botaoDescer = new JButton("Descer");
        JButton botaoLigar = new JButton("Ligar");
        botaoAdicionar.addActionListener(e -> adicionar());
        botaoRemover.addActionListener(e -> remover());
        botaoSubir.addActionListener(e -> mover(-1));
        botaoDescer.addActionListener(e -> mover(1));
        botaoLigar.addActionListener(e -> ligar());
        botaoCarregar.addActionListener(e -> carregarNoSimulador());
        botaoCarregar.setEnabled(false);

        JPanel barra = new JPanel();
        barra.add(botaoAdicionar);
        barra.add(botaoRemover);
        barra.add(botaoSubir);
        barra.add(botaoDescer);
        barra.add(new JLabel("   Carga em:"));
        barra.add(campoEndereco);
        barra.add(botaoLigar);
        barra.add(botaoCarregar);

        JScrollPane rolagemLista = new JScrollPane(listaModulos);
        rolagemLista.setBorder(BorderFactory.createTitledBorder("Modulos (na ordem da memoria)"));
        rolagemLista.setPreferredSize(new Dimension(260, 0));

        abas.addTab("Mapa de carga", new JScrollPane(mapaDeCarga));
        abas.addTab("Programa ligado", new JScrollPane(programaLigado));
        abas.addTab("Objeto dos modulos", new JScrollPane(objetosDosModulos));

        JSplitPane divisor = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, rolagemLista, abas);
        divisor.setResizeWeight(0.25);

        JScrollPane rolagemMensagens = new JScrollPane(mensagens);
        rolagemMensagens.setBorder(BorderFactory.createTitledBorder("Mensagens"));

        setLayout(new BorderLayout());
        add(barra, BorderLayout.NORTH);
        add(divisor, BorderLayout.CENTER);
        add(rolagemMensagens, BorderLayout.SOUTH);
        mostrarMensagem("Adicione os modulos (.asm ou .obj) na ordem em que vao ficar na memoria e clique em Ligar.",
                Color.BLACK);
    }

    private void adicionar() {
        JFileChooser selecionador = new JFileChooser(pasta);
        selecionador.setMultiSelectionEnabled(true);
        if (selecionador.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        for (File arquivo : selecionador.getSelectedFiles()) {
            arquivos.addElement(arquivo);
            pasta = arquivo.getParentFile();
        }
        invalidar();
    }

    private void remover() {
        int k = listaModulos.getSelectedIndex();
        if (k >= 0) {
            arquivos.remove(k);
            invalidar();
        }
    }

    // A ordem importa: o primeiro modulo fica no endereco de carga, o segundo
    // logo depois dele, e assim por diante (Passagem 1 do ligador).
    private void mover(int sentido) {
        int k = listaModulos.getSelectedIndex();
        int destino = k + sentido;
        if (k < 0 || destino < 0 || destino >= arquivos.size()) {
            return;
        }
        File arquivo = arquivos.remove(k);
        arquivos.add(destino, arquivo);
        listaModulos.setSelectedIndex(destino);
        invalidar();
    }

    // Qualquer mudanca na lista vale uma ligacao nova.
    private void invalidar() {
        resultado = null;
        botaoCarregar.setEnabled(false);
    }

    private void ligar() {
        invalidar();
        if (arquivos.isEmpty()) {
            mostrarMensagem("Adicione pelo menos um modulo.", COR_ERRO);
            return;
        }
        int endereco;
        List<ModuloObjeto> modulos;
        try {
            endereco = enderecoDoCampo();
            modulos = LeitorModulos.lerTodos(new ArrayList<>(Collections.list(arquivos.elements())));
        } catch (ErroLigacao | ErroExecucao e) {
            mostrarMensagem(e.getMessage(), COR_ERRO);
            return;
        }

        StringBuilder objetos = new StringBuilder();
        for (ModuloObjeto m : modulos) {
            objetos.append("--- ").append(m.nome).append('\n').append(EscritorObjeto.escrever(m)).append('\n');
        }
        objetosDosModulos.setText(objetos.toString());
        objetosDosModulos.setCaretPosition(0);

        Ligador.Resultado r = new Ligador().ligar(modulos, endereco);
        mapaDeCarga.setText(r.tsg.mapaDeCarga());
        mapaDeCarga.setCaretPosition(0);
        abas.setSelectedIndex(0);
        if (r.temErros()) {
            programaLigado.setText("");
            mostrarMensagem(r.erros.size() + " erro(s). O programa ligado nao foi gerado.\n"
                    + String.join("\n", r.erros), COR_ERRO);
            return;
        }
        resultado = r;
        programaLigado.setText(r.programaObjeto);
        programaLigado.setCaretPosition(0);
        botaoCarregar.setEnabled(true);
        mostrarMensagem("Ligado sem erros: " + modulos.size() + " modulo(s), de " + Palavra.hex(r.ligado.inicio, 6)
                + " a " + Palavra.hex(r.ligado.fim() - 1, 6) + " (" + r.ligado.tamanho + " bytes), "
                + r.ligado.modificacoes.size() + " registro(s) M para a carga, execucao em "
                + Palavra.hex(r.ligado.execucao, 6) + ".", COR_OK);
    }

    private void carregarNoSimulador() {
        File objeto = new File(System.getProperty("java.io.tmpdir"), LigadorConsole.ARQUIVO_LIGADO);
        try {
            int endereco = enderecoDoCampo();
            Montador.gravar(objeto, resultado.programaObjeto);
            simulador.carregarArquivo(objeto, endereco);
            simulador.toFront();
        } catch (ErroExecucao e) {
            mostrarMensagem(e.getMessage(), COR_ERRO);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Erro ao gravar o programa ligado",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private int enderecoDoCampo() {
        String texto = campoEndereco.getText().trim();
        try {
            return Integer.parseInt(texto, 16);
        } catch (NumberFormatException e) {
            throw new ErroExecucao("endereco de carga invalido: '" + texto + "' (use hexadecimal, ex.: 4000)");
        }
    }

    private void mostrarMensagem(String texto, Color cor) {
        mensagens.setForeground(cor);
        mensagens.setText(texto);
        mensagens.setCaretPosition(0);
    }
}

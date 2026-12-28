package com.techdesk.techdesk.chamados.service;

import com.fasterxml.jackson.annotation.JacksonInject;
import com.techdesk.techdesk.categorias.entity.Categoria;
import com.techdesk.techdesk.categorias.exception.CategoriaNaoEncontradaException;
import com.techdesk.techdesk.categorias.repository.CategoriaRepository;
import com.techdesk.techdesk.chamados.dto.ChamadoPatchRequestDto;
import com.techdesk.techdesk.chamados.dto.ChamadoRequestDTO;
import com.techdesk.techdesk.chamados.dto.ChamadoResponseDTO;
import com.techdesk.techdesk.chamados.entity.Chamado;
import com.techdesk.techdesk.chamados.entity.StatusChamado;
import com.techdesk.techdesk.chamados.exception.ChamadoNaoEncontradoException;
import com.techdesk.techdesk.chamados.exception.StatusChamadoNaoExisteException;
import com.techdesk.techdesk.chamados.repository.ChamadoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class ChamadoServiceTest {

    @InjectMocks
    private ChamadoService chamadoService;

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private ChamadoRepository chamadoRepository;


    @Test
    @DisplayName("Deve Criar um Chamado")
    void deveCriarUmChamado() {

        Categoria categoria = new Categoria(1L, "hardware", null);

        ChamadoRequestDTO chamadoRequestDTO = new ChamadoRequestDTO("Impressora nao liga", "não consigo ligar a impressora", 1L);

        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoria));
        //"Quando save() for chamado, devolva o próprio objeto Chamado que recebeu."
        when(chamadoRepository.save(any(Chamado.class))).thenAnswer(inv -> inv.getArgument(0));

        ChamadoResponseDTO chamadoCriado = chamadoService.criar(chamadoRequestDTO);

        assertThat(chamadoCriado).isNotNull();
        assertThat(chamadoCriado.titulo()).isEqualTo(chamadoRequestDTO.titulo());
        assertThat(chamadoCriado.descricao()).isEqualTo(chamadoRequestDTO.descricao());
        assertThat(chamadoCriado.categoriaNome()).isEqualTo(categoria.getNome());
        assertThat(chamadoCriado.status()).isEqualTo(StatusChamado.ABERTO);
        assertThat(chamadoCriado.dataAbertura()).isNotNull();

        verify(categoriaRepository, times(1)).findById(1L);
        verify(chamadoRepository, times(1)).save(any(Chamado.class));


    }

    @Test
    @DisplayName("Deve lançar exceção quando categoria não existir")
    void deveLancarExcecaoQuandoCategoriaNaoExistir() {

        ChamadoRequestDTO chamadoRequestDTO = new ChamadoRequestDTO("Impressora nao liga", "não consigo ligar a impressora", 1L);

        when(categoriaRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> chamadoService.criar(chamadoRequestDTO)).isInstanceOf(CategoriaNaoEncontradaException.class);

        verify(categoriaRepository).findById(1L);
        verify(chamadoRepository, never()).save(any(Chamado.class));

    }

    @Test
    @DisplayName("Deve Criar Chamados Em Lote")
    void deveCriarChamadosEmLote() {


        Categoria categoriaSoftware = new Categoria(1L, "Software", null);
        Categoria categoriaHardware = new Categoria(2L, "hardware", null);

        ChamadoRequestDTO chamadoSoftware = new ChamadoRequestDTO("Programa não abre", "Não acho o icone do programa", categoriaSoftware.getId());
        ChamadoRequestDTO chamadoHardware = new ChamadoRequestDTO("Computador não liga", "não consigo ligar a computador", categoriaHardware.getId());

        List<ChamadoRequestDTO> dtos = List.of(chamadoSoftware, chamadoHardware);

        when(categoriaRepository.findById(1L))
                .thenReturn(Optional.of(categoriaSoftware));
        when(categoriaRepository.findById(2L))
                .thenReturn(Optional.of(categoriaHardware));

        when(chamadoRepository.saveAll(anyList()))
                .thenAnswer(inv -> inv.getArgument(0));

        List<ChamadoResponseDTO> chamadosCriadosDTOS = chamadoService.criarEmLote(dtos);

        assertThat(chamadosCriadosDTOS).isNotNull();
        assertThat(chamadosCriadosDTOS.size()).isEqualTo(2);

        assertThat(chamadosCriadosDTOS.getFirst().titulo())
                .isEqualTo(chamadoSoftware.titulo());
        assertThat(chamadosCriadosDTOS.getFirst().descricao())
                .isEqualTo(chamadoSoftware.descricao());
        assertThat(chamadosCriadosDTOS.getFirst().categoriaNome())
                .isEqualTo(categoriaSoftware.getNome());
        assertThat(chamadosCriadosDTOS.getFirst().status())
                .isEqualTo(StatusChamado.ABERTO);
        assertThat(chamadosCriadosDTOS.getFirst().dataAbertura())
                .isNotNull();

        assertThat(chamadosCriadosDTOS.get(1).titulo())
                .isEqualTo(chamadoHardware.titulo());
        assertThat(chamadosCriadosDTOS.get(1).descricao())
                .isEqualTo(chamadoHardware.descricao());
        assertThat(chamadosCriadosDTOS.get(1).categoriaNome())
                .isEqualTo(categoriaHardware.getNome());
        assertThat(chamadosCriadosDTOS.get(1).status())
                .isEqualTo(StatusChamado.ABERTO);
        assertThat(chamadosCriadosDTOS.get(1).dataAbertura())
                .isNotNull();

        verify(categoriaRepository, times(1)).findById(1L);
        verify(categoriaRepository, times(1)).findById(2L);
        verify(chamadoRepository).saveAll(anyList());

    }

    @Test
    @DisplayName("Nao Deve Salvar Nenhum Chamado Quando Uma Categoria Nao Existir")
    void naoDeveSalvarNenhumChamadoQuandoUmaDasCategoriasNaoExistir() {

        Categoria categoriaSoftware = new Categoria(1L, "Software", null);

        ChamadoRequestDTO chamadoSoftware = new ChamadoRequestDTO("Programa não abre", "Não acho o icone do programa", categoriaSoftware.getId());
        ChamadoRequestDTO chamadoNaoExiste = new ChamadoRequestDTO("Computador não liga", "não consigo ligar a computador", 2L); // catID 2L nao existe

        List<ChamadoRequestDTO> dtos = List.of(chamadoSoftware, chamadoNaoExiste);

        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoriaSoftware));
        when(categoriaRepository.findById(2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> chamadoService.criarEmLote(dtos)).isInstanceOf(CategoriaNaoEncontradaException.class);

        verify(categoriaRepository).findById(chamadoSoftware.categoriaId());
        verify(categoriaRepository).findById(2L);
        verify(chamadoRepository, never()).saveAll(anyList());

    }

    @Test
    @DisplayName("Deve Lancar Uma Categoria Nao Encontrada Exception")
    void deveLancarUmaCategoriaNaoEncontradaException() {

        List<ChamadoRequestDTO> dtos = new ArrayList<>();

        ChamadoRequestDTO chamadoSoftware =
                new ChamadoRequestDTO(
                        "Programa não abre",
                        "Não acho o icone do programa",
                        1L);

        dtos.add(chamadoSoftware);

        when(categoriaRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                chamadoService.criarEmLote(dtos))
                .isInstanceOf(CategoriaNaoEncontradaException.class);

        verify(categoriaRepository).findById(1L);
        verify(chamadoRepository, never()).saveAll(anyList());

    }

    @Test
    @DisplayName("Deve Retornar Uma Lista De Chamados")
    void deveRetornarUmaListaDeChamados() {

        Categoria categoriaSoftware = new Categoria(1L, "Software", null);
        Categoria categoriaHardware = new Categoria(2L, "hardware", null);


        Chamado chamadoSoftware = new Chamado(1L, "Programa não abre", "Não acho o icone do programa", categoriaSoftware);
        Chamado chamadoHardware = new Chamado(2L, "Computador não liga", "não consigo ligar a computador", categoriaHardware);

        List<Chamado> chamados = List.of(chamadoSoftware, chamadoHardware);

        when(chamadoRepository.findAll()).thenReturn(chamados);

        List<ChamadoResponseDTO> chamadoResponseDTOS = chamadoService.listarTodos();

        assertThat(chamadoResponseDTOS).isNotNull();
        assertThat(chamadoResponseDTOS).hasSize(2);
        assertThat(chamadoResponseDTOS.getFirst().titulo()).isEqualTo(chamadoSoftware.getTitulo());
        assertThat(chamadoResponseDTOS.getFirst().descricao()).isEqualTo(chamadoSoftware.getDescricao());
        assertThat(chamadoResponseDTOS.getFirst().categoriaNome()).isEqualTo(chamadoSoftware.getCategoria().getNome());

        assertThat(chamadoResponseDTOS.get(1).titulo()).isEqualTo(chamadoHardware.getTitulo());
        assertThat(chamadoResponseDTOS.get(1).descricao()).isEqualTo(chamadoHardware.getDescricao());
        assertThat(chamadoResponseDTOS.get(1).categoriaNome()).isEqualTo(chamadoHardware.getCategoria().getNome());

        verify(chamadoRepository, times(1)).findAll();

    }


    @Test
    @DisplayName("Deve Buscar Chamado Por Id")
    void deveBuscarChamadoPorId() {

        Categoria categoriaSoftware = new Categoria(1L, "Software", null);
        Chamado chamadoExistente = new Chamado(1L, "Sistema não abre", "Não consigo abrir o sistema", categoriaSoftware);

        when(chamadoRepository.findById(chamadoExistente.getId())).thenReturn(Optional.of(chamadoExistente));

        ChamadoResponseDTO chamadoResponseDTO = chamadoService.buscarPorId(1L);

        assertThat(chamadoResponseDTO).isNotNull();
        assertThat(chamadoResponseDTO)
                .extracting("id", "titulo", "descricao", "categoriaNome")
                .containsExactly(chamadoExistente.getId(), chamadoExistente.getTitulo(), chamadoExistente.getDescricao(), chamadoExistente.getCategoria().getNome());

        verify(chamadoRepository).findById(chamadoExistente.getId());

    }

    @Test
    @DisplayName("Deve Lancar Uma Exception Quando Não Encontrar Chamado")
    void deveLancarUmaExceptionQuandoNaoEncontrarChamado() {

        when(chamadoRepository.findById(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> chamadoService.buscarPorId(1L)).isInstanceOf(ChamadoNaoEncontradoException.class);

        verify(chamadoRepository).findById(1L);
    }

    @Test
    @DisplayName("Deve Atualizar o Status Do Chamado Para Fechado")
    void deveAtualizarStatusDoChamadoParaFechado() {

        StatusChamado statusVelho = StatusChamado.ABERTO;
        StatusChamado statusNovo = StatusChamado.FECHADO;
        Categoria categoriaSoftware = new Categoria(1L, "Software", null);

        Chamado chamado = new Chamado(
                1L,
                "Sistema nao abre",
                "nao consigo abrir sistema",
                statusVelho,
                null,
                null,
                categoriaSoftware);


        when(chamadoRepository.findById(1L)).thenReturn(Optional.of(chamado));
        when(chamadoRepository.save(any())).thenAnswer(i -> i.getArgument(0));


        ChamadoResponseDTO chamadoResponseDTO = chamadoService.atualizarStatus(1L, statusNovo);

        assertThat(chamadoResponseDTO).isNotNull();
        assertThat(chamadoResponseDTO.id()).isEqualTo(chamado.getId());
        assertThat(chamadoResponseDTO.titulo()).isEqualTo(chamado.getTitulo());
        assertThat(chamadoResponseDTO.descricao()).isEqualTo(chamado.getDescricao());
        assertThat(chamadoResponseDTO.categoriaNome()).isEqualTo(chamado.getCategoria().getNome());

        assertThat(chamadoResponseDTO.status()).isEqualTo(statusNovo);
        assertThat(chamado.getDataFechamento()).isNotNull(); // NOVO STATUS É DE FECHAMENTO, ENTÃO PELA LOGICA DEVE ALTERAR A DATA DE FECHAMENTO

        verify(chamadoRepository).findById(1L);
        verify(chamadoRepository).save(chamado);

    }

    @Test
    @DisplayName("Deve lançar exceção quando chamado não existir")
    void deveLancarExcecaoQuandoChamadoNaoExistir() {

        StatusChamado statusNovo = StatusChamado.FECHADO;
        when(chamadoRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> chamadoService.atualizarStatus(1L, statusNovo)).isInstanceOf(ChamadoNaoEncontradoException.class);
        verify(chamadoRepository).findById(1L);
        verify(chamadoRepository, never()).save(any());

    }

    @Test
    @DisplayName("Deve Excluir Um Chamado")
    void deveExcluirUmaChamado() {

        when(chamadoRepository.existsById(1L)).thenReturn(true);
        chamadoService.excluir(1L);
        verify(chamadoRepository).deleteById(1L);

    }

    @Test
    @DisplayName("Deve Lancar Uma Exception Quando Chamado Nao Encontrado")
    void deveLancarUmaChamadoNaoEncontrado() {

        when(chamadoRepository.existsById(1L)).thenReturn(false);
        assertThatThrownBy(() -> chamadoService.excluir(1L)).isInstanceOf(ChamadoNaoEncontradoException.class);

        verify(chamadoRepository, never()).deleteById(1L);
    }

    @Test
    @DisplayName("Deve Atualizar Todos Os Campos Do Chamado")
    void deveAtualizarTodosOsCamposDoChamado() throws Throwable {

        Categoria categoriaHardware = new Categoria(2L, "Hardware", null);
        Chamado chamado = criarChamadoAberto();
        ChamadoPatchRequestDto patch = new ChamadoPatchRequestDto("Novo titulo", "Nova descricao", "EM_ANDAMENTO", "Hardware");

        when(chamadoRepository.findById(1L)).thenReturn(Optional.of(chamado));
        when(categoriaRepository.findByNome("Hardware")).thenReturn(Optional.of(categoriaHardware));
        when(chamadoRepository.save(any(Chamado.class))).thenAnswer(inv -> inv.getArgument(0));

        ChamadoResponseDTO chamadoResponseDTO = chamadoService.atualizaChamado(1L, patch);

        assertThat(chamadoResponseDTO)
                .extracting("id", "titulo", "descricao", "status", "categoriaNome")
                .containsExactly(1L, "Novo titulo", "Nova descricao", StatusChamado.EM_ANDAMENTO, "Hardware");
        assertThat(chamado.getDataFechamento()).isNull();

        verify(chamadoRepository).save(chamado);

    }

    @Test
    @DisplayName("Deve Atualizar Apenas Os Campos Informados")
    void deveAtualizarApenasOsCamposInformados() throws Throwable {

        Chamado chamado = criarChamadoAberto();
        ChamadoPatchRequestDto patch = new ChamadoPatchRequestDto("Novo titulo", null, null, null);

        when(chamadoRepository.findById(1L)).thenReturn(Optional.of(chamado));
        when(chamadoRepository.save(any(Chamado.class))).thenAnswer(inv -> inv.getArgument(0));

        ChamadoResponseDTO chamadoResponseDTO = chamadoService.atualizaChamado(1L, patch);

        assertThat(chamadoResponseDTO)
                .extracting("id", "titulo", "descricao", "status", "categoriaNome")
                .containsExactly(1L, "Novo titulo", "Nao consigo abrir o sistema", StatusChamado.ABERTO, "Software");

        verify(chamadoRepository).save(chamado);
        verifyNoInteractions(categoriaRepository);

    }

    @Test
    @DisplayName("Deve Preencher Data De Fechamento Ao Fechar Pelo Patch")
    void devePreencherDataFechamentoAoFecharPeloPatch() throws Throwable {

        Chamado chamado = criarChamadoAberto();
        ChamadoPatchRequestDto patch = new ChamadoPatchRequestDto(null, null, "FECHADO", null);

        when(chamadoRepository.findById(1L)).thenReturn(Optional.of(chamado));
        when(chamadoRepository.save(any(Chamado.class))).thenAnswer(inv -> inv.getArgument(0));

        ChamadoResponseDTO chamadoResponseDTO = chamadoService.atualizaChamado(1L, patch);

        assertThat(chamadoResponseDTO.status()).isEqualTo(StatusChamado.FECHADO);
        assertThat(chamado.getDataFechamento()).isNotNull();

        verify(chamadoRepository).save(chamado);

    }

    @Test
    @DisplayName("Deve Manter Data De Fechamento Original Quando Chamado Ja Estiver Fechado")
    void deveManterDataFechamentoQuandoChamadoJaEstiverFechado() throws Throwable {

        LocalDateTime dataFechamentoOriginal = LocalDateTime.of(2026, 1, 10, 9, 30);
        Chamado chamado = criarChamadoAberto();
        chamado.setStatusChamado(StatusChamado.FECHADO);
        chamado.setDataFechamento(dataFechamentoOriginal);
        ChamadoPatchRequestDto patch = new ChamadoPatchRequestDto("Novo titulo", null, "FECHADO", null);

        when(chamadoRepository.findById(1L)).thenReturn(Optional.of(chamado));
        when(chamadoRepository.save(any(Chamado.class))).thenAnswer(inv -> inv.getArgument(0));

        ChamadoResponseDTO chamadoResponseDTO = chamadoService.atualizaChamado(1L, patch);

        assertThat(chamadoResponseDTO.titulo()).isEqualTo("Novo titulo");
        assertThat(chamadoResponseDTO.status()).isEqualTo(StatusChamado.FECHADO);
        assertThat(chamado.getDataFechamento()).isEqualTo(dataFechamentoOriginal);

        verify(chamadoRepository).save(chamado);

    }

    @Test
    @DisplayName("Deve Lancar Excecao Ao Atualizar Chamado Inexistente")
    void deveLancarExcecaoAoAtualizarChamadoInexistente() {

        ChamadoPatchRequestDto patch = new ChamadoPatchRequestDto("Novo titulo", null, null, null);

        when(chamadoRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> chamadoService.atualizaChamado(1L, patch)).isInstanceOf(ChamadoNaoEncontradoException.class);

        verify(chamadoRepository, never()).save(any());

    }

    @Test
    @DisplayName("Deve Lancar Excecao Quando Status For Invalido")
    void deveLancarExcecaoQuandoStatusForInvalido() {

        ChamadoPatchRequestDto patch = new ChamadoPatchRequestDto(null, null, "INEXISTENTE", null);

        when(chamadoRepository.findById(1L)).thenReturn(Optional.of(criarChamadoAberto()));

        assertThatThrownBy(() -> chamadoService.atualizaChamado(1L, patch))
                .isInstanceOf(StatusChamadoNaoExisteException.class)
                .hasMessageContaining("INEXISTENTE");

        verify(chamadoRepository, never()).save(any());

    }

    @Test
    @DisplayName("Deve Lancar Excecao Quando Categoria Do Patch Nao Existir")
    void deveLancarExcecaoQuandoCategoriaDoPatchNaoExistir() {

        ChamadoPatchRequestDto patch = new ChamadoPatchRequestDto(null, null, null, "Redes");

        when(chamadoRepository.findById(1L)).thenReturn(Optional.of(criarChamadoAberto()));
        when(categoriaRepository.findByNome("Redes")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> chamadoService.atualizaChamado(1L, patch))
                .isInstanceOf(CategoriaNaoEncontradaException.class)
                .hasMessageContaining("Redes");

        verify(chamadoRepository, never()).save(any());

    }

    @Test
    @DisplayName("Deve Deletar Chamados Em Lote")
    void deveDeletarChamadosEmLote() {

        List<Long> ids = List.of(1L, 2L);

        chamadoService.deletarEmLote(ids);

        verify(chamadoRepository).deleteAllById(ids);

    }

    private Chamado criarChamadoAberto() {
        Categoria categoriaSoftware = new Categoria(1L, "Software", null);
        return new Chamado(
                1L,
                "Sistema nao abre",
                "Nao consigo abrir o sistema",
                StatusChamado.ABERTO,
                LocalDateTime.now(),
                null,
                categoriaSoftware);
    }

}